package com.streamls.helionplay.ui.iptv

import androidx.lifecycle.ViewModel
import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import com.streamls.helionplay.data.backup.IptvBackupRepository
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.database.dao.IptvProfileDao
import com.streamls.helionplay.data.database.dao.IptvParentalControlDao
import com.streamls.helionplay.data.database.dao.XtreamServerDao
import com.streamls.helionplay.data.models.iptv.IptvAccount
import com.streamls.helionplay.data.models.iptv.IptvCustomList
import com.streamls.helionplay.data.models.iptv.IptvProfile
import com.streamls.helionplay.data.models.iptv.IptvProfileType
import com.streamls.helionplay.data.models.iptv.IptvParentalSettings
import com.streamls.helionplay.data.models.iptv.IptvParentalCategory
import com.streamls.helionplay.data.models.iptv.IptvParentalSchedule
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.server.XtreamServer
import com.streamls.helionplay.data.network.XtreamApiService
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.PreferencesRepository
import com.streamls.helionplay.data.repository.iptv.IptvAccountRepository
import com.streamls.helionplay.data.repository.iptv.IptvCatalogRepository
import com.streamls.helionplay.data.repository.iptv.IptvProfileLibraryRepository
import com.streamls.helionplay.data.repository.iptv.IptvParentalAction
import com.streamls.helionplay.data.repository.iptv.IptvParentalDecision
import com.streamls.helionplay.data.repository.iptv.IptvParentalPolicy
import com.streamls.helionplay.data.repository.iptv.IptvScheduleTime
import com.streamls.helionplay.data.repository.iptv.IptvDownloadRepository
import com.streamls.helionplay.data.repository.iptv.XtreamConnectionParser
import com.streamls.helionplay.data.repository.iptv.IptvExpirationPolicy
import com.streamls.helionplay.data.repository.iptv.IptvTmdbTokenRepository
import com.streamls.helionplay.data.repository.iptv.IptvXmltvRepository
import com.streamls.helionplay.data.repository.iptv.XtreamAddressResolution
import com.streamls.helionplay.data.security.ProfilePinHasher
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


data class IptvParentalCategoryOption(
    val contentType: String,
    val categoryId: String,
    val name: String,
    val allowed: Boolean,
)

enum class IptvEntryStep { LOADING, PROVIDER, LOGIN, SYNCING, PROFILE, CREATE_PROFILE, CONTENT }

data class IptvRootState(
    val step: IptvEntryStep = IptvEntryStep.LOADING,
    val accounts: List<IptvAccount> = emptyList(),
    val accountAddresses: Map<String, String> = emptyMap(),
    val profiles: List<IptvProfile> = emptyList(),
    val selectedAccount: IptvAccount? = null,
    val selectedProfile: IptvProfile? = null,
    val accountName: String = "",
    val portalUrl: String = "",
    val username: String = "",
    val password: String = "",
    val pastedLink: String = "",
    val profileName: String = "",
    val profileAvatarKey: String = "sunset",
    val profilePin: String = "",
    val childProfile: Boolean = false,
    val requiresAdultPin: Boolean = false,
    val adultPin: String = "",
    val isBusy: Boolean = false,
    val syncStage: String = "",
    val syncCompleted: Int = 0,
    val syncTotal: Int? = null,
    val requiresInsecureConfirmation: Boolean = false,
    val insecureConnectionConfirmed: Boolean = false,
    val error: String? = null,
    val parentalDenial: String? = null,
    val connectionWarning: String? = null,
    val pendingParentalProfile: IptvProfile? = null,
    val parentalEditorProfile: IptvProfile? = null,
    val parentalCategories: List<IptvParentalCategoryOption> = emptyList(),
    val parentalLiveAllowed: Boolean = false,
    val parentalDownloadsAllowed: Boolean = false,
    val parentalScheduleEnabled: Boolean = false,
    val parentalScheduleStart: String = "08:00",
    val parentalScheduleEnd: String = "21:00",
    val parentalEditorLoading: Boolean = false,
    val availableLists: List<IptvCustomList> = emptyList(),
    val pendingListItem: AfinityItem? = null,
    val addressAccountId: String? = null,
    val alternatePortalUrl: String = "",
    val confirmInsecureAlternate: Boolean = false,
    val notificationAccountId: String? = null,
    val expirationNotificationsEnabled: Boolean = true,
    val expirationNotificationDays: String = "7,3,1",
    val backupAccountId: String? = null,
    val backupProfiles: List<IptvProfile> = emptyList(),
    val selectedBackupProfileIds: Set<String> = emptySet(),
    val backupPassword: String = "",
    val includeBackupCredentials: Boolean = false,
    val restoreBackupUri: String? = null,
    val restoreBackupCredentials: Boolean = false,
    val backupMessage: String? = null,
    val tmdbAccountId: String? = null,
    val tmdbToken: String = "",
    val xmltvAccountId: String? = null,
    val xmltvEnabled: Boolean = false,
    val xmltvUrl: String = "",
    val xmltvOffsetMinutes: String = "0",
    val xmltvInsecureConfirmed: Boolean = false,
    val epgMessage: String? = null,
)

