package com.streamls.helionplay.ui.iptv.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.iptv.IptvCatalogItem
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.iptv.IptvCatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IptvCatalogSearchState(
    val query: String = "",
    val results: List<IptvCatalogItem> = emptyList(),
    val indexedItems: Int = 0,
    val syncing: Boolean = true,
    val error: String? = null,
    val selectedType: String? = null,
)

@HiltViewModel
class IptvCatalogSearchViewModel @Inject constructor(
    private val catalogRepository: IptvCatalogRepository,
    private val securePreferences: SecurePreferencesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(IptvCatalogSearchState())
    val state: StateFlow<IptvCatalogSearchState> = _state.asStateFlow()
    private var accountId: String? = null
    private var searchJob: Job? = null
    private var allResults: List<IptvCatalogItem> = emptyList()

    init {
        viewModelScope.launch {
            val activeAccount = securePreferences.getActiveXtreamServerId()
            if (activeAccount == null) {
                _state.update { it.copy(syncing = false, error = "No active IPTV account") }
                return@launch
            }
            accountId = activeAccount
            launch {
                catalogRepository.observeCount(activeAccount).collect { count ->
                    _state.update { it.copy(indexedItems = count) }
                }
            }
            runCatching { catalogRepository.synchronizeIfExpired(activeAccount) }
                .onFailure { error ->
                    _state.update { it.copy(error = error.message ?: "Catalog sync failed") }
                }
            _state.update { it.copy(syncing = false) }
        }
    }

    fun updateQuery(value: String) {
        _state.update { it.copy(query = value) }
        searchJob?.cancel()
        val activeAccount = accountId
        if (value.trim().length < 2 || activeAccount == null) {
            allResults = emptyList()
            _state.update { it.copy(results = emptyList()) }
            return
        }
        searchJob = viewModelScope.launch {
            catalogRepository.search(activeAccount, value).collect { matches ->
                if (_state.value.query == value) {
                    allResults = matches
                    applyTypeFilter()
                }
            }
        }
    }

    fun selectType(type: String?) {
        _state.update { it.copy(selectedType = type) }
        applyTypeFilter()
    }

    private fun applyTypeFilter() {
        val type = _state.value.selectedType
        _state.update { state -> state.copy(results = if (type == null) allResults else allResults.filter { it.itemType == type }) }
    }
}
