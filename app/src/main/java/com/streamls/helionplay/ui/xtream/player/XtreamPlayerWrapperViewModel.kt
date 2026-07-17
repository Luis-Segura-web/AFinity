package com.streamls.helionplay.ui.xtream.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.livetv.AfinityChannel
import com.streamls.helionplay.data.models.livetv.ChannelType
import com.streamls.helionplay.data.models.livetv.LiveTvPlaybackInfo
import com.streamls.helionplay.data.models.livetv.AfinityProgram
import com.streamls.helionplay.data.models.media.AfinityImages
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.media.AfinitySource
import com.streamls.helionplay.data.models.media.AfinitySourceType
import com.streamls.helionplay.data.models.vod.XtreamEpisode
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.data.repository.livetv.XtreamLiveTvRepository
import com.streamls.helionplay.data.repository.vod.XtreamVodRepository
import com.streamls.helionplay.data.repository.iptv.IptvProfileLibraryRepository
import com.streamls.helionplay.data.repository.iptv.IptvDownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

@HiltViewModel
class XtreamPlayerWrapperViewModel
@Inject
constructor(
    private val xtreamLiveTvRepository: XtreamLiveTvRepository,
    private val xtreamVodRepository: XtreamVodRepository,
    private val profileLibraryRepository: IptvProfileLibraryRepository,
    private val downloadRepository: IptvDownloadRepository,
) : ViewModel() {

    private val _item = MutableStateFlow<AfinityItem?>(null)
    val item: StateFlow<AfinityItem?> = _item.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _liveStreamUrl = MutableStateFlow<String?>(null)
    val liveStreamUrl: StateFlow<String?> = _liveStreamUrl.asStateFlow()

    private val _livePlaybackInfo = MutableStateFlow<LiveTvPlaybackInfo?>(null)
    val livePlaybackInfo: StateFlow<LiveTvPlaybackInfo?> = _livePlaybackInfo.asStateFlow()

    private val _streamError = MutableStateFlow<String?>(null)
    val streamError: StateFlow<String?> = _streamError.asStateFlow()

    private var liveChannels: List<AfinityChannel> = emptyList()

    private val _guidePrograms = MutableStateFlow<List<AfinityProgram>>(emptyList())
    val guidePrograms: StateFlow<List<AfinityProgram>> = _guidePrograms.asStateFlow()

    private val _startPositionMs = MutableStateFlow(0L)
    val startPositionMs: StateFlow<Long> = _startPositionMs.asStateFlow()

    private val _isLivePlayback = MutableStateFlow(false)
    val isLivePlayback: StateFlow<Boolean> = _isLivePlayback.asStateFlow()

    private val _hasEpisodeQueue = MutableStateFlow(false)
    val hasEpisodeQueue: StateFlow<Boolean> = _hasEpisodeQueue.asStateFlow()
    private val _episodeQueueState = MutableStateFlow<List<XtreamEpisode>>(emptyList())
    val episodeQueueState: StateFlow<List<XtreamEpisode>> = _episodeQueueState.asStateFlow()
    private val _episodeIndexState = MutableStateFlow(-1)
    val episodeIndexState: StateFlow<Int> = _episodeIndexState.asStateFlow()
    private val _hasPreviousEpisode = MutableStateFlow(false)
    val hasPreviousEpisode: StateFlow<Boolean> = _hasPreviousEpisode.asStateFlow()
    private val _hasNextEpisode = MutableStateFlow(false)
    val hasNextEpisode: StateFlow<Boolean> = _hasNextEpisode.asStateFlow()
    private var episodeQueue: List<XtreamEpisode> = emptyList()
    private var episodeIndex: Int = -1
    private var episodeProfileId: String? = null
    private var currentSeries: XtreamSeries? = null
    private val playedEpisodeIds = mutableSetOf<UUID>()
    private val startedEpisodeIds = mutableSetOf<UUID>()

    fun loadLiveChannel(channelId: UUID, channelName: String) {
        viewModelScope.launch {
            _isLivePlayback.value = true
            _isLoading.value = true
            _streamError.value = null

            _item.value =
                AfinityChannel(
                    id = channelId,
                    name = channelName,
                    images = AfinityImages(),
                    channelNumber = null,
                    channelType = ChannelType.TV,
                    serviceName = null,
                )

            try {
                if (liveChannels.isEmpty()) {
                    liveChannels = runCatching { xtreamLiveTvRepository.getChannels() }.getOrDefault(emptyList())
                }
                val channelDeferred = viewModelScope.async {
                    try {
                        xtreamLiveTvRepository.getChannel(channelId)
                    } catch (e: Exception) {
                        Timber.w(e, "Failed to load Xtream channel details, using placeholder")
                        null
                    }
                }
                val playbackInfoDeferred = viewModelScope.async {
                    xtreamLiveTvRepository.getChannelPlaybackInfo(channelId)
                }

                channelDeferred.await()?.let { _item.value = it }

                val playbackInfo = playbackInfoDeferred.await()
                if (playbackInfo != null) {
                    _livePlaybackInfo.value = playbackInfo
                    _liveStreamUrl.value = playbackInfo.streamUrl
                } else {
                    _streamError.value = "Failed to get Xtream stream URL"
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream live channel")
                _streamError.value = e.message ?: "Failed to load channel"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadGuide() {
        val channelId = _item.value?.id ?: return
        viewModelScope.launch {
            _guidePrograms.value = runCatching { xtreamLiveTvRepository.getPrograms(channelId, 100) }
                .getOrDefault(emptyList())
        }
    }

    fun playCatchup(program: AfinityProgram) {
        val channel = _item.value as? AfinityChannel ?: return
        viewModelScope.launch {
            val playback = xtreamLiveTvRepository.getCatchupPlaybackInfo(channel.id, program) ?: return@launch
            loadCatchup(channel.id, channel.name, playback.streamUrl)
        }
    }

    fun zapLiveChannel(delta: Int) {
        val currentId = _item.value?.id ?: return
        viewModelScope.launch {
            if (liveChannels.isEmpty()) liveChannels = xtreamLiveTvRepository.getChannels()
            if (liveChannels.isEmpty()) return@launch
            val currentIndex = liveChannels.indexOfFirst { it.id == currentId }.takeIf { it >= 0 } ?: 0
            val nextIndex = (currentIndex + delta).mod(liveChannels.size)
            val next = liveChannels[nextIndex]
            loadLiveChannel(next.id, next.name)
        }
    }

    fun loadMovie(movieId: UUID, profileId: String) {
        viewModelScope.launch {
            clearLivePlayback()
            _isLoading.value = true
            _streamError.value = null
            try {
                val movie = xtreamVodRepository.getMovieDetails(movieId)
                if (movie == null) {
                    _streamError.value = "Movie not found"
                }
                _item.value = movie
                _startPositionMs.value = profileLibraryRepository
                    .getItem(profileId, movieId.toString())?.positionMs ?: 0L
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream movie")
                _streamError.value = e.message ?: "Failed to load movie"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadEpisode(episodeId: UUID, seriesId: UUID, profileId: String) {
        viewModelScope.launch {
            clearLivePlayback()
            _isLoading.value = true
            _streamError.value = null
            try {
                val result = xtreamVodRepository.getSeriesDetails(seriesId)
                currentSeries = result?.first
                episodeQueue = result?.second?.values?.flatten().orEmpty().sortedWith(
                    compareBy<XtreamEpisode> { it.seasonNumber }.thenBy { it.episodeNumber },
                )
                episodeIndex = episodeQueue.indexOfFirst { it.id == episodeId }
                episodeProfileId = profileId
                val storedEpisodes = profileLibraryRepository.getItems(profileId).associateBy { it.itemId }
                playedEpisodeIds.clear()
                startedEpisodeIds.clear()
                episodeQueue.forEach { episode ->
                    storedEpisodes[episode.id.toString()]?.let { stored ->
                        if (stored.played) playedEpisodeIds += episode.id
                        if (stored.played || stored.positionMs > 0) startedEpisodeIds += episode.id
                    }
                }
                updateEpisodeQueueState()
                val episode = episodeQueue.getOrNull(episodeIndex)
                if (episode == null) {
                    _streamError.value = "Episode not found"
                }
                _item.value = episode
                _startPositionMs.value = profileLibraryRepository
                    .getItem(profileId, episodeId.toString())?.positionMs ?: 0L
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream episode")
                _streamError.value = e.message ?: "Failed to load episode"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun playAdjacentEpisode(delta: Int) {
        playEpisodeAt(episodeIndex + delta)
    }

    fun playEpisode(episodeId: UUID) {
        playEpisodeAt(episodeQueue.indexOfFirst { it.id == episodeId })
    }

    private fun playEpisodeAt(nextIndex: Int) {
        val nextEpisode = episodeQueue.getOrNull(nextIndex) ?: return
        val profileId = episodeProfileId ?: return
        viewModelScope.launch {
            _streamError.value = null
            _startPositionMs.value = profileLibraryRepository
                .getItem(profileId, nextEpisode.id.toString())?.positionMs ?: 0L
            episodeIndex = nextIndex
            _item.value = nextEpisode
            updateEpisodeQueueState()
        }
    }

    private fun updateEpisodeQueueState() {
        _episodeQueueState.value = episodeQueue
        _episodeIndexState.value = episodeIndex
        _hasEpisodeQueue.value = episodeQueue.size > 1 && episodeIndex >= 0
        _hasPreviousEpisode.value = episodeIndex > 0
        _hasNextEpisode.value = episodeIndex >= 0 && episodeIndex < episodeQueue.lastIndex
    }
    fun loadCatchup(channelId: UUID, channelName: String, streamUrl: String) {
        clearLivePlayback()
        _streamError.value = null
        _startPositionMs.value = 0L
        _item.value = AfinityChannel(
            id = channelId, name = channelName, images = AfinityImages(),
            channelNumber = null, channelType = ChannelType.TV, serviceName = null,
            sources = listOf(AfinitySource(
                id = "catchup", name = channelName, type = AfinitySourceType.REMOTE,
                path = streamUrl, size = 0, mediaStreams = emptyList(), container = "ts",
            )),
        )
    }

    fun loadDownload(downloadId: String, profileId: String) {
        viewModelScope.launch {
            clearLivePlayback()
            _isLoading.value = true
            _streamError.value = null
            try {
                val downloadedItem = downloadRepository.offlineItem(downloadId)
                if (downloadedItem == null) {
                    _streamError.value = "Download not available"
                }
                _item.value = downloadedItem
                _startPositionMs.value = downloadedItem?.let {
                    profileLibraryRepository.getItem(profileId, it.id.toString())?.positionMs
                } ?: 0L
            } catch (e: Exception) {
                Timber.e(e, "Failed to load IPTV download")
                _streamError.value = "Download not available"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun clearLivePlayback() {
        _isLivePlayback.value = false
        _liveStreamUrl.value = null
        _livePlaybackInfo.value = null
    }

    suspend fun saveProgress(profileId: String, positionMs: Long, durationMs: Long, played: Boolean) {
        val current = _item.value ?: return
        profileLibraryRepository.updateProgress(profileId, current, positionMs, durationMs, played)
        if (current is XtreamEpisode) {
            if (played) playedEpisodeIds += current.id else playedEpisodeIds -= current.id
            if (played || positionMs > 0) startedEpisodeIds += current.id else startedEpisodeIds -= current.id
            currentSeries?.let { series ->
                val seriesCompleted = episodeQueue.isNotEmpty() &&
                    episodeQueue.all { it.id in playedEpisodeIds }
                val hasStarted = startedEpisodeIds.isNotEmpty()
                profileLibraryRepository.updateProgress(
                    profileId = profileId,
                    item = series,
                    positionMs = if (seriesCompleted) 0L else if (hasStarted) 1L else 0L,
                    durationMs = durationMs,
                    played = seriesCompleted,
                )
            }
        }
    }
}
