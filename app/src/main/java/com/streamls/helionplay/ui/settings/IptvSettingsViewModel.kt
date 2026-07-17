package com.streamls.helionplay.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.AfinityApplication
import com.streamls.helionplay.data.database.dao.IptvAccountWithRelations
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.PreferencesRepository
import com.streamls.helionplay.data.repository.iptv.IptvCatalogSyncScheduler
import com.streamls.helionplay.data.repository.iptv.IptvAccountRepository
import com.streamls.helionplay.data.repository.iptv.IptvCatalogRepository
import com.streamls.helionplay.data.repository.iptv.XtreamAddressResolution
import com.streamls.helionplay.util.logging.LogExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IptvSettingsState(
    val accounts: List<IptvAccountWithRelations> = emptyList(),
    val activeAccountId: String? = null,
    val lastSyncByAccount: Map<String, Long> = emptyMap(),
    val busyAccountId: String? = null,
    val message: String? = null,
    val exportingLogs: Boolean = false,
    val editingAccountId: String? = null,
    val editName: String = "",
    val editUrl: String = "",
    val editUsername: String = "",
    val editPassword: String = "",
    val syncEnabled: Boolean = true,
    val syncIntervalMinutes: Int = 360,
    val syncOperation: String? = null,
    val syncProgress: Float? = null,
    val syncProgressText: String? = null,
)

