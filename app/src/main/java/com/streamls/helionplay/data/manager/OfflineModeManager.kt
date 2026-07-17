package com.streamls.helionplay.data.manager

import com.streamls.helionplay.data.models.server.ConnectionType
import com.streamls.helionplay.data.repository.PreferencesRepository
import com.streamls.helionplay.di.ApplicationScope
import com.streamls.helionplay.util.NetworkConnectivityMonitor
import com.streamls.helionplay.util.isLocalAddress
import com.streamls.helionplay.util.isTailscaleAddress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineModeManager
@Inject
constructor(
    private val preferencesRepository: PreferencesRepository,
    private val networkConnectivityMonitor: NetworkConnectivityMonitor,
    private val sessionManager: SessionManager,
    @ApplicationScope private val scope: CoroutineScope,
) {
    val isOffline: StateFlow<Boolean> =
        combine(
                preferencesRepository.getOfflineModeFlow(),
                networkConnectivityMonitor.isNetworkAvailable,
                sessionManager.isServerReachable,
            ) { manualOfflineMode, isNetworkAvailable, isServerReachable ->
                manualOfflineMode || !isNetworkAvailable || !isServerReachable
            }
            .distinctUntilChanged()
            .onEach { isOffline -> Timber.d("Offline mode changed: $isOffline") }
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue =
                    !networkConnectivityMonitor.isCurrentlyConnected() ||
                        !sessionManager.isServerReachable.value,
            )

    val connectionType: StateFlow<ConnectionType> =
        combine(isOffline, sessionManager.currentSession) { offline, session ->
                connectionTypeOf(offline, session?.serverUrl)
            }
            .distinctUntilChanged()
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue =
                    connectionTypeOf(
                        isOffline.value,
                        sessionManager.currentSession.value?.serverUrl,
                    ),
            )

    private fun connectionTypeOf(offline: Boolean, serverUrl: String?): ConnectionType {
        return when {
            offline -> ConnectionType.OFFLINE
            serverUrl != null && isLocalAddress(serverUrl) -> ConnectionType.LOCAL
            serverUrl != null && isTailscaleAddress(serverUrl) -> ConnectionType.TAILSCALE
            else -> ConnectionType.REMOTE
        }
    }

    suspend fun isCurrentlyOffline(): Boolean {
        val manualOfflineMode = preferencesRepository.getOfflineMode()
        val isNetworkAvailable = networkConnectivityMonitor.isCurrentlyConnected()
        val isServerReachable = sessionManager.isServerReachable.value

        return manualOfflineMode || !isNetworkAvailable || !isServerReachable
    }

    suspend fun isInternetAvailable(): Boolean {
        val manualOfflineMode = preferencesRepository.getOfflineMode()
        val isNetworkAvailable = networkConnectivityMonitor.isCurrentlyConnected()
        return !manualOfflineMode && isNetworkAvailable
    }
}