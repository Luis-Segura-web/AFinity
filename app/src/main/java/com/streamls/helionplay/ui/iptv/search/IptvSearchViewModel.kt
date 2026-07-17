package com.streamls.helionplay.ui.iptv.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.repository.livetv.XtreamLiveTvRepository
import com.streamls.helionplay.data.repository.vod.XtreamVodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Normalizer
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class IptvSearchState(
    val query: String = "",
    val results: List<AfinityItem> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class IptvSearchViewModel @Inject constructor(
    private val vodRepository: XtreamVodRepository,
    private val liveRepository: XtreamLiveTvRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(IptvSearchState())
    val state: StateFlow<IptvSearchState> = _state.asStateFlow()
    private var catalog: List<AfinityItem> = emptyList()

    init {
        viewModelScope.launch {
            runCatching {
                val movies = async { vodRepository.getMovies() }
                val series = async { vodRepository.getSeriesList() }
                val channels = async { liveRepository.getChannels() }
                movies.await() + series.await() + channels.await()
            }.onSuccess {
                catalog = it
                _state.update { state -> state.copy(loading = false) }
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message ?: "Search unavailable") }
            }
        }
    }

    fun updateQuery(value: String) {
        _state.update { it.copy(query = value) }
        viewModelScope.launch {
            val normalized = value.normalized()
            val matches = withContext(Dispatchers.Default) {
                if (normalized.length < 2) emptyList()
                else catalog.asSequence()
                    .filter { item ->
                        item.name.normalized().contains(normalized) ||
                            item.originalTitle?.normalized()?.contains(normalized) == true
                    }
                    .take(200)
                    .toList()
            }
            if (_state.value.query == value) _state.update { it.copy(results = matches) }
        }
    }

    private fun String.normalized(): String = Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()
        .trim()
}
