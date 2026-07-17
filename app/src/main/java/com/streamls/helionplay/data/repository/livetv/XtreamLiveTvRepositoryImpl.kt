package com.streamls.helionplay.data.repository.livetv

import androidx.core.net.toUri
import com.streamls.helionplay.data.database.dao.XtreamServerDao
import com.streamls.helionplay.data.database.dao.IptvCatalogDao
import com.streamls.helionplay.data.models.iptv.IptvCatalogItemType
import com.streamls.helionplay.data.models.livetv.AfinityChannel
import com.streamls.helionplay.data.models.livetv.AfinityProgram
import com.streamls.helionplay.data.models.livetv.ChannelType
import com.streamls.helionplay.data.models.livetv.LiveTvPlaybackInfo
import com.streamls.helionplay.data.models.livetv.XtreamStreamUrlBuilder
import com.streamls.helionplay.data.models.media.AfinityImages
import com.streamls.helionplay.data.models.media.AfinitySource
import com.streamls.helionplay.data.models.media.AfinitySourceType
import com.streamls.helionplay.data.models.server.XtreamServer
import com.streamls.helionplay.data.models.xtream.XtreamEpgListingDto
import com.streamls.helionplay.data.models.xtream.XtreamLiveStreamDto
import com.streamls.helionplay.data.repository.livetv.XtreamLiveCategory
import com.streamls.helionplay.data.network.XtreamApiService
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.iptv.IptvXmltvRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Base64
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import timber.log.Timber

