package com.streamls.helionplay.ui.settings.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.iptv.IptvDownload
import com.streamls.helionplay.data.repository.PreferencesRepository
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.iptv.IptvAccountRepository
import com.streamls.helionplay.data.repository.iptv.IptvDownloadRepository
import com.streamls.helionplay.data.repository.iptv.IptvProfileLibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IptvDownloadSettingsItem(
    val download: IptvDownload,
    val title: String,
    val imageUrl: String?,
)

data class IptvDownloadSettingsState(
    val downloads: List<IptvDownloadSettingsItem> = emptyList(),
    val wifiOnly: Boolean = true,
    val maxConcurrent: Int = 3,
    val imageCacheEnabled: Boolean = true,
    val imageCacheSizeMb: Int = 512,
    val loading: Boolean = true,
)

@HiltViewModel
class IptvDownloadSettingsViewModel @Inject constructor(
    private val accounts: IptvAccountRepository,
    private val securePreferences: SecurePreferencesRepository,
    private val downloads: IptvDownloadRepository,
    private val library: IptvProfileLibraryRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(IptvDownloadSettingsState())
    val state: StateFlow<IptvDownloadSettingsState> = _state.asStateFlow()
    private var downloadsJob: Job? = null

    init {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    wifiOnly = preferences.getDownloadOverWifiOnly(),
                    maxConcurrent = preferences.getMaxDownloads(),
                    imageCacheEnabled = preferences.getImageCacheEnabled(),
                    imageCacheSizeMb = preferences.getImageCacheSizeMb(),
                )
            }
            val accountId = securePreferences.getActiveXtreamServerId()
            val profileId = accountId?.let { activeId ->
                accounts.getAccounts().firstOrNull { it.account.id == activeId }
                    ?.profiles?.firstOrNull()?.id
            }
            if (profileId == null) {
                _state.update { it.copy(loading = false) }
                return@launch
            }
            downloadsJob?.cancel()
            downloadsJob = viewModelScope.launch {
                downloads.observeDownloads(profileId).collect { rows ->
                    val items = rows.map { row ->
                        val metadata = library.getItem(profileId, row.itemId)
                        IptvDownloadSettingsItem(row, metadata?.title ?: "Contenido descargado", metadata?.imageUrl)
                    }
                    _state.update { it.copy(downloads = items, loading = false) }
                }
            }
        }
    }

    fun setWifiOnly(value: Boolean) = viewModelScope.launch {
        preferences.setDownloadOverWifiOnly(value)
        _state.update { it.copy(wifiOnly = value) }
    }

    fun setMaxConcurrent(value: Int) = viewModelScope.launch {
        val bounded = value.coerceIn(1, 3)
        preferences.setMaxDownloads(bounded)
        _state.update { it.copy(maxConcurrent = bounded) }
    }

    fun setImageCacheEnabled(value: Boolean) = viewModelScope.launch {
        preferences.setImageCacheEnabled(value)
        _state.update { it.copy(imageCacheEnabled = value) }
    }

    fun setImageCacheSizeMb(value: Int) = viewModelScope.launch {
        preferences.setImageCacheSizeMb(value)
        _state.update { it.copy(imageCacheSizeMb = value) }
    }

    fun remove(item: IptvDownloadSettingsItem) = viewModelScope.launch {
        downloads.remove(item.download)
    }
}
