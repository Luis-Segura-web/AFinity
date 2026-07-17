package com.streamls.helionplay.ui.xtream.series

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.vod.XtreamEpisode
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.data.models.iptv.IptvDownload
import com.streamls.helionplay.data.repository.vod.XtreamVodRepository
import com.streamls.helionplay.data.repository.iptv.IptvProfileLibraryRepository
import com.streamls.helionplay.data.repository.iptv.IptvDownloadRepository
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.database.dao.IptvProfileDao
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import timber.log.Timber

data class XtreamSeriesDetailUiState(
    val isLoading: Boolean = true,
    val series: XtreamSeries? = null,
    val episodesBySeason: Map<Int, List<XtreamEpisode>> = emptyMap(),
    val downloads: Map<String, IptvDownload> = emptyMap(),
    val error: String? = null,
)

@HiltViewModel
class XtreamSeriesDetailViewModel
@Inject
constructor(
    private val xtreamVodRepository: XtreamVodRepository,
    private val profileLibraryRepository: IptvProfileLibraryRepository,
    private val downloadRepository: IptvDownloadRepository,
    private val profileDao: IptvProfileDao,
    private val securePreferencesRepository: SecurePreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(XtreamSeriesDetailUiState())
    val uiState: StateFlow<XtreamSeriesDetailUiState> = _uiState.asStateFlow()

    private var loadedSeriesId: UUID? = null
    private var loadedProfileId: String? = null
    private var profileId: String? = null
    private var downloadJob: Job? = null

    fun load(seriesId: UUID, metadataLanguage: String, requestedProfileId: String? = null) {
        if (loadedSeriesId == seriesId && loadedProfileId == requestedProfileId && _uiState.value.series != null) return
        loadedSeriesId = seriesId
        loadedProfileId = requestedProfileId
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val result = xtreamVodRepository.getSeriesDetails(seriesId, metadataLanguage)
                if (result != null) {
                    val accountId = securePreferencesRepository.getActiveXtreamServerId()
                    profileId = requestedProfileId
                        ?: accountId?.let { profileDao.getProfilesForAccount(it).firstOrNull()?.id }
                    observeDownloads()
                    val stored = profileId?.let { profileLibraryRepository.getItem(it, seriesId.toString()) }
                    val storedEpisodes = profileId?.let { profileLibraryRepository.getItems(it) }
                        .orEmpty().associateBy { it.itemId }
                    val episodesWithState = result.second.mapValues { (_, episodes) ->
                        episodes.map { episode ->
                            val state = storedEpisodes[episode.id.toString()]
                            if (state == null) episode else episode.copy(
                                favorite = state.favorite,
                                liked = state.followed,
                                played = state.played,
                                playbackPositionTicks = state.positionMs * 10_000L,
                                runtimeTicks = if (state.durationMs > 0) state.durationMs * 10_000L else episode.runtimeTicks,
                            )
                        }
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            series = result.first.copy(
                                favorite = stored?.favorite == true,
                                liked = stored?.followed == true,
                                played = stored?.played == true,
                                playbackPositionTicks = (stored?.positionMs ?: 0L) * 10_000L,
                                runtimeTicks = stored?.durationMs?.takeIf { it > 0 }?.times(10_000L)
                                    ?: result.first.runtimeTicks,
                            ),
                            episodesBySeason = episodesWithState,
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "Series not found") }
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream series details")
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun toggleFavorite() {
        val profile = profileId ?: return
        val series = _uiState.value.series ?: return
        viewModelScope.launch {
            val value = profileLibraryRepository.toggleFavorite(profile, series)
            _uiState.update { it.copy(series = it.series?.copy(favorite = value)) }
        }
    }

    fun refreshProgress() {
        val profile = profileId ?: return
        viewModelScope.launch {
            val storedEpisodes = profileLibraryRepository.getItems(profile).associateBy { it.itemId }
            val currentSeries = _uiState.value.series
            val storedSeries = currentSeries?.let {
                profileLibraryRepository.getItem(profile, it.id.toString())
            }
            _uiState.update { current ->
                current.copy(
                    series = current.series?.let { series ->
                        if (storedSeries == null) series else series.copy(
                            favorite = storedSeries.favorite,
                            liked = storedSeries.followed,
                            played = storedSeries.played,
                            playbackPositionTicks = storedSeries.positionMs * 10_000L,
                            runtimeTicks = storedSeries.durationMs.takeIf { it > 0 }?.times(10_000L)
                                ?: series.runtimeTicks,
                        )
                    },
                    episodesBySeason = current.episodesBySeason.mapValues { (_, episodes) ->
                        episodes.map { episode ->
                            val stored = storedEpisodes[episode.id.toString()]
                            if (stored == null) episode else episode.copy(
                                favorite = stored.favorite,
                                liked = stored.followed,
                                played = stored.played,
                                playbackPositionTicks = stored.positionMs * 10_000L,
                                runtimeTicks = if (stored.durationMs > 0) {
                                    stored.durationMs * 10_000L
                                } else {
                                    episode.runtimeTicks
                                },
                            )
                        }
                    },
                )
            }
        }
    }

    fun toggleFollowed() {
        val profile = profileId ?: return
        val series = _uiState.value.series ?: return
        viewModelScope.launch {
            val value = profileLibraryRepository.toggleFollowed(profile, series)
            _uiState.update { it.copy(series = it.series?.copy(liked = value)) }
        }
    }

    fun togglePlayed() {
        val profile = profileId ?: return
        val series = _uiState.value.series ?: return
        val episodes = _uiState.value.episodesBySeason.values.flatten()
        val value = !series.played
        viewModelScope.launch {
            episodes.forEach { episode ->
                profileLibraryRepository.updateProgress(
                    profileId = profile,
                    item = episode,
                    positionMs = 0L,
                    durationMs = (episode.runtimeTicks ?: 0L) / 10_000L,
                    played = value,
                )
            }
            profileLibraryRepository.updateProgress(
                profileId = profile,
                item = series,
                positionMs = 0L,
                durationMs = (series.runtimeTicks ?: 0L) / 10_000L,
                played = value,
            )
            _uiState.update { current ->
                current.copy(
                    series = current.series?.copy(played = value, playbackPositionTicks = 0L),
                    episodesBySeason = current.episodesBySeason.mapValues { (_, items) ->
                        items.map { it.copy(played = value, playbackPositionTicks = 0L) }
                    },
                )
            }
        }
    }

    private fun observeDownloads() {
        val profile = profileId ?: return
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            downloadRepository.observeDownloads(profile).collect { downloads ->
                _uiState.update { it.copy(downloads = downloads.associateBy(IptvDownload::itemId)) }
            }
        }
    }

    fun pauseDownload(download: IptvDownload) = viewModelScope.launch { downloadRepository.pause(download) }
    fun resumeDownload(download: IptvDownload) = viewModelScope.launch { downloadRepository.resume(download) }
    fun cancelDownload(download: IptvDownload) = viewModelScope.launch { downloadRepository.remove(download) }

    fun activeProfileId(): String? = profileId

    fun toggleEpisodeFavorite(episode: XtreamEpisode, onChanged: (Boolean) -> Unit) {
        val profile = profileId ?: return
        viewModelScope.launch { onChanged(profileLibraryRepository.toggleFavorite(profile, episode)) }
    }

    fun toggleEpisodeFollowed(episode: XtreamEpisode, onChanged: (Boolean) -> Unit) {
        val profile = profileId ?: return
        viewModelScope.launch { onChanged(profileLibraryRepository.toggleFollowed(profile, episode)) }
    }

    fun toggleEpisodePlayed(episode: XtreamEpisode, onChanged: (Boolean) -> Unit) {
        val profile = profileId ?: return
        viewModelScope.launch {
            val value = profileLibraryRepository.togglePlayed(profile, episode)
            onChanged(value)
            recomputeSeriesState(profile)
            refreshProgress()
        }
    }

    private suspend fun recomputeSeriesState(profile: String) {
        val series = _uiState.value.series ?: return
        val episodes = _uiState.value.episodesBySeason.values.flatten()
        if (episodes.isEmpty()) return
        val stored = profileLibraryRepository.getItems(profile).associateBy { it.itemId }
        val completed = episodes.all { stored[it.id.toString()]?.played == true }
        val started = episodes.any { stored[it.id.toString()]?.let { row -> row.played || row.positionMs > 0 } == true }
        profileLibraryRepository.updateProgress(
            profileId = profile,
            item = series,
            positionMs = if (completed) 0L else if (started) 1L else 0L,
            durationMs = stored[series.id.toString()]?.durationMs ?: 0L,
            played = completed,
        )
    }
}
