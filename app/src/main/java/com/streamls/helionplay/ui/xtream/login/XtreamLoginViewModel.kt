package com.streamls.helionplay.ui.xtream.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.database.dao.XtreamServerDao
import com.streamls.helionplay.data.models.server.XtreamServer
import com.streamls.helionplay.data.network.XtreamApiService
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

data class XtreamLoginUiState(
    val host: String = "",
    val username: String = "",
    val password: String = "",
    val isLoggingIn: Boolean = false,
    val error: String? = null,
    val loginSuccess: Boolean = false,
)

@HiltViewModel
class XtreamLoginViewModel
@Inject
constructor(
    private val xtreamApiService: XtreamApiService,
    private val xtreamServerDao: XtreamServerDao,
    private val securePreferencesRepository: SecurePreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(XtreamLoginUiState())
    val uiState: StateFlow<XtreamLoginUiState> = _uiState.asStateFlow()

    fun onHostChange(value: String) {
        _uiState.update { it.copy(host = value, error = null) }
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    fun login() {
        val host = _uiState.value.host.trim()
        val username = _uiState.value.username.trim()
        val password = _uiState.value.password

        if (host.isBlank() || username.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(error = "Server address, username and password are required") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, error = null) }
            val serverId = UUID.randomUUID().toString()
            try {
                securePreferencesRepository.saveXtreamAuth(serverId, host, username, password)

                val response = xtreamApiService.authenticate()
                val authOk = response.isSuccessful && response.body()?.userInfo?.auth == 1

                if (!authOk) {
                    securePreferencesRepository.clearXtreamAuth(serverId)
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            error = "Invalid credentials or the server could not be reached",
                        )
                    }
                    return@launch
                }

                val server =
                    XtreamServer(
                        id = serverId,
                        name = host,
                        address = host,
                        username = username,
                        port = null,
                        createdAt = System.currentTimeMillis(),
                    )
                xtreamServerDao.upsert(server)
                securePreferencesRepository.saveActiveXtreamServerId(serverId)

                _uiState.update { it.copy(isLoggingIn = false, loginSuccess = true) }
            } catch (e: Exception) {
                Timber.e(e, "Xtream login failed")
                securePreferencesRepository.clearXtreamAuth(serverId)
                _uiState.update {
                    it.copy(isLoggingIn = false, error = e.message ?: "Login failed")
                }
            }
        }
    }
}
