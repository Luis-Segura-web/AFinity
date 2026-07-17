package com.streamls.helionplay.ui.xtream.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.database.dao.XtreamServerDao
import com.streamls.helionplay.data.models.server.XtreamServer
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class XtreamServerListUiState(
    val servers: List<XtreamServer> = emptyList(),
    val activeServerId: String? = null,
)

@HiltViewModel
class XtreamServerListViewModel
@Inject
constructor(
    private val xtreamServerDao: XtreamServerDao,
    private val securePreferencesRepository: SecurePreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(XtreamServerListUiState())
    val uiState: StateFlow<XtreamServerListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            xtreamServerDao.getAllFlow().collect { servers ->
                _uiState.update { it.copy(servers = servers) }
            }
        }
        refreshActiveServerId()
    }

    fun refreshActiveServerId() {
        viewModelScope.launch {
            val activeId = securePreferencesRepository.getActiveXtreamServerId()
            _uiState.update { it.copy(activeServerId = activeId) }
        }
    }

    fun setActive(serverId: String) {
        viewModelScope.launch {
            securePreferencesRepository.switchXtreamContext(serverId)
            securePreferencesRepository.saveActiveXtreamServerId(serverId)
            _uiState.update { it.copy(activeServerId = serverId) }
        }
    }

    fun deleteServer(server: XtreamServer) {
        viewModelScope.launch {
            xtreamServerDao.delete(server)
            securePreferencesRepository.clearXtreamAuth(server.id)
            if (_uiState.value.activeServerId == server.id) {
                _uiState.update { it.copy(activeServerId = null) }
            }
        }
    }
}
