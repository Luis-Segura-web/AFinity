package com.streamls.helionplay.data.repository.vod

import androidx.core.net.toUri
import com.streamls.helionplay.data.database.dao.XtreamServerDao
import com.streamls.helionplay.data.database.dao.IptvCatalogDao
import com.streamls.helionplay.data.models.livetv.XtreamStreamUrlBuilder
import com.streamls.helionplay.data.models.media.AfinityImages
import com.streamls.helionplay.data.models.media.AfinityExternalUrl
import com.streamls.helionplay.data.models.media.AfinitySource
import com.streamls.helionplay.data.models.media.AfinitySourceType
import com.streamls.helionplay.data.models.server.XtreamServer
import com.streamls.helionplay.data.models.vod.XtreamCategory
import com.streamls.helionplay.data.models.vod.XtreamEpisode
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.models.vod.XtreamCredit
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.data.models.xtream.XtreamEpisodeDto
import com.streamls.helionplay.data.models.xtream.XtreamSeriesDto
import com.streamls.helionplay.data.models.xtream.XtreamVodStreamDto
import com.streamls.helionplay.data.network.XtreamApiService
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.iptv.IptvTmdbMetadataRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

@Singleton
class XtreamVodRepositoryImpl
@Inject
constructor(
    private val xtreamApiService: XtreamApiService,
    private val xtreamServerDao: XtreamServerDao,
    private val catalogDao: IptvCatalogDao,
    private val securePreferencesRepository: SecurePreferencesRepository,
    private val tmdbMetadata: IptvTmdbMetadataRepository,
) : XtreamVodRepository {

    private val cacheMutex = Mutex()
    private var movieCache: Map<UUID, XtreamVodStreamDto> = emptyMap()
    private var seriesCache: Map<UUID, XtreamSeriesDto> = emptyMap()

    private fun JsonElement?.providerId(): String? = (this as? JsonPrimitive)?.contentOrNull
        ?.trim()?.takeIf { it.isNotBlank() && it != "0" && it.lowercase() != "null" }

    private fun String?.imageUri() = this?.trim()?.takeIf(String::isNotBlank)?.let { value ->
        val safe = if (value.startsWith("http://image.tmdb.org/", ignoreCase = true))
            "https://" + value.substringAfter("://") else value
        safe.toUri()
    }

    private fun movieUuid(serverId: String, streamId: Int): UUID =
        UUID.nameUUIDFromBytes("xtream:$serverId:vod:$streamId".toByteArray())

    private fun seriesUuid(serverId: String, seriesId: Int): UUID =
        UUID.nameUUIDFromBytes("xtream:$serverId:series:$seriesId".toByteArray())

    private fun episodeUuid(serverId: String, episodeId: String): UUID =
        UUID.nameUUIDFromBytes("xtream:$serverId:episode:$episodeId".toByteArray())

    private suspend fun ensureContext(): Pair<XtreamServer, Pair<String, String>>? {
        val serverId = securePreferencesRepository.getActiveXtreamServerId() ?: return null
        if (securePreferencesRepository.getCachedXtreamAddress() == null) {
            securePreferencesRepository.switchXtreamContext(serverId)
        }
        val server = xtreamServerDao.getById(serverId) ?: return null
        val username = securePreferencesRepository.getCachedXtreamUsername() ?: return null
        val password = securePreferencesRepository.getCachedXtreamPassword() ?: return null
        return server to (username to password)
    }

    override suspend fun hasActiveServer(): Boolean = ensureContext() != null

    private fun XtreamVodStreamDto.toAfinityMovie(
        server: XtreamServer,
        username: String,
        password: String,
    ): XtreamMovie {
        val uuid = movieUuid(server.id, streamId)
        val ext = containerExtension?.takeIf { it.isNotBlank() } ?: "mp4"
        val streamUrl =
            XtreamStreamUrlBuilder.vodUrl(
                host = server.address,
                port = server.port,
                username = username,
                password = password,
                vodId = streamId,
                ext = ext,
            )
        return XtreamMovie(
            id = uuid,
            name = name.orEmpty(),
            images = AfinityImages(primary = streamIcon.imageUri()),
            canDownload = true,
            streamId = streamId,
            categoryId = categoryId,
            providerIds = (tmdbId.providerId() ?: tmdb.providerId())?.let { mapOf("Tmdb" to it) },
            rating = rating?.toFloatOrNull() ?: rating5based?.toFloat(),
            genre = null,
            releaseDate = added,
            dateAddedEpochSeconds = added?.toLongOrNull(),
            sources =
                listOf(
                    AfinitySource(
                        id = streamId.toString(),
                        name = name.orEmpty(),
                        type = AfinitySourceType.REMOTE,
                        path = streamUrl,
                        size = 0,
                        mediaStreams = emptyList(),
                        container = ext,
                    )
                ),
        )
    }

    override suspend fun getMovieCategories(): List<XtreamCategory> {
        ensureContext() ?: return emptyList()
        return try {
            xtreamApiService
                .getVodCategories()
                .body()
                .orEmpty()
                .map { XtreamCategory(id = it.categoryId, name = it.categoryName) }
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream VOD categories")
            emptyList()
        }
    }

    override suspend fun getMovies(categoryId: String?, limit: Int?): List<XtreamMovie> {
        val (server, credentials) = ensureContext() ?: return emptyList()
        val (username, password) = credentials
        return try {
            val dtos = xtreamApiService.getVodStreams(categoryId).body().orEmpty()
            cacheMutex.withLock {
                movieCache = dtos.associateBy { movieUuid(server.id, it.streamId) }
            }
            dtos.asSequence().let { rows ->
                if (limit != null) rows.take(limit.coerceAtLeast(0)) else rows
            }.map { it.toAfinityMovie(server, username, password) }.toList()
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream VOD streams")
            emptyList()
        }
    }

    override suspend fun getMovieDetails(movieId: UUID, metadataLanguage: String): XtreamMovie? {
        val (server, credentials) = ensureContext() ?: return null
        var dto = cacheMutex.withLock { movieCache[movieId] }
        if (dto == null) {
            dto = catalogDao.getItem(server.id, movieId.toString())?.let { item ->
                val streamId = item.providerItemId.toIntOrNull() ?: return null
                XtreamVodStreamDto(
                    streamId = streamId, name = item.title, streamIcon = item.imageUrl,
                    categoryId = item.categoryId,
                    tmdbId = item.tmdbId?.let(::JsonPrimitive),
                )
            }
            dto?.let { resolved -> cacheMutex.withLock { movieCache = movieCache + (movieId to resolved) } }
        }
        val baseDto = dto ?: return null
        val movie = baseDto.toAfinityMovie(server, credentials.first, credentials.second)
        return try {
            coroutineScope {
            val knownTmdbId = movie.providerIds?.get("Tmdb")?.toIntOrNull()
            val vodInfoDeferred = async {
                withTimeoutOrNull(XTREAM_DETAIL_TIMEOUT_MS) {
                    xtreamApiService.getVodInfo(baseDto.streamId.toString()).body()
                }
            }
            val directTmdbDeferred = knownTmdbId?.let { id ->
                async {
                    tmdbMetadata.movie(
                        server.id, movie.name, movie.releaseDate, metadataLanguage, id,
                    )
                }
            }
            val vodInfo = vodInfoDeferred.await()
            val info = vodInfo?.info
            val detailTmdbId = info?.tmdbId.providerId() ?: info?.tmdb.providerId()
                ?: vodInfo?.movieData?.tmdbId.providerId() ?: vodInfo?.movieData?.tmdb.providerId()
            val movieWithProviderId = movie.copy(
                providerIds = movie.providerIds ?: detailTmdbId?.let { mapOf("Tmdb" to it) },
            )
            movieWithProviderId.providerIds?.get("Tmdb")?.let {
                catalogDao.updateTmdbId(server.id, movieId.toString(), it)
            }
            val providerMovie = if (info != null) {
                movieWithProviderId.copy(
                    overview = info.plot.orEmpty(), genre = info.genre,
                    releaseDate = info.releaseDate ?: info.releaseDateAlt ?: movieWithProviderId.releaseDate,
                    images = movieWithProviderId.images.copy(
                        primary = movieWithProviderId.images.primary ?: (info.coverBig ?: info.movieImage).imageUri(),
                        backdrop = info.backdropPath?.firstOrNull().imageUri(),
                    ),
                )
            } else movieWithProviderId
            val tmdb = directTmdbDeferred?.await() ?: tmdbMetadata.movie(
                    server.id, providerMovie.name, providerMovie.releaseDate, metadataLanguage,
                    providerMovie.providerIds?.get("Tmdb")?.toIntOrNull(),
                )
            if (tmdb == null) providerMovie else {
                catalogDao.updateTmdbId(server.id, movieId.toString(), tmdb.id.toString())
                providerMovie.copy(
                originalTitle = providerMovie.originalTitle ?: tmdb.originalTitle,
                overview = providerMovie.overview.ifBlank { tmdb.overview.orEmpty() },
                genre = providerMovie.genre?.takeIf(String::isNotBlank) ?: tmdb.genres.joinToString(", ") { it.name }.ifBlank { null },
                rating = providerMovie.rating ?: tmdb.voteAverage?.toFloat(),
                releaseDate = providerMovie.releaseDate ?: tmdb.releaseDate,
                runtimeTicks = providerMovie.runtimeTicks.takeIf { it > 0 } ?: ((tmdb.runtime ?: 0).toLong() * 60L * 10_000_000L),
                tagline = tmdb.tagline?.takeIf(String::isNotBlank),
                status = tmdb.status,
                cast = tmdb.credits?.cast.orEmpty().take(30).map {
                    XtreamCredit(it.id, it.name, it.character.orEmpty(), it.profilePath?.let { path -> "https://image.tmdb.org/t/p/w342" + path })
                },
                directors = tmdb.credits?.crew.orEmpty().filter { it.job == "Director" }.map {
                    XtreamCredit(it.id, it.name, it.job.orEmpty(), it.profilePath?.let { path -> "https://image.tmdb.org/t/p/w342" + path })
                },
                writers = tmdb.credits?.crew.orEmpty().filter { it.job in setOf("Writer", "Screenplay", "Story") }.distinctBy { it.id }.map {
                    XtreamCredit(it.id, it.name, it.job.orEmpty(), it.profilePath?.let { path -> "https://image.tmdb.org/t/p/w342" + path })
                },
                trailerUrl = tmdb.videos?.results.orEmpty().firstOrNull { it.site == "YouTube" && it.type == "Trailer" && it.official != false }
                    ?.key?.let { "https://www.youtube.com/watch?v=" + it },
                officialRating = tmdb.releaseDates?.results?.firstOrNull { it.country == "US" }?.releases
                    ?.firstOrNull { !it.certification.isNullOrBlank() }?.certification,
                externalUrls = buildList {
                    tmdb.homepage?.takeIf(String::isNotBlank)?.let { add(AfinityExternalUrl("Homepage", it)) }
                    tmdb.externalIds?.imdbId?.takeIf(String::isNotBlank)?.let { add(AfinityExternalUrl("IMDb", "https://www.imdb.com/title/" + it)) }
                    add(AfinityExternalUrl("TMDB", "https://www.themoviedb.org/movie/" + tmdb.id))
                },
                providerIds = (providerMovie.providerIds.orEmpty() + ("Tmdb" to tmdb.id.toString())),
                images = providerMovie.images.copy(
                    primary = providerMovie.images.primary ?: tmdb.posterPath?.let { "https://image.tmdb.org/t/p/w780".toUri() },
                    backdrop = providerMovie.images.backdrop ?: tmdb.backdropPath?.let { "https://image.tmdb.org/t/p/w1280".toUri() },
                    logo = providerMovie.images.logo ?: tmdb.images?.logos?.firstOrNull()?.filePath
                        ?.let { "https://image.tmdb.org/t/p/w500$it".toUri() },
                ),
            )
            }
            }
        } catch (e: Exception) {
            Timber.w(e, "Failed to load Xtream VOD info for $movieId")
            movie
        }
    }

    private fun XtreamSeriesDto.toAfinitySeries(server: XtreamServer): XtreamSeries {
        val uuid = seriesUuid(server.id, seriesId)
        return XtreamSeries(
            id = uuid,
            name = name.orEmpty(),
            overview = plot.orEmpty(),
            images = AfinityImages(primary = cover.imageUri()),
            seriesId = seriesId,
            categoryId = categoryId,
            providerIds = (tmdbId.providerId() ?: tmdb.providerId())?.let { mapOf("Tmdb" to it) },
            rating = rating?.toFloatOrNull() ?: rating5based?.toFloat(),
            genre = genre,
            releaseDate = releaseDate ?: releaseDateAlt,
            dateAddedEpochSeconds = lastModified?.toLongOrNull(),
            cast = cast,
            director = director,
        )
    }

    override suspend fun getSeriesCategories(): List<XtreamCategory> {
        ensureContext() ?: return emptyList()
        return try {
            xtreamApiService
                .getSeriesCategories()
                .body()
                .orEmpty()
                .map { XtreamCategory(id = it.categoryId, name = it.categoryName) }
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream series categories")
            emptyList()
        }
    }

    override suspend fun getSeriesList(categoryId: String?, limit: Int?): List<XtreamSeries> {
        val (server, _) = ensureContext() ?: return emptyList()
        return try {
            val dtos = xtreamApiService.getSeries(categoryId).body().orEmpty()
            cacheMutex.withLock {
                seriesCache = dtos.associateBy { seriesUuid(server.id, it.seriesId) }
            }
            dtos.asSequence().let { rows ->
                if (limit != null) rows.take(limit.coerceAtLeast(0)) else rows
            }.map { it.toAfinitySeries(server) }.toList()
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream series")
            emptyList()
        }
    }

    private fun XtreamEpisodeDto.toAfinityEpisode(
        server: XtreamServer,
        username: String,
        password: String,
        seriesDto: XtreamSeriesDto,
        seasonNumber: Int,
    ): XtreamEpisode {
        val uuid = episodeUuid(server.id, id)
        val ext = containerExtension?.takeIf { it.isNotBlank() } ?: "mp4"
        val streamUrl =
            XtreamStreamUrlBuilder.seriesEpisodeUrl(
                host = server.address,
                port = server.port,
                username = username,
                password = password,
                episodeId = id,
                ext = ext,
            )
        return XtreamEpisode(
            id = uuid,
            name = title?.takeIf { it.isNotBlank() } ?: "Episode ${episodeNum ?: 0}",
            overview = info?.plot.orEmpty(),
            images = AfinityImages(primary = info?.movieImage?.takeIf { it.isNotBlank() }?.toUri()),
            canDownload = true,
            episodeId = id,
            seriesId = seriesDto.seriesId,
            seriesName = seriesDto.name.orEmpty(),
            seasonNumber = seasonNumber,
            episodeNumber = episodeNum ?: 0,
            sources =
                listOf(
                    AfinitySource(
                        id = id,
                        name = title.orEmpty(),
                        type = AfinitySourceType.REMOTE,
                        path = streamUrl,
                        size = 0,
                        mediaStreams = emptyList(),
                        container = ext,
                    )
                ),
        )
    }

    override suspend fun getSeriesDetails(
        seriesId: UUID, metadataLanguage: String
    ): Pair<XtreamSeries, Map<Int, List<XtreamEpisode>>>? {
        val (server, credentials) = ensureContext() ?: return null
        val (username, password) = credentials
        var dto = cacheMutex.withLock { seriesCache[seriesId] }
        if (dto == null) {
            dto = catalogDao.getItem(server.id, seriesId.toString())?.let { item ->
                val providerId = item.providerItemId.toIntOrNull() ?: return null
                XtreamSeriesDto(
                    seriesId = providerId, name = item.title, cover = item.imageUrl,
                    categoryId = item.categoryId,
                    tmdbId = item.tmdbId?.let(::JsonPrimitive),
                )
            }
            dto?.let { resolved -> cacheMutex.withLock { seriesCache = seriesCache + (seriesId to resolved) } }
        }
        val seriesDto = dto ?: return null

        return try {
            coroutineScope {
            val baseSeries = seriesDto.toAfinitySeries(server)
            val knownTmdbId = baseSeries.providerIds?.get("Tmdb")?.toIntOrNull()
            val infoDeferred = async {
                withTimeoutOrNull(XTREAM_DETAIL_TIMEOUT_MS) {
                    xtreamApiService.getSeriesInfo(seriesDto.seriesId.toString()).body()
                }
            }
            val directTmdbDeferred = knownTmdbId?.let { id ->
                async {
                    tmdbMetadata.series(
                        server.id, baseSeries.name, baseSeries.releaseDate, metadataLanguage, id,
                    )
                }
            }
            val info = infoDeferred.await()
            val series =
                baseSeries.let { base ->
                    if (info?.info != null) {
                        base.copy(
                            overview = info.info.plot.orEmpty().ifBlank { base.overview },
                            genre = info.info.genre ?: base.genre,
                            providerIds = base.providerIds ?: (info.info.tmdbId.providerId() ?: info.info.tmdb.providerId())
                                ?.let { mapOf("Tmdb" to it) },
                        )
                    } else {
                        base
                    }
                }
            series.providerIds?.get("Tmdb")?.let {
                catalogDao.updateTmdbId(server.id, seriesId.toString(), it)
            }
            val tmdb = directTmdbDeferred?.await() ?: tmdbMetadata.series(
                    server.id, series.name, series.releaseDate, metadataLanguage,
                    series.providerIds?.get("Tmdb")?.toIntOrNull(),
                )
            val enrichedSeries = if (tmdb == null) series else {
                catalogDao.updateTmdbId(server.id, seriesId.toString(), tmdb.id.toString())
                series.copy(
                originalTitle = series.originalTitle ?: tmdb.originalName,
                overview = series.overview.ifBlank { tmdb.overview.orEmpty() },
                genre = series.genre?.takeIf(String::isNotBlank) ?: tmdb.genres.joinToString(", ") { it.name }.ifBlank { null },
                rating = series.rating ?: tmdb.voteAverage?.toFloat(),
                    releaseDate = series.releaseDate ?: tmdb.firstAirDate,
                    tagline = tmdb.tagline?.takeIf(String::isNotBlank),
                    status = tmdb.status,
                    castCredits = tmdb.credits?.cast.orEmpty().take(30).map {
                        XtreamCredit(it.id, it.name, it.character.orEmpty(), it.profilePath?.let { path -> "https://image.tmdb.org/t/p/w342" + path })
                    },
                    directors = tmdb.credits?.crew.orEmpty().filter { it.job == "Director" }.map {
                        XtreamCredit(it.id, it.name, it.job.orEmpty(), it.profilePath?.let { path -> "https://image.tmdb.org/t/p/w342" + path })
                    },
                    writers = tmdb.credits?.crew.orEmpty().filter { it.job in setOf("Writer", "Screenplay", "Story") }.distinctBy { it.id }.map {
                        XtreamCredit(it.id, it.name, it.job.orEmpty(), it.profilePath?.let { path -> "https://image.tmdb.org/t/p/w342" + path })
                    },
                    trailerUrl = tmdb.videos?.results.orEmpty().firstOrNull {
                        it.site == "YouTube" && it.type == "Trailer" && it.official != false
                    }?.key?.let { "https://www.youtube.com/watch?v=" + it },
                    externalUrls = buildList {
                        tmdb.homepage?.takeIf(String::isNotBlank)?.let { add(AfinityExternalUrl("Homepage", it)) }
                        tmdb.externalIds?.imdbId?.takeIf(String::isNotBlank)?.let { add(AfinityExternalUrl("IMDb", "https://www.imdb.com/title/" + it)) }
                        add(AfinityExternalUrl("TMDB", "https://www.themoviedb.org/tv/" + tmdb.id))
                    },
                providerIds = series.providerIds.orEmpty() + ("Tmdb" to tmdb.id.toString()),
                images = series.images.copy(
                    primary = series.images.primary ?: tmdb.posterPath?.let { "https://image.tmdb.org/t/p/w780".toUri() },
                    backdrop = series.images.backdrop ?: tmdb.backdropPath?.let { "https://image.tmdb.org/t/p/w1280".toUri() },
                    logo = series.images.logo ?: tmdb.images?.logos?.firstOrNull()?.filePath
                        ?.let { "https://image.tmdb.org/t/p/w500$it".toUri() },
                ),
                )
            }
            val seriesWithSeasons = enrichedSeries.copy(
                seasonImages = info?.seasons.orEmpty().mapNotNull { season ->
                    val number = season.seasonNumber ?: return@mapNotNull null
                    val cover = season.cover.imageUri()?.toString() ?: return@mapNotNull null
                    number to cover
                }.toMap(),
                seasonEpisodeCounts = info?.episodes.orEmpty().mapNotNull { (season, episodes) ->
                    season.toIntOrNull()?.let { it to episodes.size }
                }.toMap(),
            )
            val episodesBySeason =
                info?.episodes.orEmpty().entries.associate { (seasonKey, episodeDtos) ->
                    val seasonNumber = seasonKey.toIntOrNull() ?: 0
                    seasonNumber to
                        episodeDtos.map {
                            it.toAfinityEpisode(server, username, password, seriesDto, seasonNumber)
                        }
                }
            seriesWithSeasons to episodesBySeason
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream series info for $seriesId")
            null
        }
    }

    private companion object { const val XTREAM_DETAIL_TIMEOUT_MS = 10_000L }
}
