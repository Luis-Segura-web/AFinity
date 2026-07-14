package com.makd.afinity.ui.xtream.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makd.afinity.data.models.livetv.AfinityChannel
import com.makd.afinity.data.models.livetv.ChannelType
import com.makd.afinity.data.models.livetv.LiveTvPlaybackInfo
import com.makd.afinity.data.models.media.AfinityImages
import com.makd.afinity.data.models.media.AfinityItem
import com.makd.afinity.data.repository.livetv.XtreamLiveTvRepository
import com.makd.afinity.data.repository.vod.XtreamVodRepository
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

    fun loadLiveChannel(channelId: UUID, channelName: String) {
        viewModelScope.launch {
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

    fun loadMovie(movieId: UUID) {
        viewModelScope.launch {
            _isLoading.value = true
            _streamError.value = null
            try {
                val movie = xtreamVodRepository.getMovieDetails(movieId)
                if (movie == null) {
                    _streamError.value = "Movie not found"
                }
                _item.value = movie
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream movie")
                _streamError.value = e.message ?: "Failed to load movie"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadEpisode(episodeId: UUID, seriesId: UUID) {
        viewModelScope.launch {
            _isLoading.value = true
            _streamError.value = null
            try {
                val result = xtreamVodRepository.getSeriesDetails(seriesId)
                val episode = result?.second?.values?.flatten()?.firstOrNull { it.id == episodeId }
                if (episode == null) {
                    _streamError.value = "Episode not found"
                }
                _item.value = episode
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream episode")
                _streamError.value = e.message ?: "Failed to load episode"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
