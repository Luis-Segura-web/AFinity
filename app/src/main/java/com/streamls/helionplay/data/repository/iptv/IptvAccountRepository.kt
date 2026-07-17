package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.database.dao.IptvAccountDao
import com.streamls.helionplay.data.database.dao.IptvAccountWithRelations
import com.streamls.helionplay.data.models.iptv.IptvAccount
import com.streamls.helionplay.data.models.iptv.IptvAccountAddress
import com.streamls.helionplay.data.models.iptv.IptvProvider
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.network.XtreamApiService
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class IptvAccountRepository
@Inject
constructor(
    private val accountDao: IptvAccountDao,
    private val securePreferences: SecurePreferencesRepository,
    private val api: XtreamApiService,
) {
    fun observeAccounts(): Flow<List<IptvAccountWithRelations>> = accountDao.observeAccounts()
    suspend fun getAccounts(): List<IptvAccountWithRelations> = accountDao.getAccounts()

    suspend fun deleteAccount(accountId: String) {
        val relation = accountDao.getAccount(accountId) ?: return
        accountDao.deleteAccount(relation.account)
        securePreferences.clearXtreamAuth(accountId)
    }

    suspend fun activateXtreamAccount(accountId: String): XtreamAddressResolution {
        val relation = accountDao.getAccount(accountId)
            ?: return XtreamAddressResolution.NoEnabledAddresses
        val auth = securePreferences.getXtreamAuth(accountId)
            ?: return XtreamAddressResolution.MissingCredentials
        val addresses = XtreamAddressPolicy.ordered(relation.addresses)
        if (addresses.isEmpty()) return XtreamAddressResolution.NoEnabledAddresses

        for (address in addresses) {
            securePreferences.saveXtreamAuth(
                accountId, address.normalizedUrl, auth.username, auth.password
            )
            val authResponse = runCatching {
                val response = api.authenticate()
                response.body()?.takeIf { response.isSuccessful && it.userInfo?.auth == 1 }
            }.getOrNull()
            if (authResponse != null) {
                val now = System.currentTimeMillis()
                val userInfo = authResponse.userInfo
                accountDao.updateAddress(address.copy(lastSuccessfulAt = now))
                accountDao.updateAccount(
                    relation.account.copy(
                        subscriptionStatus = userInfo?.status,
                        expirationEpochSeconds = userInfo?.expDate?.toLongOrNull(),
                        isTrial = userInfo?.isTrial?.let { it == "1" },
                        activeConnections = userInfo?.activeConnections?.toIntOrNull(),
                        maxConnections = userInfo?.maxConnections?.toIntOrNull(),
                        allowedOutputFormats = IptvSubscriptionStatus.normalizedFormats(
                            userInfo?.allowedOutputFormats
                        ),
                        lastValidatedAt = now,
                        updatedAt = now,
                    )
                )
                securePreferences.saveActiveXtreamServerId(accountId)
                val serverInfo = authResponse.serverInfo
                val endpoint = XtreamStreamingEndpointResolver.resolve(
                    portalUrl = address.normalizedUrl, advertisedUrl = serverInfo?.url,
                    advertisedProtocol = serverInfo?.serverProtocol, httpPort = serverInfo?.port,
                    httpsPort = serverInfo?.httpsPort,
                )
                return XtreamAddressResolution.Success(
                    address = address, streamAddress = endpoint.address, streamPort = endpoint.port,
                )
            }
        }

        securePreferences.saveXtreamAuth(accountId, auth.address, auth.username, auth.password)
        return XtreamAddressResolution.AllFailed(addresses.map(IptvAccountAddress::normalizedUrl))
    }

    suspend fun updateExpirationNotifications(
        accountId: String, enabled: Boolean, days: Set<Int>,
    ) {
        require(days.isNotEmpty()) { "At least one notification day is required" }
        val relation = requireNotNull(accountDao.getAccount(accountId)) { "Account not found" }
        val now = System.currentTimeMillis()
        accountDao.updateAccount(
            relation.account.copy(
                expirationNotificationsEnabled = enabled,
                expirationNotificationDays = days.sortedDescending().joinToString(","),
                updatedAt = now,
            )
        )
    }

    suspend fun updateXmltv(
        accountId: String, enabled: Boolean, url: String, offsetMinutes: Int,
    ) {
        require(offsetMinutes in -1080..1080) { "EPG offset must be between -1080 and 1080 minutes" }
        if (enabled) {
            require(url.startsWith("https://") || url.startsWith("http://")) { "Enter a valid XMLTV URL" }
            securePreferences.saveIptvXmltvUrl(accountId, url.trim())
        } else {
            securePreferences.clearIptvXmltvUrl(accountId)
        }
        val relation = requireNotNull(accountDao.getAccount(accountId)) { "Account not found" }
        accountDao.updateAccount(relation.account.copy(
            xmltvEnabled = enabled, epgOffsetMinutes = offsetMinutes, updatedAt = System.currentTimeMillis(),
        ))
    }

    suspend fun addAddress(
        accountId: String, portalUrl: String, priority: Int, allowInsecure: Boolean,
    ): IptvAccountAddress {
        require(accountDao.getAccount(accountId) != null) { "Account not found" }
        val normalizedUrl = XtreamConnectionParser.normalizePortalUrl(portalUrl)
        val address = IptvAccountAddress(
            id = UUID.randomUUID().toString(), accountId = accountId,
            url = portalUrl.trim(), normalizedUrl = normalizedUrl,
            priority = priority.coerceAtLeast(0), allowInsecure = allowInsecure, enabled = true,
        )
        accountDao.insertAddress(address)
        return address
    }

    suspend fun createXtreamAccount(
        name: String,
        portalUrl: String,
        username: String,
        password: String,
        allowInsecure: Boolean,
    ): IptvAccount {
        require(name.isNotBlank()) { "Account name is required" }
        require(username.isNotBlank()) { "Username is required" }
        require(password.isNotBlank()) { "Password is required" }

        val normalizedUrl = XtreamConnectionParser.normalizePortalUrl(portalUrl)
        val identityHash = identityHash(normalizedUrl, username, password)
        accountDao.findByIdentityHash(identityHash)?.let { return it }

        val now = System.currentTimeMillis()
        val account = IptvAccount(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            provider = IptvProvider.XTREAM_CODES.name,
            identityHash = identityHash,
            username = username.trim(),
            xmltvEnabled = true,
            createdAt = now,
            updatedAt = now,
        )
        val address = IptvAccountAddress(
            id = UUID.randomUUID().toString(),
            accountId = account.id,
            url = portalUrl.trim(),
            normalizedUrl = normalizedUrl,
            priority = 0,
            allowInsecure = allowInsecure,
            enabled = true,
        )

        securePreferences.saveXtreamAuth(account.id, normalizedUrl, username.trim(), password)
        val xmltvUrl = normalizedUrl.trimEnd('/') + "/xmltv.php?username=" +
            java.net.URLEncoder.encode(username.trim(), Charsets.UTF_8.name()) + "&password=" +
            java.net.URLEncoder.encode(password, Charsets.UTF_8.name())
        securePreferences.saveIptvXmltvUrl(account.id, xmltvUrl)
        try {
            accountDao.insertAccountWithAddress(account, address)
        } catch (error: Exception) {
            securePreferences.clearXtreamAuth(account.id)
            throw error
        }
        return account
    }

    suspend fun updateXtreamAccount(accountId: String, name: String, portalUrl: String, username: String, password: String) {
        require(name.isNotBlank()) { "Account name is required" }
        require(username.isNotBlank()) { "Username is required" }
        require(password.isNotBlank()) { "Password is required" }
        val relation = requireNotNull(accountDao.getAccount(accountId)) { "Account not found" }
        val normalizedUrl = XtreamConnectionParser.normalizePortalUrl(portalUrl)
        val identityHash = identityHash(normalizedUrl, username, password)
        val duplicate = accountDao.findByIdentityHash(identityHash)
        require(duplicate == null || duplicate.id == accountId) { "This Xtream account already exists" }
        accountDao.updateAccount(relation.account.copy(name = name.trim(), username = username.trim(), identityHash = identityHash, updatedAt = System.currentTimeMillis()))
        val primary = relation.addresses.minByOrNull { it.priority }
        if (primary == null) addAddress(accountId, normalizedUrl, 0, normalizedUrl.startsWith("http://"))
        else accountDao.updateAddress(primary.copy(url = portalUrl.trim(), normalizedUrl = normalizedUrl, allowInsecure = normalizedUrl.startsWith("http://"), lastSuccessfulAt = null))
        securePreferences.saveXtreamAuth(accountId, normalizedUrl, username.trim(), password)
        val xmltvUrl = normalizedUrl.trimEnd('/') + "/xmltv.php?username=" + java.net.URLEncoder.encode(username.trim(), Charsets.UTF_8.name()) + "&password=" + java.net.URLEncoder.encode(password, Charsets.UTF_8.name())
        securePreferences.saveIptvXmltvUrl(accountId, xmltvUrl)
        securePreferences.saveIptvCatalogLastSync(accountId, 0L)
    }

    private fun identityHash(portalUrl: String, username: String, password: String): String {
        val input = "$portalUrl\u0000${username.trim()}\u0000$password"
        return MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
    }
}