@HiltViewModel
class IptvRootViewModel @Inject constructor(
    private val accountRepository: IptvAccountRepository,
    private val catalogRepository: IptvCatalogRepository,
    private val profileLibraryRepository: IptvProfileLibraryRepository,
    private val downloadRepository: IptvDownloadRepository,
    private val profileDao: IptvProfileDao,
    private val parentalControlDao: IptvParentalControlDao,
    private val legacyServerDao: XtreamServerDao,
    private val securePreferences: SecurePreferencesRepository,
    private val api: XtreamApiService,
    private val backupRepository: IptvBackupRepository,
    @ApplicationContext private val appContext: Context,
    private val tmdbTokens: IptvTmdbTokenRepository,
    private val xmltvRepository: IptvXmltvRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(IptvRootState())
    private var pendingConnectionPlayback: (() -> Unit)? = null
    private var initialAccountRestoreHandled = false
    val state: StateFlow<IptvRootState> = _state.asStateFlow()
    val navigationDrawerEnabled = preferencesRepository.getNavigationDrawerEnabledFlow().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), false,
    )

    init {
        viewModelScope.launch {
            accountRepository.observeAccounts().collect { rows ->
                val accounts = rows.map { it.account }
                val accountAddresses = rows.associate { row ->
                    row.account.id to row.addresses.minByOrNull { it.priority }?.normalizedUrl.orEmpty()
                }
                _state.update { it.copy(accounts = accounts, accountAddresses = accountAddresses) }
                if (!initialAccountRestoreHandled && _state.value.step == IptvEntryStep.LOADING) {
                    initialAccountRestoreHandled = true
                    if (accounts.isEmpty()) {
                        _state.update { it.copy(step = IptvEntryStep.PROVIDER) }
                    } else {
                        val activeId = securePreferences.getActiveXtreamServerId()
                        val activeAccount = accounts.firstOrNull { it.id == activeId }
                        if (activeAccount != null) {
                            selectAccount(activeAccount)
                        } else {
                            _state.update { it.copy(step = IptvEntryStep.PROVIDER) }
                        }
                    }
                }
            }
        }
    }

    fun beginXmltvSettings(account: IptvAccount) {
        viewModelScope.launch {
            val url = securePreferences.getIptvXmltvUrl(account.id).orEmpty()
            _state.update { it.copy(
                xmltvAccountId = account.id, xmltvEnabled = account.xmltvEnabled,
                xmltvUrl = url, xmltvOffsetMinutes = account.epgOffsetMinutes.toString(),
                xmltvInsecureConfirmed = false, error = null, epgMessage = null,
            ) }
        }
    }
    fun updateXmltvEnabled(value: Boolean) = _state.update { it.copy(xmltvEnabled = value, error = null) }
    fun updateXmltvUrl(value: String) = _state.update { it.copy(
        xmltvUrl = value.trim(), xmltvInsecureConfirmed = false, error = null,
    ) }
    fun updateXmltvOffset(value: String) = _state.update { it.copy(
        xmltvOffsetMinutes = value.filter { char -> char.isDigit() || char == '-' }.take(5), error = null,
    ) }
    fun dismissXmltvSettings() = _state.update { it.copy(
        xmltvAccountId = null, xmltvUrl = "", xmltvInsecureConfirmed = false, error = null,
    ) }
    fun saveXmltvSettings(confirmInsecure: Boolean = false) {
        val snapshot = _state.value
        val accountId = snapshot.xmltvAccountId ?: return
        val offset = snapshot.xmltvOffsetMinutes.toIntOrNull()
        if (offset == null || offset !in -1080..1080) {
            _state.update { it.copy(error = "Offset must be between -1080 and 1080 minutes") }
            return
        }
        if (snapshot.xmltvEnabled && snapshot.xmltvUrl.startsWith("http://") && !confirmInsecure) {
            _state.update { it.copy(xmltvInsecureConfirmed = true) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null) }
            runCatching {
                accountRepository.updateXmltv(accountId, snapshot.xmltvEnabled, snapshot.xmltvUrl, offset)
                if (snapshot.xmltvEnabled) xmltvRepository.synchronize(accountId) else 0
            }.onSuccess { count ->
                dismissXmltvSettings()
                _state.update { it.copy(isBusy = false, epgMessage = if (snapshot.xmltvEnabled)
                    "XMLTV synchronized:  programs" else "XMLTV disabled") }
            }.onFailure { error -> _state.update { it.copy(
                isBusy = false, error = error.message ?: "XMLTV synchronization failed",
            ) } }
        }
    }
    fun dismissEpgMessage() = _state.update { it.copy(epgMessage = null) }

    fun beginTmdbSettings(account: IptvAccount) = _state.update {
        it.copy(tmdbAccountId = account.id, tmdbToken = "", error = null)
    }
    fun updateTmdbToken(value: String) = _state.update { it.copy(tmdbToken = value.trim(), error = null) }
    fun dismissTmdbSettings() = _state.update { it.copy(tmdbAccountId = null, tmdbToken = "", error = null) }
    fun saveTmdbToken() {
        val snapshot = _state.value
        val accountId = snapshot.tmdbAccountId ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null) }
            runCatching { tmdbTokens.saveOverride(accountId, snapshot.tmdbToken) }
                .onSuccess { dismissTmdbSettings(); _state.update { it.copy(isBusy = false) } }
                .onFailure { error -> _state.update { it.copy(
                    isBusy = false, error = error.message ?: "Could not save TMDB token",
                ) } }
        }
    }

    fun beginBackup(account: IptvAccount) {
        viewModelScope.launch {
            val profiles = profileDao.getProfilesForAccount(account.id)
            _state.update { it.copy(
                backupAccountId = account.id, backupProfiles = profiles,
                selectedBackupProfileIds = profiles.mapTo(linkedSetOf()) { profile -> profile.id },
                backupPassword = "", includeBackupCredentials = false,
                backupMessage = null, error = null,
            ) }
        }
    }
    fun dismissBackup() = _state.update { it.copy(
        backupAccountId = null, backupProfiles = emptyList(), selectedBackupProfileIds = emptySet(),
        backupPassword = "", includeBackupCredentials = false,
    ) }
    fun toggleBackupProfile(profileId: String) = _state.update { current ->
        current.copy(selectedBackupProfileIds = current.selectedBackupProfileIds.toMutableSet().apply {
            if (!add(profileId)) remove(profileId)
        }, error = null)
    }
    fun updateBackupPassword(value: String) = _state.update { it.copy(backupPassword = value, error = null) }
    fun updateIncludeBackupCredentials(value: Boolean) = _state.update { it.copy(includeBackupCredentials = value) }
    fun writeBackup(uri: Uri) {
        val snapshot = _state.value
        if (snapshot.backupPassword.length < 8 || snapshot.selectedBackupProfileIds.isEmpty()) {
            _state.update { it.copy(error = "Select profiles and use a password of at least 8 characters") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null) }
            runCatching {
                val encrypted = backupRepository.export(
                    snapshot.selectedBackupProfileIds, snapshot.backupPassword.toCharArray(),
                    snapshot.includeBackupCredentials,
                )
                appContext.contentResolver.openOutputStream(uri, "w")?.use { it.write(encrypted) }
                    ?: error("Could not open backup destination")
            }.onSuccess {
                dismissBackup()
                _state.update { it.copy(isBusy = false, backupMessage = "Backup created") }
            }.onFailure { error ->
                _state.update { it.copy(isBusy = false, error = error.message ?: "Backup failed") }
            }
        }
    }
    fun beginRestore(uri: Uri) = _state.update { it.copy(
        restoreBackupUri = uri.toString(), backupPassword = "", restoreBackupCredentials = false,
        backupMessage = null, error = null,
    ) }
    fun updateRestoreBackupCredentials(value: Boolean) = _state.update { it.copy(restoreBackupCredentials = value) }
    fun dismissRestore() = _state.update { it.copy(
        restoreBackupUri = null, backupPassword = "", restoreBackupCredentials = false, error = null,
    ) }
    fun restoreBackup() {
        val snapshot = _state.value
        val uri = snapshot.restoreBackupUri?.let(Uri::parse) ?: return
        if (snapshot.backupPassword.length < 8) {
            _state.update { it.copy(error = "Enter the backup password") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null) }
            runCatching {
                val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not open backup")
                backupRepository.restore(
                    bytes, snapshot.backupPassword.toCharArray(), snapshot.restoreBackupCredentials,
                )
            }.onSuccess { result ->
                dismissRestore()
                _state.update { it.copy(
                    isBusy = false, backupMessage =
                        "Restored  profiles from  accounts",
                ) }
            }.onFailure { error ->
                _state.update { it.copy(isBusy = false, error = error.message ?: "Restore failed") }
            }
        }
    }
    fun dismissBackupMessage() = _state.update { it.copy(backupMessage = null) }

    fun beginExpirationSettings(account: IptvAccount) = _state.update {
        it.copy(
            notificationAccountId = account.id,
            expirationNotificationsEnabled = account.expirationNotificationsEnabled != false,
            expirationNotificationDays = account.expirationNotificationDays ?: "7,3,1",
            error = null,
        )
    }
    fun updateExpirationNotificationsEnabled(value: Boolean) = _state.update {
        it.copy(expirationNotificationsEnabled = value, error = null)
    }
    fun updateExpirationNotificationDays(value: String) = _state.update {
        it.copy(expirationNotificationDays = value.filter { char -> char.isDigit() || char.code == 44 || char.isWhitespace() }, error = null)
    }
    fun dismissExpirationSettings() = _state.update {
        it.copy(notificationAccountId = null, error = null)
    }
    fun saveExpirationSettings() {
        val snapshot = _state.value
        val accountId = snapshot.notificationAccountId ?: return
        val tokens = snapshot.expirationNotificationDays.split(",").map(String::trim)
        val parsedDays = tokens.mapNotNull(String::toIntOrNull).toSet()
        if (snapshot.expirationNotificationsEnabled &&
            (tokens.any { it.toIntOrNull() !in 1..365 } || parsedDays.isEmpty())
        ) {
            _state.update { it.copy(error = "Enter comma-separated days between 1 and 365") }
            return
        }
        viewModelScope.launch {
            runCatching {
                accountRepository.updateExpirationNotifications(
                    accountId, snapshot.expirationNotificationsEnabled,
                    parsedDays.ifEmpty { IptvExpirationPolicy.defaultThresholds }
                )
            }.onSuccess { dismissExpirationSettings() }
                .onFailure { error -> _state.update { it.copy(error = error.message) } }
        }
    }

    fun beginAddAddress(accountId: String) = _state.update {
        it.copy(addressAccountId = accountId, alternatePortalUrl = "", error = null)
    }
    fun updateAlternatePortalUrl(value: String) = _state.update {
        it.copy(alternatePortalUrl = value, confirmInsecureAlternate = false, error = null)
    }
    fun dismissAddAddress() = _state.update {
        it.copy(addressAccountId = null, alternatePortalUrl = "", confirmInsecureAlternate = false)
    }
    fun saveAlternateAddress(insecureConfirmed: Boolean = false) {
        val snapshot = _state.value
        val accountId = snapshot.addressAccountId ?: return
        val normalized = runCatching {
            XtreamConnectionParser.normalizePortalUrl(snapshot.alternatePortalUrl)
        }.getOrElse { error ->
            _state.update { it.copy(error = error.message ?: "Invalid portal URL") }
            return
        }
        if (normalized.startsWith("http://") && !insecureConfirmed) {
            _state.update { it.copy(confirmInsecureAlternate = true) }
            return
        }
        viewModelScope.launch {
            runCatching {
                accountRepository.addAddress(
                    accountId = accountId, portalUrl = normalized, priority = 100,
                    allowInsecure = normalized.startsWith("http://"),
                )
            }.onSuccess { dismissAddAddress() }
                .onFailure { error -> _state.update { it.copy(error = error.message) } }
        }
    }

    fun showLogin() = _state.update { it.copy(step = IptvEntryStep.LOGIN, error = null) }
    fun showProviders() = _state.update { it.copy(step = IptvEntryStep.PROVIDER, error = null) }
    fun showAccounts() = _state.update { it.copy(step = IptvEntryStep.PROVIDER, error = null) }
    fun showCreateProfile() = _state.update { it.copy(step = IptvEntryStep.CREATE_PROFILE) }

    fun canNavigateBack(step: IptvEntryStep): Boolean = when (step) {
        IptvEntryStep.LOGIN,
        IptvEntryStep.PROFILE,
        IptvEntryStep.CREATE_PROFILE -> true
        IptvEntryStep.PROVIDER -> _state.value.accounts.isNotEmpty()
        else -> false
    }

    fun navigateBack() = _state.update { current ->
        when (current.step) {
            IptvEntryStep.LOGIN -> current.copy(
                step = IptvEntryStep.PROVIDER,
                error = null,
            )
            IptvEntryStep.PROVIDER -> current
            IptvEntryStep.PROFILE -> current.copy(step = IptvEntryStep.PROVIDER, error = null)
            IptvEntryStep.CREATE_PROFILE -> current.copy(
                step = IptvEntryStep.PROVIDER,
                error = null,
            )
            else -> current
        }
    }
    fun updateAccountName(value: String) = _state.update { it.copy(accountName = value, error = null) }
    fun updatePortalUrl(value: String) = _state.update {
        it.copy(
            portalUrl = value,
            error = null,
            requiresInsecureConfirmation = false,
            insecureConnectionConfirmed = false,
        )
    }
    fun updateUsername(value: String) = _state.update {
        it.copy(username = value, error = null, insecureConnectionConfirmed = false)
    }
    fun updatePassword(value: String) = _state.update {
        it.copy(password = value, error = null, insecureConnectionConfirmed = false)
    }
    fun updateProfileName(value: String) = _state.update { it.copy(profileName = value, error = null) }
    fun updateProfileAvatar(value: String) = _state.update { it.copy(profileAvatarKey = value) }
    fun updateProfilePin(value: String) = _state.update {
        it.copy(profilePin = value.filter(Char::isDigit).take(8), error = null)
    }
    fun updateAdultPin(value: String) = _state.update {
        it.copy(adultPin = value.filter(Char::isDigit).take(8), error = null)
    }
    fun updateChildProfile(value: Boolean) = _state.update { it.copy(childProfile = value) }

    fun continueFromServerUrl() {
        val portalUrl = _state.value.portalUrl
        val normalized = try {
            XtreamConnectionParser.normalizePortalUrl(portalUrl)
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(error = error.message ?: "Dirección de servidor no válida") }
            return
        }
        _state.update {
            it.copy(portalUrl = normalized, step = IptvEntryStep.LOGIN, error = null)
        }
    }

    fun pasteConnection(value: String) {
        val parsed = XtreamConnectionParser.parse(value)
        _state.update {
            if (parsed == null) it.copy(pastedLink = value, error = "Invalid Xtream link")
            else it.copy(
                pastedLink = value,
                portalUrl = parsed.portalUrl,
                username = parsed.username,
                password = parsed.password,
                error = null,
                requiresInsecureConfirmation = false,
                insecureConnectionConfirmed = false,
            )
        }
    }

    fun login() {
        val snapshot = _state.value
        if (snapshot.portalUrl.isBlank() || snapshot.username.isBlank() || snapshot.password.isBlank()) {
            _state.update { it.copy(error = "El usuario y la contraseña son obligatorios") }
            return
        }
        val normalizedForCheck = try {
            XtreamConnectionParser.normalizePortalUrl(snapshot.portalUrl)
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(error = error.message ?: "Invalid portal URL") }
            return
        }
        if (normalizedForCheck.startsWith("http://") && !snapshot.insecureConnectionConfirmed) {
            _state.update { it.copy(requiresInsecureConfirmation = true) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null) }
            val temporaryId = "validation-${UUID.randomUUID()}"
            try {
                val normalized = XtreamConnectionParser.normalizePortalUrl(snapshot.portalUrl)
                securePreferences.saveXtreamAuth(
                    temporaryId, normalized, snapshot.username.trim(), snapshot.password
                )
                val response = api.authenticate()
                if (!response.isSuccessful || response.body()?.userInfo?.auth != 1) {
                    error("Invalid credentials or unavailable portal")
                }
                securePreferences.clearXtreamAuth(temporaryId)
                val account = accountRepository.createXtreamAccount(
                    snapshot.accountName.ifBlank { snapshot.username.trim() },
                    normalized,
                    snapshot.username,
                    snapshot.password,
                    allowInsecure = normalized.startsWith("http://"),
                )
                legacyServerDao.upsert(
                    XtreamServer(
                        id = account.id,
                        name = account.name,
                        address = normalized,
                        username = account.username,
                        createdAt = account.createdAt,
                    )
                )
                securePreferences.saveActiveXtreamServerId(account.id)
                selectAccount(account)
            } catch (error: Exception) {
                securePreferences.clearXtreamAuth(temporaryId)
                _state.update { it.copy(isBusy = false, error = error.message ?: "Login failed") }
            }
        }
    }

    fun confirmInsecureConnection() {
        _state.update {
            it.copy(
                requiresInsecureConfirmation = false,
                insecureConnectionConfirmed = true,
            )
        }
        login()
    }

    fun dismissInsecureConfirmation() = _state.update {
        it.copy(requiresInsecureConfirmation = false)
    }

    fun selectAccount(account: IptvAccount) {
        viewModelScope.launch {
            val resolution = accountRepository.activateXtreamAccount(account.id)
            if (resolution !is XtreamAddressResolution.Success) {
                val message = when (resolution) {
                    XtreamAddressResolution.MissingCredentials -> "Credentials must be entered again"
                    XtreamAddressResolution.NoEnabledAddresses -> "No enabled portal address is configured"
                    is XtreamAddressResolution.AllFailed -> "All configured portal addresses are unavailable"
                    is XtreamAddressResolution.Success -> error("unreachable")
                }
                _state.update { it.copy(step = IptvEntryStep.PROVIDER, error = message) }
                return@launch
            }
            legacyServerDao.upsert(
                XtreamServer(
                    id = account.id, name = account.name,
                    address = resolution.streamAddress, port = resolution.streamPort, username = account.username,
                    createdAt = account.createdAt,
                )
            )
            val syncFailure = if (catalogRepository.isExpired(account.id)) {
                _state.update {
                    it.copy(
                        selectedAccount = account, step = IptvEntryStep.SYNCING, isBusy = true, error = null,
                        syncStage = "Conectando con Xtream Codes", syncCompleted = 0, syncTotal = null,
                    )
                }
                runCatching {
                    catalogRepository.synchronizeIfExpired(account.id) { progress ->
                        _state.update {
                            it.copy(syncStage = progress.stage, syncCompleted = progress.completed, syncTotal = progress.total)
                        }
                    }
                }.exceptionOrNull()
            } else null
            if (syncFailure != null && catalogRepository.count(account.id) == 0) {
                _state.update {
                    it.copy(step = IptvEntryStep.PROVIDER, isBusy = false, error = syncFailure.message ?: "No se pudo sincronizar el catálogo")
                }
                return@launch
            }
            val existingProfiles = profileDao.observeProfiles(account.id).first()
            val accountIdentity = existingProfiles.firstOrNull() ?: createAccountIdentity(account)
            _state.update {
                it.copy(
                    selectedAccount = account,
                    profiles = listOf(accountIdentity),
                    selectedProfile = accountIdentity,
                    isBusy = false,
                    error = syncFailure?.let { "No se pudo actualizar. Se usará el catálogo guardado." },
                    step = IptvEntryStep.CONTENT,
                )
            }
        }
    }

    private suspend fun createAccountIdentity(account: IptvAccount): IptvProfile {
        val now = System.currentTimeMillis()
        return IptvProfile(
            id = "account-${account.id}",
            accountId = account.id,
            name = account.name,
            avatarKey = "sunset",
            type = IptvProfileType.ADULT.name,
            metadataLanguage = "es",
            createdAt = now,
            updatedAt = now,
        ).also { profileDao.insertProfile(it) }
    }

    fun createProfile() {
        val snapshot = _state.value
        val account = snapshot.selectedAccount ?: return
        if (snapshot.profileName.isBlank()) {
            _state.update { it.copy(error = "Profile name is required") }
            return
        }
        if (snapshot.profilePin.isNotEmpty() && snapshot.profilePin.length !in 4..8) {
            _state.update { it.copy(error = "PIN must contain 4 to 8 digits") }
            return
        }
        if (snapshot.childProfile && snapshot.profiles.none {
                it.type == IptvProfileType.ADULT.name && it.pinHash != null
            }) {
            _state.update { it.copy(error = "Create an adult profile with a PIN before adding a child profile") }
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val profile = IptvProfile(
                id = UUID.randomUUID().toString(),
                accountId = account.id,
                name = snapshot.profileName.trim(),
                avatarKey = snapshot.profileAvatarKey,
                type = if (snapshot.childProfile) IptvProfileType.CHILD.name else IptvProfileType.ADULT.name,
                pinHash = snapshot.profilePin.takeIf(String::isNotEmpty)?.let {
                    ProfilePinHasher.hash(it.toCharArray())
                },
                metadataLanguage = "es",
                createdAt = now,
                updatedAt = now,
            )
            profileDao.insertProfile(profile)
            if (snapshot.childProfile) {
                parentalControlDao.upsertSettings(
                    IptvParentalSettings(
                        profileId = profile.id,
                        liveTvAllowed = false,
                        downloadsAllowed = false,
                        scheduleEnabled = false,
                        updatedAt = now,
                    )
                )
            }
            selectProfile(profile)
        }
    }

    fun requestParentalControls(profile: IptvProfile) {
        if (profile.type != IptvProfileType.CHILD.name) return
        _state.update {
            it.copy(
                pendingParentalProfile = profile, requiresAdultPin = true,
                adultPin = "", error = null,
            )
        }
    }

    private fun loadParentalControls(profile: IptvProfile) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    parentalEditorProfile = profile, parentalEditorLoading = true,
                    parentalCategories = emptyList(), error = null,
                )
            }
            runCatching {
                val rules = parentalControlDao.getRules(profile.id)
                val allowed = rules?.categories
                    ?.map { it.contentType to it.categoryId }
                    ?.toSet().orEmpty()
                val movieResponse = api.getVodCategories()
                check(movieResponse.isSuccessful) { "Could not load movie categories" }
                val movieCategories = movieResponse.body().orEmpty().map { category ->
                    IptvParentalCategoryOption(
                        "movie", category.categoryId, category.categoryName,
                        ("movie" to category.categoryId) in allowed,
                    )
                }
                val seriesResponse = api.getSeriesCategories()
                check(seriesResponse.isSuccessful) { "Could not load series categories" }
                val seriesCategories = seriesResponse.body().orEmpty().map { category ->
                    IptvParentalCategoryOption(
                        "series", category.categoryId, category.categoryName,
                        ("series" to category.categoryId) in allowed,
                    )
                }
                val schedule = rules?.schedules?.firstOrNull()
                _state.update {
                    it.copy(
                        parentalEditorProfile = profile,
                        parentalCategories = movieCategories + seriesCategories,
                        parentalLiveAllowed = rules?.settings?.liveTvAllowed ?: false,
                        parentalDownloadsAllowed = rules?.settings?.downloadsAllowed ?: false,
                        parentalScheduleEnabled = rules?.settings?.scheduleEnabled ?: false,
                        parentalScheduleStart = IptvScheduleTime.format(schedule?.startMinute ?: 8 * 60),
                        parentalScheduleEnd = IptvScheduleTime.format(schedule?.endMinute ?: 21 * 60),
                        parentalEditorLoading = false,
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(parentalEditorLoading = false, error = error.message ?: "Could not load parental controls")
                }
            }
        }
    }

    fun toggleParentalCategory(contentType: String, categoryId: String) = _state.update { state ->
        state.copy(parentalCategories = state.parentalCategories.map { option ->
            if (option.contentType == contentType && option.categoryId == categoryId)
                option.copy(allowed = !option.allowed) else option
        })
    }
    fun updateParentalLiveAllowed(value: Boolean) = _state.update { it.copy(parentalLiveAllowed = value) }
    fun updateParentalDownloadsAllowed(value: Boolean) = _state.update { it.copy(parentalDownloadsAllowed = value) }
    fun updateParentalScheduleEnabled(value: Boolean) = _state.update { it.copy(parentalScheduleEnabled = value) }
    fun updateParentalScheduleStart(value: String) = _state.update { it.copy(parentalScheduleStart = value, error = null) }
    fun updateParentalScheduleEnd(value: String) = _state.update { it.copy(parentalScheduleEnd = value, error = null) }
    fun dismissParentalEditor() = _state.update {
        it.copy(parentalEditorProfile = null, parentalCategories = emptyList(), error = null)
    }

    fun saveParentalControls() {
        val snapshot = _state.value
        val profile = snapshot.parentalEditorProfile ?: return
        val start = IptvScheduleTime.parse(snapshot.parentalScheduleStart)
        val end = IptvScheduleTime.parse(snapshot.parentalScheduleEnd)
        if (snapshot.parentalScheduleEnabled && (start == null || end == null || start == end)) {
            _state.update { it.copy(error = "Use HH:mm and choose different start and end times") }
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            runCatching { parentalControlDao.replaceRules(
                settings = IptvParentalSettings(
                    profileId = profile.id,
                    liveTvAllowed = snapshot.parentalLiveAllowed,
                    downloadsAllowed = snapshot.parentalDownloadsAllowed,
                    scheduleEnabled = snapshot.parentalScheduleEnabled,
                    updatedAt = now,
                ),
                categories = snapshot.parentalCategories.filter { it.allowed }.map {
                    IptvParentalCategory(profile.id, it.contentType, it.categoryId)
                },
                schedules = if (snapshot.parentalScheduleEnabled) {
                    (1..7).map { day -> IptvParentalSchedule(profile.id, day, start!!, end!!) }
                } else emptyList(),
            ) }.onSuccess { dismissParentalEditor() }
                .onFailure { error ->
                    _state.update { it.copy(error = error.message ?: "Could not save parental controls") }
                }
        }
    }

    fun selectProfile(profile: IptvProfile) {
        _state.update {
            it.copy(
                profiles = (it.profiles + profile).distinctBy { saved -> saved.id },
                selectedProfile = profile,
                step = IptvEntryStep.CONTENT,
                error = null,
            )
        }
    }

    fun recordPlaybackStarted(item: AfinityItem) {
        val profileId = _state.value.selectedProfile?.id ?: return
        viewModelScope.launch { profileLibraryRepository.recordPlaybackStarted(profileId, item) }
    }

    fun toggleFavorite(item: AfinityItem) {
        val profileId = _state.value.selectedProfile?.id ?: return
        viewModelScope.launch { profileLibraryRepository.toggleFavorite(profileId, item) }
    }

    fun toggleFollowed(item: AfinityItem) {
        val profileId = _state.value.selectedProfile?.id ?: return
        viewModelScope.launch { profileLibraryRepository.toggleFollowed(profileId, item) }
    }

    fun requestDownload(item: AfinityItem, categoryId: String?, contentType: String) {
        requestPlayback(IptvParentalAction.DOWNLOAD, categoryId, contentType) {
            val snapshot = _state.value
            val profileId = snapshot.selectedProfile?.id ?: return@requestPlayback
            val accountId = snapshot.selectedAccount?.id ?: return@requestPlayback
            viewModelScope.launch {
                runCatching {
                    downloadRepository.enqueue(profileId, accountId, item, categoryId, contentType)
                }.onFailure { error ->
                    _state.update { it.copy(error = error.message ?: "Could not start download") }
                }
            }
        }
    }

    fun showAddToList(item: AfinityItem) {
        val profileId = _state.value.selectedProfile?.id ?: return
        viewModelScope.launch {
            val lists = profileLibraryRepository.observeLists(profileId).first()
            _state.update { it.copy(availableLists = lists, pendingListItem = item) }
        }
    }

    fun addPendingItemToList(listId: String) {
        val item = _state.value.pendingListItem ?: return
        viewModelScope.launch {
            profileLibraryRepository.addToList(listId, item)
            dismissAddToList()
        }
    }

    fun dismissAddToList() = _state.update {
        it.copy(availableLists = emptyList(), pendingListItem = null)
    }

    fun requestPlayback(
        action: IptvParentalAction,
        categoryId: String?,
        contentType: String?,
        onAllowed: () -> Unit,
    ) {
        val snapshot = _state.value
        val profile = snapshot.selectedProfile ?: return
        val account = snapshot.selectedAccount
        if (action != IptvParentalAction.DOWNLOAD && account?.maxConnections != null &&
            account.activeConnections != null && account.activeConnections >= account.maxConnections
        ) {
            pendingConnectionPlayback = { requestPlaybackAfterConnectionWarning(action, categoryId, contentType, onAllowed) }
            _state.update { it.copy(connectionWarning = "The provider reports " + account.activeConnections + " of " + account.maxConnections + " connections in use. The count may be stale; you can retry playback.") }
            return
        }
        requestPlaybackAfterConnectionWarning(action, categoryId, contentType, onAllowed)
    }

    private fun requestPlaybackAfterConnectionWarning(
        action: IptvParentalAction, categoryId: String?, contentType: String?, onAllowed: () -> Unit,
    ) {
        val profile = _state.value.selectedProfile ?: return
        if (profile.type != IptvProfileType.CHILD.name) {
            onAllowed()
            return
        }
        viewModelScope.launch {
            val rules = parentalControlDao.getRules(profile.id)
            val decision = if (rules == null) {
                IptvParentalDecision.Denied("Parental controls are not configured for this profile")
            } else {
                IptvParentalPolicy.evaluate(rules, action, categoryId, contentType, java.time.LocalDateTime.now())
            }
            when (decision) {
                IptvParentalDecision.Allowed -> onAllowed()
                is IptvParentalDecision.Denied -> _state.update { it.copy(parentalDenial = decision.reason) }
            }
        }
    }

    fun continueAfterConnectionWarning() {
        val action = pendingConnectionPlayback
        pendingConnectionPlayback = null
        _state.update { it.copy(connectionWarning = null) }
        action?.invoke()
    }

    fun dismissConnectionWarning() {
        pendingConnectionPlayback = null
        _state.update { it.copy(connectionWarning = null) }
    }

    fun dismissParentalDenial() = _state.update { it.copy(parentalDenial = null) }

    fun changeProfile() = _state.update {
        it.copy(selectedProfile = null, selectedAccount = null, step = IptvEntryStep.PROVIDER)
    }

    fun dismissAdultPin() = _state.update {
        it.copy(requiresAdultPin = false, adultPin = "", pendingParentalProfile = null)
    }

    fun confirmAdultPin() {
        val snapshot = _state.value
        val valid = snapshot.profiles.asSequence()
            .filter { it.type == IptvProfileType.ADULT.name }
            .mapNotNull(IptvProfile::pinHash)
            .any { ProfilePinHasher.verify(snapshot.adultPin.toCharArray(), it) }
        if (valid) {
            val target = snapshot.pendingParentalProfile
            _state.update {
                it.copy(
                    selectedProfile = if (target == null) null else it.selectedProfile,
                    step = if (target == null) IptvEntryStep.PROFILE else it.step,
                    requiresAdultPin = false, adultPin = "",
                    pendingParentalProfile = null, error = null,
                )
            }
            if (target != null) loadParentalControls(target)
        } else {
            _state.update { it.copy(error = "Incorrect adult PIN") }
        }
    }
}
