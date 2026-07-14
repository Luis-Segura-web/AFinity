package com.makd.afinity.ui.xtream.livetv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makd.afinity.data.models.livetv.AfinityChannel
import com.makd.afinity.data.repository.livetv.XtreamLiveTvRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

data class XtreamLiveTvUiState(
    val isLoading: Boolean = true,
    val hasActiveServer: Boolean = true,
    val channels: List<AfinityChannel> = emptyList(),
    val error: String? = null,
)

@HiltViewModel
class XtreamLiveTvViewModel
@Inject
constructor(private val xtreamLiveTvRepository: XtreamLiveTvRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(XtreamLiveTvUiState())
    val uiState: StateFlow<XtreamLiveTvUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val hasServer = xtreamLiveTvRepository.hasActiveServer()
            if (!hasServer) {
                _uiState.update { it.copy(isLoading = false, hasActiveServer = false) }
                return@launch
            }
            try {
                val channels = xtreamLiveTvRepository.getChannels()
                _uiState.update {
                    it.copy(isLoading = false, hasActiveServer = true, channels = channels)
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Xtream channels")
                _uiState.update {
                    it.copy(isLoading = false, hasActiveServer = true, error = e.message)
                }
            }
        }
    }

    fun refresh() = load()
}