@HiltViewModel
class IptvSettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val accounts: IptvAccountRepository,
    private val catalog: IptvCatalogRepository,
    private val securePreferences: SecurePreferencesRepository,
    private val preferences: PreferencesRepository,
    private val syncScheduler: IptvCatalogSyncScheduler,
) : ViewModel() {
    private val _state = MutableStateFlow(IptvSettingsState())
    val state: StateFlow<IptvSettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val enabled = preferences.getSyncEnabled()
            val interval = preferences.getSyncInterval().takeIf { it in setOf(180, 360, 720, 1440) } ?: 360
            _state.update { it.copy(syncEnabled = enabled, syncIntervalMinutes = interval) }
        }
        viewModelScope.launch {
            accounts.observeAccounts().collect { rows ->
                val syncDates = rows.associate { row ->
                    row.account.id to (securePreferences.getIptvCatalogLastSync(row.account.id) ?: 0L)
                }
                _state.update {
                    it.copy(
                        accounts = rows,
                        activeAccountId = securePreferences.getActiveXtreamServerId(),
                        lastSyncByAccount = syncDates,
                    )
                }
            }
        }
    }

    fun activate(accountId: String) = viewModelScope.launch {
        _state.update { it.copy(busyAccountId = accountId, message = null) }
        val result = accounts.activateXtreamAccount(accountId)
        _state.update {
            it.copy(
                activeAccountId = accountId.takeIf { result is XtreamAddressResolution.Success },
                busyAccountId = null,
                message = if (result is XtreamAddressResolution.Success) "Cuenta Xtream activada" else "No se pudo conectar con la cuenta",
            )
        }
    }

    fun synchronizeNow(accountId: String) = viewModelScope.launch {
        _state.update { it.copy(busyAccountId = accountId, message = null) }
        runCatching {
            val resolution = accounts.activateXtreamAccount(accountId)
            check(resolution is XtreamAddressResolution.Success) { "El servidor Xtream no está disponible" }
            catalog.synchronize(accountId)
        }.onSuccess {
            val syncedAt = securePreferences.getIptvCatalogLastSync(accountId) ?: System.currentTimeMillis()
            _state.update {
                it.copy(
                    activeAccountId = accountId,
                    lastSyncByAccount = it.lastSyncByAccount + (accountId to syncedAt),
                    busyAccountId = null,
                    message = "Sincronización completada",
                )
            }
        }.onFailure { error ->
            _state.update { it.copy(busyAccountId = null, message = error.message ?: "Error de sincronización") }
        }
    }

    fun setSyncInterval(minutes: Int) = viewModelScope.launch {
        val enabled = minutes > 0
        preferences.setSyncEnabled(enabled)
        if (enabled) {
            preferences.setSyncInterval(minutes)
            syncScheduler.schedule(minutes)
        } else syncScheduler.cancel()
        _state.update { it.copy(syncEnabled = enabled, syncIntervalMinutes = if (enabled) minutes else 0) }
    }

    fun synchronizeSection(section: String) = viewModelScope.launch {
        val accountId = _state.value.activeAccountId ?: run {
            _state.update { it.copy(message = "No hay una cuenta Xtream activa") }; return@launch
        }
        _state.update { it.copy(syncOperation = section, syncProgress = null, syncProgressText = "Conectando con el proveedor…", message = null) }
        runCatching {
            check(accounts.activateXtreamAccount(accountId) is XtreamAddressResolution.Success) { "El servidor Xtream no está disponible" }
            when (section) {
                "Todo" -> { catalog.synchronize(accountId) { progress -> updateSyncProgress(progress.completed, progress.total, progress.stage) }; catalog.count(accountId) }
                "TV" -> catalog.synchronizeChannels(accountId) { done, total -> updateSyncProgress(done, total, "Guardando canales") }
                "Películas" -> catalog.synchronizeMovies(accountId) { done, total -> updateSyncProgress(done, total, "Guardando películas") }
                "Series" -> catalog.synchronizeSeries(accountId) { done, total -> updateSyncProgress(done, total, "Guardando series") }
                "EPG" -> catalog.synchronizeEpg(accountId)
                else -> 0
            }
        }.onSuccess { count ->
            val now = System.currentTimeMillis()
            if (section == "Todo") securePreferences.saveIptvCatalogLastSync(accountId, now)
            _state.update { it.copy(syncOperation = null, syncProgress = null, syncProgressText = null, lastSyncByAccount = it.lastSyncByAccount + (accountId to now), message = "$section sincronizado: $count elementos") }
        }.onFailure { error -> _state.update { it.copy(syncOperation = null, syncProgress = null, syncProgressText = null, message = error.message ?: "Error de sincronización") } }
    }

    private fun updateSyncProgress(done: Int, total: Int?, label: String) {
        val progress = total?.takeIf { it > 0 }?.let { done.toFloat().div(it).coerceIn(0f, 1f) }
        _state.update { it.copy(syncProgress = progress, syncProgressText = if (progress != null) "$label · ${(progress * 100).toInt()}%" else label) }
    }

    fun delete(accountId: String) = viewModelScope.launch {
        _state.update { it.copy(busyAccountId = accountId, message = null) }
        accounts.deleteAccount(accountId)
        _state.update {
            it.copy(
                activeAccountId = it.activeAccountId.takeUnless { active -> active == accountId },
                busyAccountId = null,
                message = "Cuenta eliminada",
            )
        }
    }

    fun beginEdit(accountId: String) = viewModelScope.launch {
        val relation = _state.value.accounts.firstOrNull { it.account.id == accountId } ?: return@launch
        val auth = securePreferences.getXtreamAuth(accountId)
        _state.update { it.copy(editingAccountId = accountId, editName = relation.account.name, editUrl = relation.addresses.minByOrNull { address -> address.priority }?.normalizedUrl.orEmpty(), editUsername = auth?.username ?: relation.account.username, editPassword = auth?.password.orEmpty(), message = null) }
    }
    fun updateEditName(value: String) = _state.update { it.copy(editName = value) }
    fun updateEditUrl(value: String) = _state.update { it.copy(editUrl = value) }
    fun updateEditUsername(value: String) = _state.update { it.copy(editUsername = value) }
    fun updateEditPassword(value: String) = _state.update { it.copy(editPassword = value) }
    fun dismissEdit() = _state.update { it.copy(editingAccountId = null, editPassword = "") }
    fun saveEdit() = viewModelScope.launch {
        val snapshot = _state.value
        val accountId = snapshot.editingAccountId ?: return@launch
        _state.update { it.copy(busyAccountId = accountId, message = null) }
        runCatching { accounts.updateXtreamAccount(accountId, snapshot.editName, snapshot.editUrl, snapshot.editUsername, snapshot.editPassword) }
            .onSuccess { _state.update { it.copy(editingAccountId = null, editPassword = "", busyAccountId = null, message = "Cuenta actualizada. Sincroniza para renovar el catálogo.") } }
            .onFailure { error -> _state.update { it.copy(busyAccountId = null, message = error.message ?: "No se pudo actualizar la cuenta") } }
    }

    fun exportLogs() = viewModelScope.launch {
        _state.update { it.copy(exportingLogs = true) }
        val secrets = _state.value.accounts.mapNotNull { row ->
            securePreferences.getXtreamAuth(row.account.id)?.password
        }
        LogExporter.export(context, (context as? AfinityApplication)?.ringBufferTree, secrets)
        _state.update { it.copy(exportingLogs = false) }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
