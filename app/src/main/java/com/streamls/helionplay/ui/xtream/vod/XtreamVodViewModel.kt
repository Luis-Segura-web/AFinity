package com.streamls.helionplay.ui.xtream.vod

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.data.models.vod.XtreamCategory
import com.streamls.helionplay.data.models.common.SortBy
import com.streamls.helionplay.data.models.media.LibraryFilterOptions
import com.streamls.helionplay.data.models.media.LibraryFilters
import com.streamls.helionplay.data.repository.vod.XtreamVodRepository
import com.streamls.helionplay.data.repository.iptv.IptvCatalogRepository
import com.streamls.helionplay.data.repository.iptv.IptvProfileLibraryRepository
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

enum class XtreamVodTab {
    MOVIES,
    SERIES,
}

data class XtreamVodUiState(
    val isLoading: Boolean = true,
    val hasActiveServer: Boolean = true,
    val selectedTab: XtreamVodTab = XtreamVodTab.MOVIES,
    val movies: List<XtreamMovie> = emptyList(),
    val series: List<XtreamSeries> = emptyList(),
    val selectedLetter: String? = null,
    val categories: List<XtreamCategory> = emptyList(),
    val selectedCategoryId: String? = null,
    val currentSortBy: SortBy? = null,
    val currentSortDescending: Boolean = false,
    val currentFilters: LibraryFilters = LibraryFilters(),
    val filterOptions: LibraryFilterOptions = LibraryFilterOptions(),
    val error: String? = null,
)

