package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.BuildConfig
import com.streamls.helionplay.data.network.TmdbApiService
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IptvTmdbTokenRepository @Inject constructor(
    private val securePreferences: SecurePreferencesRepository,
    private val api: TmdbApiService,
) {
    suspend fun getToken(accountId: String): String? =
        securePreferences.getTmdbApiKey(accountId, IPTV_SCOPE)?.takeIf(String::isNotBlank)
            ?: BuildConfig.TMDB_READ_ACCESS_TOKEN.takeIf(String::isNotBlank)

    suspend fun saveOverride(accountId: String, token: String) {
        val normalized = token.removePrefix("Bearer ").trim()
        require(normalized.isNotBlank()) { "TMDB token is required" }
        require(validate(normalized)) { "TMDB rejected the read access token" }
        securePreferences.saveTmdbApiKey(accountId, IPTV_SCOPE, normalized)
    }

    suspend fun validate(token: String): Boolean = runCatching {
        val normalized = token.removePrefix("Bearer ").trim()
        api.validateReadAccessToken("Bearer $normalized").isSuccessful
    }.getOrDefault(false)

    companion object { private const val IPTV_SCOPE = "iptv" }
}
