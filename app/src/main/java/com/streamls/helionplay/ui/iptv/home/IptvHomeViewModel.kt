package com.streamls.helionplay.ui.iptv.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.data.repository.vod.XtreamVodRepository
import com.streamls.helionplay.data.repository.iptv.IptvProfileLibraryRepository
import com.streamls.helionplay.data.repository.iptv.IptvCatalogRepository
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.PreferencesRepository
import com.streamls.helionplay.data.models.iptv.IptvProfileItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IptvHomeState(
    val movies: List<XtreamMovie> = emptyList(),
    val series: List<XtreamSeries> = emptyList(),
    val continueWatching: List<AfinityItem> = emptyList(),
    val favorites: List<AfinityItem> = emptyList(),
    val followedSeries: List<AfinityItem> = emptyList(),
    val recommendations: List<AfinityItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
) {
    val heroItems: List<AfinityItem>
        get() = (movies.filter { it.images.backdrop != null || it.images.primary != null } + series.filter { it.images.backdrop != null || it.images.primary != null })
            .sortedByDescending { item ->
                when (item) {
                    is XtreamMovie -> item.rating ?: 0f
                    is XtreamSeries -> item.rating ?: 0f
                    else -> 0f
                }
            }.take(8)
}

@HiltViewModel
class IptvHomeViewModel @Inject constructor(
    private val vodRepository: XtreamVodRepository,
    private val catalogRepository: IptvCatalogRepository,
    private val securePreferences: SecurePreferencesRepository,
    private val preferencesRepository: PreferencesRepository,
    private val profileLibraryRepository: IptvProfileLibraryRepository,
) : ViewModel() {
    private var profileJob: Job? = null
    private var personalRows: List<List<IptvProfileItem>> = listOf(emptyList(), emptyList(), emptyList(), emptyList())
    private val _state = MutableStateFlow(IptvHomeState())
    val state: StateFlow<IptvHomeState> = _state.asStateFlow()
    private val _isFetchingRandomItem = MutableStateFlow(false)
    val isFetchingRandomItem: StateFlow<Boolean> = _isFetchingRandomItem.asStateFlow()

    init { refresh() }

    fun setProfile(profileId: String) {
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            combine(
                profileLibraryRepository.observeContinueWatching(profileId),
                profileLibraryRepository.observeFavorites(profileId),
                profileLibraryRepository.observeFollowed(profileId),
                profileLibraryRepository.observeHistory(profileId),
            ) { watching, favorites, followed, history ->
                listOf(watching, favorites, followed, history)
            }.collect { rows ->
                personalRows = rows
                applyPersonalRows()
            }
        }
    }

    private fun applyPersonalRows() {
        val current = _state.value
        val catalog = (current.movies + current.series).associateBy { it.id.toString() }
        fun resolve(rows: List<IptvProfileItem>) = rows.mapNotNull { catalog[it.itemId] }
        val watching = resolve(personalRows[0])
        val favorites = resolve(personalRows[1])
        val followed = resolve(personalRows[2]).filterIsInstance<XtreamSeries>()
        val history = resolve(personalRows[3])
        val preferredGenres = (favorites + followed + history).mapNotNull { item ->
            when (item) {
                is XtreamMovie -> item.genre
                is XtreamSeries -> item.genre
                else -> null
            }
        }.flatMap { it.split(",") }.map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val excluded = (watching + favorites + followed + history).map { it.id }.toSet()
        val recommendations = (current.movies + current.series).filter { item ->
            item.id !in excluded && when (item) {
                is XtreamMovie -> item.genre
                is XtreamSeries -> item.genre
                else -> null
            }?.split(",")?.any { it.trim().lowercase() in preferredGenres } == true
        }.sortedByDescending { item ->
            when (item) {
                is XtreamMovie -> item.rating ?: 0f
                is XtreamSeries -> item.rating ?: 0f
                else -> 0f
            }
        }.take(24)
        _state.update { it.copy(
            continueWatching = watching, favorites = favorites, followedSeries = followed,
            recommendations = recommendations,
        ) }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val accountId = securePreferences.getActiveXtreamServerId()
                val localMovies = accountId?.let { catalogRepository.getLocalMovies(it) }.orEmpty()
                val localSeries = accountId?.let { catalogRepository.getLocalSeries(it) }.orEmpty()
                val sortByDateAdded = preferencesRepository.getHomeSortByDateAdded()
                val movies = if (localMovies.isNotEmpty()) localMovies
                    else vodRepository.getMovies(limit = HOME_CATALOG_LIMIT)
                val series = if (localSeries.isNotEmpty()) localSeries
                    else vodRepository.getSeriesList(limit = HOME_CATALOG_LIMIT)
                val orderedMovies = if (sortByDateAdded) movies.sortedByDescending { it.dateAddedEpochSeconds ?: Long.MIN_VALUE } else movies
                val orderedSeries = if (sortByDateAdded) series.sortedByDescending { it.dateAddedEpochSeconds ?: Long.MIN_VALUE } else series
                orderedMovies.take(HOME_CATALOG_LIMIT) to orderedSeries.take(HOME_CATALOG_LIMIT)
            }.onSuccess { (movies, series) ->
                _state.update { it.copy(movies = movies, series = series, isLoading = false) }
                applyPersonalRows()
            }.onFailure { error ->
                _state.update { it.copy(isLoading = false, error = error.message ?: "Unable to load catalog") }
            }
        }
    }

    suspend fun getRandomUnwatchedItem(): AfinityItem? {
        if (_isFetchingRandomItem.value) return null
        _isFetchingRandomItem.value = true
        return try {
            val excludedIds = personalRows.flatten().map { it.itemId }.toSet()
            (_state.value.movies + _state.value.series)
                .filter { !it.played && it.id.toString() !in excludedIds }
                .randomOrNull()
        } finally {
            _isFetchingRandomItem.value = false
        }
    }
    private companion object { const val HOME_CATALOG_LIMIT = 80 }
}
