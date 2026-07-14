package com.makd.afinity.ui.xtream.vod

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makd.afinity.data.models.vod.XtreamMovie
import com.makd.afinity.data.models.vod.XtreamSeries
import com.makd.afinity.data.repository.vod.XtreamVodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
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
    val error: String? = null,
)

@HiltViewModel
class XtreamVodViewModel
@Inject
constructor(private val xtreamVodRepository: XtreamVodRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(XtreamVodUiState())
    val uiState: StateFlow<XtreamVodUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val hasServer = xtreamVodRepository.hasActiveServer()
            if (!hasServer) {
                _uiState.update { it.copy(isLoading = false, hasActiveServer = false) }
                return@launch
            }
            try {
                val movies = xtreamVodRepository.getMovies()
                val series = xtreamVodRepository.getSeriesList()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasActiveServer = true,
                        movies = movies,
                        series = series,
                    )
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
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun refresh() = load()
}