@HiltViewModel
class XtreamVodViewModel
@Inject
constructor(
    private val xtreamVodRepository: XtreamVodRepository,
    private val catalogRepository: IptvCatalogRepository,
    private val profileLibraryRepository: IptvProfileLibraryRepository,
    private val securePreferences: SecurePreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(XtreamVodUiState())
    val uiState: StateFlow<XtreamVodUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private var profileId: String? = null
    private var allMovies: List<XtreamMovie> = emptyList()
    private var allSeries: List<XtreamSeries> = emptyList()
    private var cachedMovies: List<XtreamMovie> = emptyList()
    private var cachedSeries: List<XtreamSeries> = emptyList()
    private var movieCategories: List<XtreamCategory> = emptyList()
    private var seriesCategories: List<XtreamCategory> = emptyList()
    private var moviesLoaded = false
    private var seriesLoaded = false
    private var movieCategoriesLoaded = false
    private var seriesCategoriesLoaded = false

    fun selectProfile(profileId: String, tab: XtreamVodTab) {
        if (this.profileId != profileId) {
            moviesLoaded = false
            seriesLoaded = false
            cachedMovies = emptyList()
            cachedSeries = emptyList()
            movieCategories = emptyList()
            seriesCategories = emptyList()
            movieCategoriesLoaded = false
            seriesCategoriesLoaded = false
        }
        this.profileId = profileId
        if (!restoreCachedTab(tab)) load(tab)
    }

    private fun restoreCachedTab(tab: XtreamVodTab): Boolean {
        val loaded = if (tab == XtreamVodTab.MOVIES) moviesLoaded else seriesLoaded
        if (!loaded) return false
        if ((tab == XtreamVodTab.MOVIES && cachedMovies.isEmpty()) ||
            (tab == XtreamVodTab.SERIES && cachedSeries.isEmpty())
        ) {
            if (tab == XtreamVodTab.MOVIES) moviesLoaded = false else seriesLoaded = false
            return false
        }
        loadJob?.cancel()
        if (tab == XtreamVodTab.MOVIES) {
            allMovies = cachedMovies
            _uiState.update { it.copy(
                isLoading = false, error = null, selectedTab = tab,
                selectedCategoryId = null, categories = movieCategories,
                movies = cachedMovies, series = emptyList(),
                filterOptions = filterOptions(cachedMovies),
            ) }
        } else {
            allSeries = cachedSeries
            _uiState.update { it.copy(
                isLoading = false, error = null, selectedTab = tab,
                selectedCategoryId = null, categories = seriesCategories,
                movies = emptyList(), series = cachedSeries,
                filterOptions = filterOptions(cachedSeries),
            ) }
        }
        applyPresentation()
        loadCategoriesIfNeeded(tab)
        return true
    }

    private fun loadCategoriesIfNeeded(tab: XtreamVodTab) {
        if (tab == XtreamVodTab.MOVIES && movieCategoriesLoaded) return
        if (tab == XtreamVodTab.SERIES && seriesCategoriesLoaded) return
        if (tab == XtreamVodTab.MOVIES) movieCategoriesLoaded = true else seriesCategoriesLoaded = true
        viewModelScope.launch {
            val accountId = securePreferences.getActiveXtreamServerId()
            val categories = if (accountId == null) emptyList() else if (tab == XtreamVodTab.MOVIES) {
                catalogRepository.getLocalMovieCategories(accountId)
            } else catalogRepository.getLocalSeriesCategories(accountId)
            if (tab == XtreamVodTab.MOVIES) movieCategories = categories else seriesCategories = categories
            if (_uiState.value.selectedTab == tab) _uiState.update { it.copy(categories = categories) }
        }
    }

    fun load(tab: XtreamVodTab = _uiState.value.selectedTab) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val hasServer = xtreamVodRepository.hasActiveServer()
            if (!hasServer) {
                _uiState.update { it.copy(isLoading = false, hasActiveServer = false) }
                return@launch
            }
            try {
                val accountId = securePreferences.getActiveXtreamServerId()
                val profileItems = profileId?.let { profileLibraryRepository.getItems(it) }
                    .orEmpty().associateBy { it.itemId }
                if (tab == XtreamVodTab.MOVIES) {
                    val local = accountId?.let { catalogRepository.getLocalMovies(it) }.orEmpty()
                    val movies = (if (local.isNotEmpty()) local else xtreamVodRepository.getMovies().distinctBy { it.id }).map { movie ->
                        val stored = profileItems[movie.id.toString()]
                        if (stored == null) movie else movie.copy(
                            favorite = stored.favorite,
                            liked = stored.followed,
                            played = stored.played,
                            playbackPositionTicks = stored.positionMs * 10_000L,
                            runtimeTicks = if (stored.durationMs > 0) stored.durationMs * 10_000L else movie.runtimeTicks,
                        )
                    }
                    allMovies = movies
                    cachedMovies = movies
                    moviesLoaded = true
                    _uiState.update { it.copy(
                        isLoading = false, hasActiveServer = true, selectedTab = tab,
                        movies = movies, series = emptyList(), categories = movieCategories,
                        selectedCategoryId = null,
                        filterOptions = filterOptions(movies),
                    ) }
                    applyPresentation()
                    loadCategoriesIfNeeded(tab)
                } else {
                    val local = accountId?.let { catalogRepository.getLocalSeries(it) }.orEmpty()
                    val series = (if (local.isNotEmpty()) local else xtreamVodRepository.getSeriesList().distinctBy { it.id }).map { show ->
                        val stored = profileItems[show.id.toString()]
                        if (stored == null) show else show.copy(
                            favorite = stored.favorite,
                            liked = stored.followed,
                            played = stored.played,
                        )
                    }
                    allSeries = series
                    cachedSeries = series
                    seriesLoaded = true
                    _uiState.update { it.copy(
                        isLoading = false, hasActiveServer = true, selectedTab = tab,
                        movies = emptyList(), series = series, categories = seriesCategories,
                        selectedCategoryId = null,
                        filterOptions = filterOptions(series),
                    ) }
                    applyPresentation()
                    loadCategoriesIfNeeded(tab)
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream VOD library")
                _uiState.update {
                    it.copy(isLoading = false, hasActiveServer = true, error = e.message)
                }
            }
        }
    }

    fun selectTab(tab: XtreamVodTab) {
        if (_uiState.value.selectedTab == tab &&
            ((tab == XtreamVodTab.MOVIES && _uiState.value.movies.isNotEmpty()) ||
                (tab == XtreamVodTab.SERIES && _uiState.value.series.isNotEmpty()))
        ) return
        if (!restoreCachedTab(tab)) load(tab)
    }

    fun refresh() = load(_uiState.value.selectedTab)

    fun selectCategory(categoryId: String?) {
        if (categoryId == null) {
            restoreCachedTab(_uiState.value.selectedTab)
            return
        }
        if (_uiState.value.selectedCategoryId == categoryId) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, selectedCategoryId = categoryId, error = null) }
            try {
                val accountId = securePreferences.getActiveXtreamServerId()
                val profileItems = profileId?.let { profileLibraryRepository.getItems(it) }
                    .orEmpty().associateBy { it.itemId }
                if (_uiState.value.selectedTab == XtreamVodTab.MOVIES) {
                    val source = accountId?.let {
                        catalogRepository.getLocalMovies(it, categoryId)
                    }.orEmpty()
                    allMovies = source.distinctBy { it.streamId }.map { movie ->
                        val stored = profileItems[movie.id.toString()]
                        if (stored == null) movie else movie.copy(
                            favorite = stored.favorite, liked = stored.followed, played = stored.played,
                            playbackPositionTicks = stored.positionMs * 10_000L,
                            runtimeTicks = if (stored.durationMs > 0) stored.durationMs * 10_000L else movie.runtimeTicks,
                        )
                    }
                    _uiState.update { it.copy(isLoading = false, filterOptions = filterOptions(allMovies)) }
                } else {
                    val source = accountId?.let {
                        catalogRepository.getLocalSeries(it, categoryId)
                    }.orEmpty()
                    allSeries = source.distinctBy { it.seriesId }.map { show ->
                        val stored = profileItems[show.id.toString()]
                        if (stored == null) show else show.copy(
                            favorite = stored.favorite, liked = stored.followed, played = stored.played,
                        )
                    }
                    _uiState.update { it.copy(isLoading = false, filterOptions = filterOptions(allSeries)) }
                }
                applyPresentation()
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream category %s", categoryId)
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun selectLetter(letter: String) {
        _uiState.update { it.copy(selectedLetter = letter.takeUnless { value -> value == it.selectedLetter }) }
        applyPresentation()
    }

    fun clearLetterFilter() {
        _uiState.update { it.copy(selectedLetter = null) }
        applyPresentation()
    }

    fun updateSort(sortBy: SortBy?, descending: Boolean) {
        _uiState.update { it.copy(currentSortBy = sortBy, currentSortDescending = descending) }
        applyPresentation()
    }

    fun updateFilters(filters: LibraryFilters) {
        _uiState.update { it.copy(currentFilters = filters) }
        applyPresentation()
    }

    private fun applyPresentation() {
        val state = _uiState.value
        fun matches(item: com.streamls.helionplay.data.models.media.AfinityItem): Boolean {
            val first = item.name.firstOrNull()?.uppercaseChar()
            if (state.selectedLetter != null &&
                if (state.selectedLetter == "#") first?.isLetter() != false else first?.toString() != state.selectedLetter
            ) return false
            val filters = state.currentFilters
            if (filters.played && !item.played) return false
            if (filters.unplayed && item.played) return false
            if (filters.resumable && item.playbackPositionTicks <= 0L) return false
            if (filters.favorites && !item.favorite) return false
            if (filters.watchlist && !item.liked) return false
            val genre = when (item) {
                is XtreamMovie -> item.genre
                is XtreamSeries -> item.genre
                else -> null
            }.orEmpty().split(',').map { it.trim().lowercase() }.toSet()
            if (filters.genres.isNotEmpty() && filters.genres.none { it.lowercase() in genre }) return false
            val year = when (item) {
                is XtreamMovie -> item.releaseDate
                is XtreamSeries -> item.releaseDate
                else -> null
            }?.take(4)?.toIntOrNull()
            if (filters.years.isNotEmpty() && year !in filters.years) return false
            return true
        }
        val comparator = when (state.currentSortBy) {
            SortBy.IMDB_RATING -> compareBy<com.streamls.helionplay.data.models.media.AfinityItem> { item ->
                when (item) { is XtreamMovie -> item.rating; is XtreamSeries -> item.rating; else -> null }
            }.thenBy { it.name.lowercase() }
            SortBy.RELEASE_DATE -> compareBy { item: com.streamls.helionplay.data.models.media.AfinityItem ->
                when (item) { is XtreamMovie -> item.releaseDate; is XtreamSeries -> item.releaseDate; else -> null }
            }.thenBy { it.name.lowercase() }
            SortBy.NAME -> compareBy { item: com.streamls.helionplay.data.models.media.AfinityItem -> item.name.lowercase() }
            else -> null
        }
        fun <T : com.streamls.helionplay.data.models.media.AfinityItem> List<T>.present(): List<T> {
            val filtered = filter(::matches)
            val sorted = comparator?.let(filtered::sortedWith) ?: filtered
            return if (state.currentSortDescending) sorted.reversed() else sorted
        }
        _uiState.update {
            if (it.selectedTab == XtreamVodTab.MOVIES) it.copy(movies = allMovies.present())
            else it.copy(series = allSeries.present())
        }
    }

    private fun filterOptions(items: List<com.streamls.helionplay.data.models.media.AfinityItem>): LibraryFilterOptions {
        val genres = items.flatMap { item ->
            when (item) { is XtreamMovie -> item.genre; is XtreamSeries -> item.genre; else -> null }
                .orEmpty().split(',').map(String::trim).filter(String::isNotBlank)
        }.distinct().sorted()
        val years = items.mapNotNull { item ->
            when (item) { is XtreamMovie -> item.releaseDate; is XtreamSeries -> item.releaseDate; else -> null }
                ?.take(4)?.toIntOrNull()
        }.distinct().sortedDescending()
        return LibraryFilterOptions(genres = genres, years = years)
    }
}
