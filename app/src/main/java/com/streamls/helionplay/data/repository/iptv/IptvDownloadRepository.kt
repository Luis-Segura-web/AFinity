package com.streamls.helionplay.data.repository.iptv

import android.content.Context
import androidx.core.net.toUri
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.streamls.helionplay.data.database.dao.IptvDownloadDao
import com.streamls.helionplay.data.models.iptv.IptvDownload
import com.streamls.helionplay.data.models.iptv.IptvDownloadStatus
import com.streamls.helionplay.data.models.iptv.IptvDownloadType
import com.streamls.helionplay.data.models.iptv.OfflineIptvItem
import com.streamls.helionplay.data.models.media.AfinityImages
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.vod.XtreamEpisode
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.workers.IptvDownloadWorker
import com.streamls.helionplay.data.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IptvDownloadRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: IptvDownloadDao,
    private val workManager: WorkManager,
    private val profileLibrary: IptvProfileLibraryRepository,
    private val preferences: PreferencesRepository,
) {
    fun observeDownloads(profileId: String) = dao.observeDownloads(profileId)

    suspend fun enqueue(
        profileId: String, accountId: String, item: AfinityItem,
        categoryId: String?, contentType: String,
    ): IptvDownload {
        val (type, providerId) = when (item) {
            is XtreamMovie -> IptvDownloadType.MOVIE to item.streamId.toString()
            is XtreamEpisode -> IptvDownloadType.EPISODE to item.episodeId
            else -> error("This item cannot be downloaded")
        }
        val remote = item.sources.firstOrNull() ?: error("No downloadable source")
        val extension = remote.container.orEmpty().lowercase()
            .filter(Char::isLetterOrDigit).take(8).ifBlank { "mp4" }
        val existing = dao.getForItem(profileId, item.id.toString())
        if (existing?.status == IptvDownloadStatus.COMPLETED.name &&
            existing.localPath?.let(::File)?.isFile == true
        ) return existing

        val now = System.currentTimeMillis()
        val download = IptvDownload(
            id = existing?.id ?: UUID.randomUUID().toString(),
            profileId = profileId,
            accountId = accountId,
            itemId = item.id.toString(),
            itemType = type.name,
            providerItemId = providerId,
            contentType = contentType,
            categoryId = categoryId,
            extension = extension,
            status = IptvDownloadStatus.QUEUED.name,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        dao.upsert(download)
        val favorite = profileLibrary.getItem(profileId, item.id.toString())?.favorite ?: false
        profileLibrary.setFavorite(profileId, item, favorite)
        val request = OneTimeWorkRequestBuilder<IptvDownloadWorker>()
            .setInputData(workDataOf(IptvDownloadWorker.KEY_DOWNLOAD_ID to download.id))
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(
                    if (preferences.getDownloadOverWifiOnly()) NetworkType.UNMETERED
                    else NetworkType.CONNECTED
                ).build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(workName(download.id), ExistingWorkPolicy.REPLACE, request)
        return download
    }

    suspend fun remove(download: IptvDownload) {
        workManager.cancelUniqueWork(workName(download.id))
        download.localPath?.let(::File)?.takeIf(File::exists)?.delete()
        File(context.filesDir, "iptv_downloads/${download.profileId}/${download.id}.${download.extension}.part").delete()
        dao.delete(download.id)
    }

    suspend fun pause(download: IptvDownload) {
        if (download.status !in setOf(
                IptvDownloadStatus.QUEUED.name,
                IptvDownloadStatus.DOWNLOADING.name,
            )
        ) return
        workManager.cancelUniqueWork(workName(download.id))
        dao.upsert(
            download.copy(
                status = IptvDownloadStatus.PAUSED.name,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun resume(download: IptvDownload) {
        if (download.status != IptvDownloadStatus.PAUSED.name &&
            download.status != IptvDownloadStatus.FAILED.name
        ) return
        dao.upsert(
            download.copy(
                status = IptvDownloadStatus.QUEUED.name,
                failureCode = null,
                updatedAt = System.currentTimeMillis(),
            )
        )
        val request = OneTimeWorkRequestBuilder<IptvDownloadWorker>()
            .setInputData(workDataOf(IptvDownloadWorker.KEY_DOWNLOAD_ID to download.id))
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(
                    if (preferences.getDownloadOverWifiOnly()) NetworkType.UNMETERED
                    else NetworkType.CONNECTED
                ).build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(workName(download.id), ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun offlineItem(downloadId: String): OfflineIptvItem? {
        val download = dao.getDownload(downloadId) ?: return null
        if (download.status != IptvDownloadStatus.COMPLETED.name) return null
        val path = download.localPath?.takeIf { File(it).isFile } ?: return null
        val metadata = profileLibrary.getItem(download.profileId, download.itemId)
        return OfflineIptvItem(
            id = UUID.fromString(download.itemId),
            name = metadata?.title ?: "Downloaded IPTV item",
            filePath = path,
            extension = download.extension,
            images = AfinityImages(primary = metadata?.imageUrl?.toUri()),
            played = metadata?.played ?: false,
            favorite = metadata?.favorite ?: false,
            playbackPositionTicks = (metadata?.positionMs ?: 0L) * 10_000L,
        )
    }

    private fun workName(id: String) = "helionplay_iptv_download_$id"
}
