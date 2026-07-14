package com.makd.afinity.data.repository.vod

import androidx.core.net.toUri
import com.makd.afinity.data.database.dao.XtreamServerDao
import com.makd.afinity.data.models.livetv.XtreamStreamUrlBuilder
import com.makd.afinity.data.models.media.AfinityImages
import com.makd.afinity.data.models.media.AfinitySource
import com.makd.afinity.data.models.media.AfinitySourceType
import com.makd.afinity.data.models.server.XtreamServer
import com.makd.afinity.data.models.vod.XtreamCategory
import com.makd.afinity.data.models.vod.XtreamEpisode
import com.makd.afinity.data.models.vod.XtreamMovie
import com.makd.afinity.data.models.vod.XtreamSeries
import com.makd.afinity.data.models.xtream.XtreamEpisodeDto
import com.makd.afinity.data.models.xtream.XtreamSeriesDto
import com.makd.afinity.data.models.xtream.XtreamVodStreamDto
import com.makd.afinity.data.network.XtreamApiService
import com.makd.afinity.data.repository.SecurePreferencesRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

@Singleton
class XtreamVodRepositoryImpl
@Inject
constructor(
    private val xtreamApiService: XtreamApiService,
    private val xtreamServerDao: XtreamServerDao,
    private val securePreferencesRepository: SecurePreferencesRepository,
) : XtreamVodRepository {

    private val cacheMutex = Mutex()
    private var movieCache: Map<UUID, XtreamVodStreamDto> = emptyMap()
    private var seriesCache: Map<UUID, XtreamSeriesDto> = emptyMap()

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
            images = AfinityImages(primary = streamIcon?.takeIf { it.isNotBlank() }?.toUri()),
            streamId = streamId,
            categoryId = categoryId,
            rating = rating?.toFloatOrNull() ?: rating5based?.toFloat(),
            genre = null,
            releaseDate = added,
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

    override suspend fun getMovies(categoryId: String?): List<XtreamMovie> {
        val (server, credentials) = ensureContext() ?: return emptyList()
        val (username, password) = credentials
        return try {
            val dtos = xtreamApiService.getVodStreams(categoryId).body().orEmpty()
            cacheMutex.withLock {
                movieCache = dtos.associateBy { movieUuid(server.id, it.streamId) }
            }
            dtos.map { it.toAfinityMovie(server, username, password) }
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream VOD streams")
            emptyList()
        }
    }

    override suspend fun getMovieDetails(movieId: UUID): XtreamMovie? {
        val (server, credentials) = ensureContext() ?: return null
        var dto = cacheMutex.withLock { movieCache[movieId] }
        if (dto == null) {
            getMovies()
            dto = cacheMutex.withLock { movieCache[movieId] }
        }
        val baseDto = dto ?: return null
        val movie = baseDto.toAfinityMovie(server, credentials.first, credentials.second)
        return try {
            val info = xtreamApiService.getVodInfo(baseDto.streamId.toString()).body()?.info
            if (info != null) {
                movie.copy(overview = info.plot.orEmpty(), genre = info.genre)
            } else {
                movie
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
            images = AfinityImages(primary = cover?.takeIf { it.isNotBlank() }?.toUri()),
            seriesId = seriesId,
            categoryId = categoryId,
            rating = rating?.toFloatOrNull() ?: rating5based?.toFloat(),
            genre = genre,
            releaseDate = releaseDate ?: releaseDateAlt,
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

    override suspend fun getSeriesList(categoryId: String?): List<XtreamSeries> {
        val (server, _) = ensureContext() ?: return emptyList()
        return try {
            val dtos = xtreamApiService.getSeries(categoryId).body().orEmpty()
            cacheMutex.withLock {
                seriesCache = dtos.associateBy { seriesUuid(server.id, it.seriesId) }
            }
            dtos.map { it.toAfinitySeries(server) }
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
        seriesId: UUID
    ): Pair<XtreamSeries, Map<Int, List<XtreamEpisode>>>? {
        val (server, credentials) = ensureContext() ?: return null
        val (username, password) = credentials
        var dto = cacheMutex.withLock { seriesCache[seriesId] }
        if (dto == null) {
            getSeriesList()
            dto = cacheMutex.withLock { seriesCache[seriesId] }
        }
        val seriesDto = dto ?: return null

        return try {
            val info = xtreamApiService.getSeriesInfo(seriesDto.seriesId.toString()).body()
            val series =
                seriesDto.toAfinitySeries(server).let { base ->
                    if (info?.info != null) {
                        base.copy(
                            overview = info.info.plot.orEmpty().ifBlank { base.overview },
                            genre = info.info.genre ?: base.genre,
                        )
                    } else {
                        base
                    }
                }
            val episodesBySeason =
                info?.episodes.orEmpty().entries.associate { (seasonKey, episodeDtos) ->
                    val seasonNumber = seasonKey.toIntOrNull() ?: 0
                    seasonNumber to
                        episodeDtos.map {
                            it.toAfinityEpisode(server, username, password, seriesDto, seasonNumber)
                        }
                }
            series to episodesBySeason
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream series info for $seriesId")
            null
        }
    }
}
