package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.models.tmdb.TmdbDetails
import com.streamls.helionplay.data.network.TmdbApiService
import javax.inject.Inject
import timber.log.Timber
import javax.inject.Singleton
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
class IptvTmdbMetadataRepository @Inject constructor(
    private val api: TmdbApiService,
    private val tokens: IptvTmdbTokenRepository,
) {
    suspend fun movie(
        accountId: String, title: String, releaseDate: String?, language: String,
        tmdbId: Int? = null,
    ): TmdbDetails? = metadata(accountId, title, releaseDate, language, tmdbId, true)

    suspend fun series(
        accountId: String, title: String, releaseDate: String?, language: String,
        tmdbId: Int? = null,
    ): TmdbDetails? = metadata(accountId, title, releaseDate, language, tmdbId, false)

    private suspend fun metadata(
        accountId: String, title: String, releaseDate: String?, language: String,
        tmdbId: Int?, movie: Boolean,
    ): TmdbDetails? {
        val token = tokens.getToken(accountId) ?: run {
            Timber.w("TMDB metadata skipped: no read access token for account %s", accountId)
            return null
        }
        val authorization = "Bearer $token"
        val languageTag = language.ifBlank { "en-US" }
        return withTimeoutOrNull(TMDB_DETAIL_TIMEOUT_MS) {
            try {
                val id = tmdbId ?: run {
                    val year = IptvTmdbMatcher.extractYear(releaseDate ?: title)
                    val results = if (movie) {
                        api.searchMovies(authorization, IptvTmdbMatcher.normalize(title), languageTag, year).results
                    } else {
                        api.searchSeries(authorization, IptvTmdbMatcher.normalize(title), languageTag, year).results
                    }
                    IptvTmdbMatcher.best(title, year, results)?.id ?: return@withTimeoutOrNull null
                }
                val imageLanguages = listOf(languageTag.substringBefore('-'), "en", "null")
                    .distinct().joinToString(",")
                if (movie) api.getIptvMovieDetails(
                    authorization = authorization, id = id, language = languageTag,
                    includeImageLanguage = imageLanguages,
                ) else api.getIptvSeriesDetails(
                    authorization = authorization, id = id, language = languageTag,
                    includeImageLanguage = imageLanguages,
                )
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                Timber.w(error, "TMDB metadata request failed for %s", title)
                null
            }
        }.also { result ->
            if (result == null) Timber.d("TMDB metadata unavailable or timed out for %s", title)
        }
    }

    private companion object { const val TMDB_DETAIL_TIMEOUT_MS = 8_000L }
}
