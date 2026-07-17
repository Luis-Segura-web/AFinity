package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.database.dao.IptvAccountDao
import com.streamls.helionplay.data.database.dao.IptvEpgDao
import com.streamls.helionplay.data.models.iptv.IptvEpgProgram
import com.streamls.helionplay.data.models.livetv.AfinityProgram
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.di.IptvDownloadClient
import java.io.FilterInputStream
import java.io.InputStream
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Singleton
class IptvXmltvRepository @Inject constructor(
    private val accountDao: IptvAccountDao,
    private val epgDao: IptvEpgDao,
    private val securePreferences: SecurePreferencesRepository,
    @IptvDownloadClient private val client: OkHttpClient,
) {
    suspend fun synchronize(accountId: String): Int = withContext(Dispatchers.IO) {
        val account = accountDao.getAccount(accountId)?.account ?: error("Account not found")
        val url = resolveUrl(accountId, account.xmltvEnabled)
            ?: error("XMLTV URL could not be derived from the Xtream account")
        val request = Request.Builder().url(url).get().build()
        val now = Instant.now()
        val minimum = now.minusSeconds(6 * 3_600).epochSecond
        val maximum = now.plusSeconds(7 * 86_400).epochSecond
        val importStartedAt = System.currentTimeMillis()
        var imported = 0
        val batch = ArrayList<IptvEpgProgram>(IMPORT_BATCH_SIZE)
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("XMLTV request failed (${response.code})")
            val body = response.body
            val declared = body.contentLength()
            require(declared < 0 || declared <= MAX_BYTES) { "XMLTV file exceeds 256 MB" }
            XmltvParser.parsePrograms(
                input = LimitedInputStream(body.byteStream(), MAX_BYTES),
                fallbackOffsetMinutes = account.epgOffsetMinutes,
                minimumEpochSeconds = minimum,
                maximumEpochSeconds = maximum,
            ) { program ->
                batch += IptvEpgProgram(
                        accountId = accountId,
                        channelEpgId = program.channelId,
                        startEpochSeconds = program.start.epochSecond,
                        endEpochSeconds = program.stop.epochSecond,
                        title = localized(program.titles),
                        description = localized(program.descriptions),
                        iconUrl = program.iconUrl,
                        categories = program.categories.joinToString("\u001f"),
                        episodeNumber = program.episodeNumber,
                        source = SOURCE_XMLTV,
                        updatedAt = importStartedAt,
                )
                if (batch.size >= IMPORT_BATCH_SIZE) {
                    epgDao.upsert(batch)
                    imported += batch.size
                    batch.clear()
                }
            }
        }
        if (batch.isNotEmpty()) {
            epgDao.upsert(batch)
            imported += batch.size
        }
        epgDao.deleteOlderSourceRows(accountId, SOURCE_XMLTV, importStartedAt)
        epgDao.prune(minimum)
        imported
    }

    private suspend fun resolveUrl(accountId: String, customEnabled: Boolean): String? {
        if (customEnabled) {
            securePreferences.getIptvXmltvUrl(accountId)?.takeIf(String::isNotBlank)?.let { return it }
        }
        val auth = securePreferences.getXtreamAuth(accountId) ?: return null
        val base = auth.address.toHttpUrlOrNull() ?: return null
        return base.newBuilder()
            .addPathSegment("xmltv.php")
            .setQueryParameter("username", auth.username)
            .setQueryParameter("password", auth.password)
            .build()
            .toString()
    }

    suspend fun accountOffsetMinutes(accountId: String): Int =
        accountDao.getAccount(accountId)?.account?.epgOffsetMinutes ?: 0

    suspend fun programs(accountId: String, epgChannelId: String, limit: Int): List<IptvEpgProgram> {
        val now = Instant.now().epochSecond
        // Keep a short look-behind for the currently-airing item. A seven-day look-behind
        // exhausted the LIMIT with old programmes before the guide could see today's rows.
        return epgDao.getPrograms(accountId, epgChannelId, now - 6 * 3_600, now + 7 * 86_400, limit)
    }

    suspend fun storeProviderPrograms(
        accountId: String,
        epgChannelId: String,
        programs: List<AfinityProgram>,
    ): Int {
        val now = System.currentTimeMillis()
        val rows = programs.mapNotNull { program ->
            val start = program.startDate?.atZone(java.time.ZoneId.systemDefault())?.toEpochSecond()
                ?: return@mapNotNull null
            val end = program.endDate?.atZone(java.time.ZoneId.systemDefault())?.toEpochSecond()
                ?: return@mapNotNull null
            IptvEpgProgram(
                accountId = accountId,
                channelEpgId = epgChannelId,
                startEpochSeconds = start,
                endEpochSeconds = end,
                title = program.name,
                description = program.overview,
                iconUrl = program.images.primary?.toString(),
                categories = program.genres.joinToString("\u001f"),
                episodeNumber = program.episodeTitle,
                source = SOURCE_XTREAM_API,
                updatedAt = now,
            )
        }
        if (rows.isNotEmpty()) epgDao.upsert(rows)
        return rows.size
    }

    private fun localized(values: Map<String, String>): String =
        values["es"] ?: values["es-MX"] ?: values["en"] ?: values[""] ?: values.values.firstOrNull().orEmpty()

    private class LimitedInputStream(input: InputStream, private val maximum: Long) : FilterInputStream(input) {
        private var readCount = 0L
        override fun read(): Int {
            if (readCount >= maximum) error("XMLTV file exceeds 256 MB")
            return super.read().also { if (it >= 0) readCount++ }
        }
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (readCount >= maximum) error("XMLTV file exceeds 256 MB")
            val allowed = minOf(length.toLong(), maximum - readCount).toInt()
            return super.read(buffer, offset, allowed).also { if (it > 0) readCount += it }
        }
    }

    companion object {
        private const val SOURCE_XMLTV = "XMLTV"
        private const val SOURCE_XTREAM_API = "XTREAM_API"
        private const val MAX_BYTES = 256L * 1024 * 1024
        private const val IMPORT_BATCH_SIZE = 5_000
    }
}
