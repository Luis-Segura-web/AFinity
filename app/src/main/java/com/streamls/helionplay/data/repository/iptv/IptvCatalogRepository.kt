package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.database.dao.IptvCatalogDao
import com.streamls.helionplay.data.models.iptv.IptvCatalogItem
import com.streamls.helionplay.data.models.iptv.IptvCatalogItemType
import com.streamls.helionplay.data.models.iptv.IptvCatalogCategory
import com.streamls.helionplay.data.models.iptv.IptvCatalogItemCategory
import com.streamls.helionplay.data.models.media.AfinityImages
import androidx.core.net.toUri
import java.util.UUID
import com.streamls.helionplay.data.models.livetv.AfinityChannel
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.data.models.vod.XtreamCategory
import com.streamls.helionplay.data.repository.livetv.XtreamLiveTvRepository
import com.streamls.helionplay.data.repository.vod.XtreamVodRepository
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import java.text.Normalizer
import javax.inject.Inject
import javax.inject.Singleton

data class IptvCatalogSyncProgress(
    val stage: String, val completed: Int, val total: Int?,
)



@Singleton
class IptvCatalogRepository @Inject constructor(
    private val dao: IptvCatalogDao,
    private val vodRepository: XtreamVodRepository,
    private val liveRepository: XtreamLiveTvRepository,
    private val securePreferences: SecurePreferencesRepository,
    private val xmltvRepository: IptvXmltvRepository,
) {
    fun search(accountId: String, query: String) = dao.search(accountId, query.normalized())
    fun observeCount(accountId: String) = dao.observeCount(accountId)
    suspend fun count(accountId: String) = dao.count(accountId)

    suspend fun isExpired(accountId: String, maxAgeMs: Long = CATALOG_MAX_AGE_MS): Boolean {
        val lastSync = securePreferences.getIptvCatalogLastSync(accountId)
            ?: dao.lastUpdatedAt(accountId)
            ?: return true
        return System.currentTimeMillis() - lastSync >= maxAgeMs ||
            dao.countByType(accountId, IptvCatalogItemType.MOVIE.name) == 0 ||
            dao.countByType(accountId, IptvCatalogItemType.SERIES.name) == 0 ||
            dao.countByType(accountId, IptvCatalogItemType.CHANNEL.name) == 0 ||
            dao.countCategories(accountId, IptvCatalogItemType.CHANNEL.name) == 0 ||
            dao.countCategories(accountId, IptvCatalogItemType.MOVIE.name) == 0 ||
            dao.countCategories(accountId, IptvCatalogItemType.SERIES.name) == 0 ||
            dao.countItemCategories(accountId, IptvCatalogItemType.CHANNEL.name) == 0 ||
            dao.countItemCategories(accountId, IptvCatalogItemType.MOVIE.name) == 0 ||
            dao.countItemCategories(accountId, IptvCatalogItemType.SERIES.name) == 0
    }

    suspend fun synchronizeIfExpired(
        accountId: String,
        onProgress: (IptvCatalogSyncProgress) -> Unit = {},
    ): Boolean {
        val lastSync = securePreferences.getIptvCatalogLastSync(accountId)
            ?: dao.lastUpdatedAt(accountId)
        val ageExpired = lastSync == null || System.currentTimeMillis() - lastSync >= CATALOG_MAX_AGE_MS
        if (!ageExpired) {
            var repaired = false
            if (dao.countByType(accountId, IptvCatalogItemType.CHANNEL.name) == 0 ||
                dao.countCategories(accountId, IptvCatalogItemType.CHANNEL.name) == 0 ||
                dao.countItemCategories(accountId, IptvCatalogItemType.CHANNEL.name) == 0
            ) {
                onProgress(IptvCatalogSyncProgress("Recuperando canales y categorías", 0, null))
                synchronizeChannels(accountId)
                repaired = true
            }
            if (dao.countByType(accountId, IptvCatalogItemType.MOVIE.name) == 0 ||
                dao.countItemCategories(accountId, IptvCatalogItemType.MOVIE.name) == 0
            ) {
                onProgress(IptvCatalogSyncProgress("Recuperando películas", 0, null))
                synchronizeMovies(accountId)
                repaired = true
            }
            if (dao.countByType(accountId, IptvCatalogItemType.SERIES.name) == 0 ||
                dao.countItemCategories(accountId, IptvCatalogItemType.SERIES.name) == 0
            ) {
                onProgress(IptvCatalogSyncProgress("Recuperando series", 0, null))
                synchronizeSeries(accountId)
                repaired = true
            }
            val categoryTimestamp = System.currentTimeMillis()
            if (dao.countCategories(accountId, IptvCatalogItemType.MOVIE.name) == 0) {
                onProgress(IptvCatalogSyncProgress("Recuperando categorías de películas", 0, null))
                synchronizeCategories(
                    accountId, IptvCatalogItemType.MOVIE,
                    vodRepository.getMovieCategories(), categoryTimestamp,
                )
                repaired = true
            }
            if (dao.countCategories(accountId, IptvCatalogItemType.SERIES.name) == 0) {
                onProgress(IptvCatalogSyncProgress("Recuperando categorías de series", 0, null))
                synchronizeCategories(
                    accountId, IptvCatalogItemType.SERIES,
                    vodRepository.getSeriesCategories(), categoryTimestamp,
                )
                repaired = true
            }
            return repaired
        }
        synchronize(accountId, onProgress)
        return true
    }

    suspend fun getLocalMovies(accountId: String, categoryId: String? = null): List<XtreamMovie> =
        (if (categoryId == null) dao.getByType(accountId, IptvCatalogItemType.MOVIE.name)
        else dao.getByTypeAndCategory(accountId, IptvCatalogItemType.MOVIE.name, categoryId))
            .mapNotNull itemMap@{ item ->
            val streamId = item.providerItemId.toIntOrNull()
            val itemId = runCatching { UUID.fromString(item.itemId) }.getOrNull()
            if (streamId == null || itemId == null) null else XtreamMovie(
                id = itemId,
                name = item.title, originalTitle = item.originalTitle,
                images = AfinityImages(primary = item.imageUrl.secureImageUri()),
                providerIds = item.tmdbId?.let { mapOf("Tmdb" to it) },
                streamId = streamId, categoryId = item.categoryId,
                rating = null, genre = null, releaseDate = null,
                dateAddedEpochSeconds = item.providerDateAdded,
            )
        }

    suspend fun getLocalSeries(accountId: String, categoryId: String? = null): List<XtreamSeries> =
        (if (categoryId == null) dao.getByType(accountId, IptvCatalogItemType.SERIES.name)
        else dao.getByTypeAndCategory(accountId, IptvCatalogItemType.SERIES.name, categoryId))
            .mapNotNull itemMap@{ item ->
            val seriesId = item.providerItemId.toIntOrNull()
            val itemId = runCatching { UUID.fromString(item.itemId) }.getOrNull()
            if (seriesId == null || itemId == null) null else XtreamSeries(
                id = itemId,
                name = item.title, originalTitle = item.originalTitle,
                images = AfinityImages(primary = item.imageUrl.secureImageUri()),
                providerIds = item.tmdbId?.let { mapOf("Tmdb" to it) },
                seriesId = seriesId, categoryId = item.categoryId,
                rating = null, genre = null, releaseDate = null, cast = null, director = null,
                dateAddedEpochSeconds = item.providerDateAdded,
            )
        }

    suspend fun getLocalMovieCategories(accountId: String): List<XtreamCategory> =
        dao.getCategories(accountId, IptvCatalogItemType.MOVIE.name).map { XtreamCategory(it.categoryId, it.name) }

    suspend fun getLocalSeriesCategories(accountId: String): List<XtreamCategory> =
        dao.getCategories(accountId, IptvCatalogItemType.SERIES.name).map { XtreamCategory(it.categoryId, it.name) }

    private suspend fun synchronizeCategories(
        accountId: String, type: IptvCatalogItemType, categories: List<XtreamCategory>, timestamp: Long,
    ) {
        check(categories.isNotEmpty()) { "Xtream devolvió categorías ${type.name.lowercase()} vacías" }
        dao.upsertCategories(categories.mapIndexed { index, category ->
            IptvCatalogCategory(accountId, type.name, category.id, category.name, index, timestamp)
        })
        dao.deleteStaleCategories(accountId, type.name, timestamp)
    }

    suspend fun synchronize(
        accountId: String,
        onProgress: (IptvCatalogSyncProgress) -> Unit = {},
    ) {
        val startedAt = System.currentTimeMillis()
        onProgress(IptvCatalogSyncProgress("Sincronizando canales de TV", 0, null))
        val channels = liveRepository.fetchChannels()
        check(channels.isNotEmpty()) { "Xtream devolvió una lista de canales vacía" }
        synchronizeCategories(
            accountId, IptvCatalogItemType.CHANNEL,
            liveRepository.fetchCategories().map { XtreamCategory(it.id, it.name) }, startedAt,
        )
        writeBatches(accountId, channels, IptvCatalogItemType.CHANNEL, startedAt, "Sincronizando canales de TV", onProgress)
        dao.deleteStaleByType(accountId, IptvCatalogItemType.CHANNEL.name, startedAt)
        dao.deleteStaleItemCategories(accountId, IptvCatalogItemType.CHANNEL.name, startedAt)
        onProgress(IptvCatalogSyncProgress("Sincronizando guía de TV", 0, null))
        val xmltvPrograms = runCatching { xmltvRepository.synchronize(accountId) }.getOrDefault(0)
        val guidePrograms = if (xmltvPrograms > 0) xmltvPrograms else
            liveRepository.synchronizePrograms(channels)
        onProgress(
            IptvCatalogSyncProgress(
                "Guía de TV sincronizada",
                guidePrograms,
                guidePrograms,
            )
        )
        onProgress(IptvCatalogSyncProgress("Sincronizando películas", 0, null))
        synchronizeCategories(accountId, IptvCatalogItemType.MOVIE, vodRepository.getMovieCategories(), startedAt)
        val movies = vodRepository.getMovies()
        check(movies.isNotEmpty()) { "Xtream devolvió una lista de películas vacía" }
        writeBatches(accountId, movies, IptvCatalogItemType.MOVIE, startedAt, "Sincronizando películas", onProgress)
        dao.deleteStaleByType(accountId, IptvCatalogItemType.MOVIE.name, startedAt)
        dao.deleteStaleItemCategories(accountId, IptvCatalogItemType.MOVIE.name, startedAt)
        onProgress(IptvCatalogSyncProgress("Sincronizando series", 0, null))
        synchronizeCategories(accountId, IptvCatalogItemType.SERIES, vodRepository.getSeriesCategories(), startedAt)
        val series = vodRepository.getSeriesList()
        check(series.isNotEmpty()) { "Xtream devolvió una lista de series vacía" }
        writeBatches(accountId, series, IptvCatalogItemType.SERIES, startedAt, "Sincronizando series", onProgress)
        dao.deleteStaleByType(accountId, IptvCatalogItemType.SERIES.name, startedAt)
        dao.deleteStaleItemCategories(accountId, IptvCatalogItemType.SERIES.name, startedAt)
        securePreferences.saveIptvCatalogLastSync(accountId, System.currentTimeMillis())
        onProgress(IptvCatalogSyncProgress("Sincronización completada", movies.size + series.size + channels.size, movies.size + series.size + channels.size))
    }

    suspend fun synchronizeChannels(accountId: String, onProgress: (Int, Int) -> Unit = { _, _ -> }): Int {
        val startedAt = System.currentTimeMillis(); val items = liveRepository.fetchChannels()
        check(items.isNotEmpty()) { "Xtream devolvió una lista de canales vacía" }
        synchronizeCategories(
            accountId, IptvCatalogItemType.CHANNEL,
            liveRepository.fetchCategories().map { XtreamCategory(it.id, it.name) }, startedAt,
        )
        writeBatches(accountId, items, IptvCatalogItemType.CHANNEL, startedAt, "Sincronizando canales de TV") { progress -> onProgress(progress.completed, progress.total ?: items.size) }
        dao.deleteStaleByType(accountId, IptvCatalogItemType.CHANNEL.name, startedAt)
        dao.deleteStaleItemCategories(accountId, IptvCatalogItemType.CHANNEL.name, startedAt)
        return items.size
    }
    suspend fun synchronizeMovies(accountId: String, onProgress: (Int, Int) -> Unit = { _, _ -> }): Int {
        val startedAt = System.currentTimeMillis(); val items = vodRepository.getMovies()
        check(items.isNotEmpty()) { "Xtream devolvió una lista de películas vacía" }
        synchronizeCategories(accountId, IptvCatalogItemType.MOVIE, vodRepository.getMovieCategories(), startedAt)
        writeBatches(accountId, items, IptvCatalogItemType.MOVIE, startedAt, "Sincronizando películas") { progress -> onProgress(progress.completed, progress.total ?: items.size) }
        dao.deleteStaleByType(accountId, IptvCatalogItemType.MOVIE.name, startedAt)
        dao.deleteStaleItemCategories(accountId, IptvCatalogItemType.MOVIE.name, startedAt)
        return items.distinctBy { it.id }.size
    }
    suspend fun synchronizeSeries(accountId: String, onProgress: (Int, Int) -> Unit = { _, _ -> }): Int {
        val startedAt = System.currentTimeMillis(); val items = vodRepository.getSeriesList()
        check(items.isNotEmpty()) { "Xtream devolvió una lista de series vacía" }
        synchronizeCategories(accountId, IptvCatalogItemType.SERIES, vodRepository.getSeriesCategories(), startedAt)
        writeBatches(accountId, items, IptvCatalogItemType.SERIES, startedAt, "Sincronizando series") { progress -> onProgress(progress.completed, progress.total ?: items.size) }
        dao.deleteStaleByType(accountId, IptvCatalogItemType.SERIES.name, startedAt)
        dao.deleteStaleItemCategories(accountId, IptvCatalogItemType.SERIES.name, startedAt)
        return items.distinctBy { it.id }.size
    }
    suspend fun synchronizeEpg(accountId: String): Int {
        val xmltvPrograms = runCatching { xmltvRepository.synchronize(accountId) }.getOrDefault(0)
        return if (xmltvPrograms > 0) xmltvPrograms else liveRepository.synchronizePrograms(liveRepository.fetchChannels())
    }

    private suspend fun writeBatches(
        accountId: String,
        items: List<out AfinityItem>,
        type: IptvCatalogItemType,
        timestamp: Long,
        stage: String,
        onProgress: (IptvCatalogSyncProgress) -> Unit,
    ) {
        var written = 0
        items.withIndex().chunked(500).forEach { batch ->
            dao.upsertItemCategories(batch.mapNotNull { (providerOrder, item) ->
                val categoryId = when (item) {
                    is XtreamMovie -> item.categoryId
                    is XtreamSeries -> item.categoryId
                    is AfinityChannel -> item.categoryId
                    else -> null
                } ?: return@mapNotNull null
                IptvCatalogItemCategory(
                    accountId = accountId,
                    itemId = item.id.toString(),
                    itemType = type.name,
                    categoryId = categoryId,
                    providerOrder = providerOrder,
                    updatedAt = timestamp,
                )
            })
            dao.upsert(batch.map { (providerOrder, item) ->
                item.toCatalogItem(accountId, type, timestamp, providerOrder)
            })
            written += batch.size
            onProgress(IptvCatalogSyncProgress(stage, written, items.size))
        }
    }

    private fun AfinityItem.toCatalogItem(
        accountId: String,
        type: IptvCatalogItemType,
        timestamp: Long,
        providerOrder: Int,
    ) = IptvCatalogItem(
        accountId = accountId,
        itemId = id.toString(),
        itemType = type.name,
        providerItemId = when (this) {
            is XtreamMovie -> streamId.toString()
            is XtreamSeries -> seriesId.toString()
            is AfinityChannel -> sources.firstOrNull()?.id.orEmpty()
            else -> id.toString()
        },
        title = name,
        normalizedTitle = name.normalized(),
        originalTitle = originalTitle,
        normalizedOriginalTitle = originalTitle?.normalized(),
        imageUrl = images.primary?.toString(),
        categoryId = when (this) {
            is XtreamMovie -> categoryId
            is XtreamSeries -> categoryId
            is AfinityChannel -> categoryId
            else -> null
        },
        tmdbId = providerIds?.get("Tmdb"),
        providerDateAdded = when (this) {
            is XtreamMovie -> dateAddedEpochSeconds
            is XtreamSeries -> dateAddedEpochSeconds
            else -> null
        },
        providerOrder = providerOrder,
        channelNumber = (this as? AfinityChannel)?.channelNumber,
        epgChannelId = (this as? AfinityChannel)?.epgChannelId,
        catchupDays = (this as? AfinityChannel)?.catchupDays ?: 0,
        updatedAt = timestamp,
    )

    private companion object {
        const val CATALOG_MAX_AGE_MS = 6L * 60L * 60L * 1000L
    }

    private fun String.normalized(): String = Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()
        .trim()

    private fun String?.secureImageUri() = this?.trim()?.takeIf(String::isNotBlank)?.let { value ->
        (if (value.startsWith("http://image.tmdb.org/", ignoreCase = true))
            "https://" + value.substringAfter("://") else value).toUri()
    }
}
