package com.makd.afinity.data.repository.livetv

import androidx.core.net.toUri
import com.makd.afinity.data.database.dao.XtreamServerDao
import com.makd.afinity.data.models.livetv.AfinityChannel
import com.makd.afinity.data.models.livetv.AfinityProgram
import com.makd.afinity.data.models.livetv.ChannelType
import com.makd.afinity.data.models.livetv.LiveTvPlaybackInfo
import com.makd.afinity.data.models.livetv.XtreamStreamUrlBuilder
import com.makd.afinity.data.models.media.AfinityImages
import com.makd.afinity.data.models.media.AfinitySource
import com.makd.afinity.data.models.media.AfinitySourceType
import com.makd.afinity.data.models.server.XtreamServer
import com.makd.afinity.data.models.xtream.XtreamEpgListingDto
import com.makd.afinity.data.models.xtream.XtreamLiveStreamDto
import com.makd.afinity.data.network.XtreamApiService
import com.makd.afinity.data.repository.SecurePreferencesRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Base64
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

@Singleton
class XtreamLiveTvRepositoryImpl
@Inject
constructor(
    private val xtreamApiService: XtreamApiService,
    private val xtreamServerDao: XtreamServerDao,
    private val securePreferencesRepository: SecurePreferencesRepository,
) : XtreamLiveTvRepository {

    private val cacheMutex = Mutex()
    private var channelCache: Map<UUID, XtreamLiveStreamDto> = emptyMap()

    private fun channelUuid(serverId: String, streamId: Int): UUID =
        UUID.nameUUIDFromBytes("xtream:$serverId:live:$streamId".toByteArray())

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

    private fun XtreamLiveStreamDto.toAfinityChannel(
        server: XtreamServer,
        username: String,
        password: String,
    ): AfinityChannel {
        val uuid = channelUuid(server.id, streamId)
        val streamUrl =
            XtreamStreamUrlBuilder.liveUrl(
                host = server.address,
                port = server.port,
                username = username,
                password = password,
                streamId = streamId,
            )
        return AfinityChannel(
            id = uuid,
            name = name.orEmpty(),
            images = AfinityImages(primary = streamIcon?.takeIf { it.isNotBlank() }?.toUri()),
            channelNumber = num?.toString(),
            channelType = ChannelType.TV,
            serviceName = null,
            sources =
                listOf(
                    AfinitySource(
                        id = streamId.toString(),
                        name = name.orEmpty(),
                        type = AfinitySourceType.REMOTE,
                        path = streamUrl,
                        size = 0,
                        mediaStreams = emptyList(),
                        container = "hls",
                    )
                ),
        )
    }

    override suspend fun getChannels(categoryId: String?): List<AfinityChannel> {
        val (server, credentials) = ensureContext() ?: return emptyList()
        val (username, password) = credentials
        return try {
            val response = xtreamApiService.getLiveStreams(categoryId)
            val dtos = response.body().orEmpty()
            cacheMutex.withLock {
                channelCache = dtos.associateBy { channelUuid(server.id, it.streamId) }
            }
            dtos.map { it.toAfinityChannel(server, username, password) }
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream live streams")
            emptyList()
        }
    }

    private suspend fun findCachedDto(channelId: UUID): XtreamLiveStreamDto? {
        cacheMutex.withLock { channelCache[channelId]?.let { return it } }
        getChannels()
        return cacheMutex.withLock { channelCache[channelId] }
    }

    override suspend fun getChannel(channelId: UUID): AfinityChannel? {
        val (server, credentials) = ensureContext() ?: return null
        val dto = findCachedDto(channelId) ?: return null
        return dto.toAfinityChannel(server, credentials.first, credentials.second)
    }

    override suspend fun getChannelPlaybackInfo(channelId: UUID): LiveTvPlaybackInfo? {
        val (server, credentials) = ensureContext() ?: return null
        val dto = findCachedDto(channelId) ?: return null
        val streamUrl =
            XtreamStreamUrlBuilder.liveUrl(
                host = server.address,
                port = server.port,
                username = credentials.first,
                password = credentials.second,
                streamId = dto.streamId,
            )
        return LiveTvPlaybackInfo(
            streamUrl = streamUrl,
            mediaSourceId = channelId.toString(),
            playSessionId = UUID.randomUUID().toString(),
            liveStreamId = dto.streamId.toString(),
            playMethod = "DirectStream",
            container = "hls",
        )
    }

    private fun decodeEpgField(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return try {
            String(Base64.getDecoder().decode(raw), Charsets.UTF_8)
        } catch (e: Exception) {
            raw
        }
    }

    private fun parseEpgTimestamp(timestamp: String?, fallback: String?): LocalDateTime? {
        val epochSeconds = timestamp?.toLongOrNull()
        if (epochSeconds != null) {
            return Instant.ofEpochSecond(epochSeconds).atZone(ZoneId.systemDefault()).toLocalDateTime()
        }
        if (!fallback.isNullOrBlank()) {
            return try {
                LocalDateTime.parse(fallback.replace(" ", "T"))
            } catch (e: Exception) {
                null
            }
        }
        return null
    }

    private fun XtreamEpgListingDto.toAfinityProgram(channelId: UUID): AfinityProgram {
        val startDate = parseEpgTimestamp(startTimestamp, start)
        val endDate = parseEpgTimestamp(stopTimestamp, end)
        return AfinityProgram(
            id = UUID.nameUUIDFromBytes("xtream:epg:${id ?: "$channelId-$start"}".toByteArray()),
            channelId = channelId,
            name = decodeEpgField(title).ifBlank { "Unknown" },
            overview = decodeEpgField(description),
            startDate = startDate,
            endDate = endDate,
            images = AfinityImages(),
            isLive = false,
            isNew = false,
            isPremiere = false,
            episodeTitle = null,
            seasonNumber = null,
            episodeNumber = null,
            productionYear = null,
            genres = emptyList(),
            officialRating = null,
            communityRating = null,
        )
    }

    override suspend fun getPrograms(channelId: UUID, limit: Int): List<AfinityProgram> {
        val dto = findCachedDto(channelId) ?: return emptyList()
        return try {
            val response = xtreamApiService.getShortEpg(dto.streamId.toString(), limit)
            response.body()?.epgListings?.map { it.toAfinityProgram(channelId) } ?: emptyList()
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream EPG for channel $channelId")
            emptyList()
        }
    }
}