@Singleton
class XtreamLiveTvRepositoryImpl
@Inject
constructor(
    private val xtreamApiService: XtreamApiService,
    private val xtreamServerDao: XtreamServerDao,
    private val securePreferencesRepository: SecurePreferencesRepository,
    private val xmltvRepository: IptvXmltvRepository,
    private val catalogDao: IptvCatalogDao,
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

    override suspend fun getCategories(): List<XtreamLiveCategory> {
        val accountId = securePreferencesRepository.getActiveXtreamServerId() ?: return emptyList()
        return catalogDao.getCategories(accountId, IptvCatalogItemType.CHANNEL.name)
            .map { XtreamLiveCategory(it.categoryId, it.name) }
    }

    override suspend fun fetchCategories(): List<XtreamLiveCategory> =
        runCatching { xtreamApiService.getLiveCategories().body().orEmpty().map {
            XtreamLiveCategory(it.categoryId, it.categoryName)
        } }.getOrDefault(emptyList())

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
            epgChannelId = epgChannelId?.takeIf(String::isNotBlank) ?: "stream:$streamId",
            catchupDays = if (tvArchive == 1) (tvArchiveDuration ?: 0).coerceAtLeast(1) else 0,
            categoryId = categoryId,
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

    override suspend fun fetchChannels(categoryId: String?): List<AfinityChannel> {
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

    override suspend fun getChannels(categoryId: String?): List<AfinityChannel> {
        val (server, credentials) = ensureContext() ?: return emptyList()
        val accountId = server.id
        val items = if (categoryId == null) {
            catalogDao.getByType(accountId, IptvCatalogItemType.CHANNEL.name)
        } else {
            catalogDao.getByTypeAndCategory(
                accountId,
                IptvCatalogItemType.CHANNEL.name,
                categoryId,
            )
        }
        val dtos = items.mapNotNull { item ->
            val streamId = item.providerItemId.toIntOrNull() ?: return@mapNotNull null
            XtreamLiveStreamDto(
                num = item.channelNumber?.toIntOrNull(), name = item.title, streamId = streamId,
                streamIcon = item.imageUrl, epgChannelId = item.epgChannelId,
                categoryId = item.categoryId, tvArchive = if (item.catchupDays > 0) 1 else 0,
                tvArchiveDuration = item.catchupDays,
            )
        }
        cacheMutex.withLock { channelCache = dtos.associateBy { channelUuid(accountId, it.streamId) } }
        return dtos.map { it.toAfinityChannel(server, credentials.first, credentials.second) }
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

    override suspend fun getCatchupPlaybackInfo(
        channelId: UUID, program: AfinityProgram,
    ): LiveTvPlaybackInfo? {
        val (server, credentials) = ensureContext() ?: return null
        val dto = findCachedDto(channelId) ?: return null
        if (dto.tvArchive != 1 || (dto.tvArchiveDuration ?: 0) <= 0) return null
        val start = program.startDate ?: return null
        val end = program.endDate ?: return null
        val startInstant = start.atZone(ZoneId.systemDefault()).toInstant()
        val ageDays = java.time.Duration.between(startInstant, Instant.now()).toDays()
        if (ageDays < 0 || ageDays > (dto.tvArchiveDuration ?: 0)) return null
        val duration = java.time.Duration.between(start, end).toMinutes().coerceAtLeast(1).toInt()
        val accountId = securePreferencesRepository.getActiveXtreamServerId() ?: return null
        val offset = xmltvRepository.accountOffsetMinutes(accountId)
        val url = XtreamStreamUrlBuilder.catchupUrl(
            server.address, server.port, credentials.first, credentials.second, dto.streamId,
            startInstant, duration, offset, "ts",
        )
        return LiveTvPlaybackInfo(
            streamUrl = url, mediaSourceId = channelId.toString(),
            playSessionId = UUID.randomUUID().toString(), liveStreamId = dto.streamId.toString(),
            playMethod = "DirectStream", container = "ts",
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
        val accountId = securePreferencesRepository.getActiveXtreamServerId() ?: return emptyList()
        return try {
            val epgId = dto.epgChannelId?.takeIf(String::isNotBlank)
            val localPrograms = epgId?.let { xmltvRepository.programs(accountId, it, limit) }.orEmpty()
            if (localPrograms.isNotEmpty()) {
                localPrograms.map { row ->
                    AfinityProgram(
                        id = UUID.nameUUIDFromBytes(
                            "xmltv:$accountId:${row.channelEpgId}:${row.startEpochSeconds}".toByteArray()
                        ),
                        channelId = channelId, name = row.title, overview = row.description,
                        startDate = Instant.ofEpochSecond(row.startEpochSeconds).atZone(ZoneId.systemDefault()).toLocalDateTime(),
                        endDate = Instant.ofEpochSecond(row.endEpochSeconds).atZone(ZoneId.systemDefault()).toLocalDateTime(),
                        images = AfinityImages(primary = row.iconUrl?.takeIf(String::isNotBlank)?.toUri()),
                        isLive = false, isNew = false, isPremiere = false, episodeTitle = row.episodeNumber,
                        seasonNumber = null, episodeNumber = null, productionYear = null,
                        genres = row.categories.split("\u001f").filter(String::isNotBlank),
                        officialRating = null, communityRating = null,
                    )
                }
            } else emptyList()
        } catch (e: Exception) {
            Timber.e(e, "Failed to load Xtream EPG for channel $channelId")
            emptyList()
        }
    }

    override suspend fun synchronizePrograms(channels: List<AfinityChannel>, limit: Int): Int {
        val accountId = securePreferencesRepository.getActiveXtreamServerId() ?: return 0
        return channels.chunked(12).sumOf { batch ->
            coroutineScope {
                batch.map { channel -> async(Dispatchers.IO) {
                    val dto = findCachedDto(channel.id) ?: return@async 0
                    val epgId = dto.epgChannelId?.takeIf(String::isNotBlank)
                        ?: "stream:${dto.streamId}"
                    val programs = runCatching {
                        xtreamApiService.getShortEpg(dto.streamId.toString(), limit)
                            .body()?.epgListings?.map { it.toAfinityProgram(channel.id) }.orEmpty()
                    }.getOrDefault(emptyList())
                    xmltvRepository.storeProviderPrograms(accountId, epgId, programs)
                } }.awaitAll().sum()
            }
        }
    }
}
