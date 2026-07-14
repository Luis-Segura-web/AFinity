package com.makd.afinity.ui.xtream.series

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makd.afinity.data.models.vod.XtreamEpisode
import com.makd.afinity.data.models.vod.XtreamSeries
import com.makd.afinity.data.repository.vod.XtreamVodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

data class XtreamSeriesDetailUiState(
    val isLoading: Boolean = true,
    val series: XtreamSeries? = null,
    val episodesBySeason: Map<Int, List<XtreamEpisode>> = emptyMap(),
    val error: String? = null,
)

@HiltViewModel
class XtreamSeriesDetailViewModel
@Inject
constructor(private val xtreamVodRepository: XtreamVodRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(XtreamSeriesDetailUiState())
    val uiState: StateFlow<XtreamSeriesDetailUiState> = _uiState.asStateFlow()

    private var loadedSeriesId: UUID? = null

    fun load(seriesId: UUID) {
        if (loadedSeriesId == seriesId && _uiState.value.series != null) return
        loadedSeriesId = seriesId
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val result = xtreamVodRepository.getSeriesDetails(seriesId)
                if (result != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            series = result.first,
                            episodesBySeason = result.second,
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
}
