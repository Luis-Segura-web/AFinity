package com.streamls.helionplay.data.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.streamls.helionplay.R
import com.streamls.helionplay.data.database.dao.IptvDownloadDao
import com.streamls.helionplay.data.models.iptv.IptvDownload
import com.streamls.helionplay.data.models.iptv.IptvDownloadStatus
import com.streamls.helionplay.data.models.iptv.IptvDownloadType
import com.streamls.helionplay.data.models.livetv.XtreamStreamUrlBuilder
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.PreferencesRepository
import com.streamls.helionplay.data.manager.DownloadSemaphoreManager
import com.streamls.helionplay.data.repository.iptv.IptvAccountRepository
import com.streamls.helionplay.data.repository.iptv.XtreamAddressResolution
import com.streamls.helionplay.di.IptvDownloadClient
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber

@HiltWorker
class IptvDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted parameters: WorkerParameters,
    private val dao: IptvDownloadDao,
    private val accounts: IptvAccountRepository,
    private val securePreferences: SecurePreferencesRepository,
    private val preferences: PreferencesRepository,
    private val downloadSemaphoreManager: DownloadSemaphoreManager,
    @IptvDownloadClient private val client: OkHttpClient,
) : CoroutineWorker(appContext, parameters) {

    override suspend fun doWork(): Result = try {
        downloadSemaphoreManager.updatePermits(preferences.getMaxDownloads())
        downloadSemaphoreManager.semaphore.withPermit { performDownload() }
    } catch (error: Exception) {
        currentCoroutineContext().ensureActive()
        Timber.e(error, "Xtream download worker failed before completion")
        inputData.getString(KEY_DOWNLOAD_ID)?.let { id ->
            dao.getDownload(id)?.let { download ->
                dao.upsert(
                    download.copy(
                        status = IptvDownloadStatus.FAILED.name,
                        failureCode = "WORKER_ERROR",
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
        Result.failure()
    }

    private suspend fun performDownload(): Result = withContext(Dispatchers.IO) {
        val id = inputData.getString(KEY_DOWNLOAD_ID) ?: return@withContext Result.failure()
        val original = dao.getDownload(id) ?: return@withContext Result.success()
        setForeground(foreground(original, 0, 0))
        val resolution = accounts.activateXtreamAccount(original.accountId)
        if (resolution !is XtreamAddressResolution.Success) {
            return@withContext retryOrFail(original, "PORTAL_UNAVAILABLE")
        }
        val auth = securePreferences.getXtreamAuth(original.accountId)
            ?: return@withContext retryOrFail(original, "MISSING_CREDENTIALS")
        val url = when (original.itemType) {
            IptvDownloadType.MOVIE.name -> XtreamStreamUrlBuilder.vodUrl(
                auth.address, null, auth.username, auth.password,
                original.providerItemId.toIntOrNull()
                    ?: return@withContext fail(original, "INVALID_PROVIDER_ID"),
                original.extension,
            )
            IptvDownloadType.EPISODE.name -> XtreamStreamUrlBuilder.seriesEpisodeUrl(
                auth.address, null, auth.username, auth.password,
                original.providerItemId, original.extension,
            )
            else -> return@withContext fail(original, "UNSUPPORTED_TYPE")
        }
        val directory = File(applicationContext.filesDir, "iptv_downloads/${original.profileId}")
        if (!directory.exists() && !directory.mkdirs()) {
            return@withContext fail(original, "STORAGE_UNAVAILABLE")
        }
        val partial = File(directory, "${original.id}.${original.extension}.part")
        val destination = File(directory, original.id + "." + original.extension)
        var existingBytes = partial.takeIf(File::isFile)?.length() ?: 0L
        val started = original.copy(
            status = IptvDownloadStatus.DOWNLOADING.name,
            localPath = null,
            downloadedBytes = existingBytes,
            failureCode = null,
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsert(started)

        try {
            val request = Request.Builder().url(url).get().apply {
                if (existingBytes > 0) header("Range", "bytes=$existingBytes-")
            }.build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext retryOrFail(started, "HTTP_${response.code}")
                }
                val body = response.body
                val resumed = existingBytes > 0 && response.code == 206
                if (!resumed && existingBytes > 0) {
                    partial.delete()
                    existingBytes = 0
                }
                val total = (body.contentLength().coerceAtLeast(0) + existingBytes)
                val output = if (resumed) FileOutputStream(partial, true).buffered()
                    else partial.outputStream().buffered()
                output.use {
                    body.byteStream().use { input ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var downloaded = existingBytes
                        var lastPersisted = existingBytes
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            it.write(buffer, 0, count)
                            downloaded += count
                            if (downloaded - lastPersisted >= PROGRESS_STEP_BYTES) {
                                lastPersisted = downloaded
                                dao.upsert(
                                    started.copy(
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        updatedAt = System.currentTimeMillis(),
                                    )
                                )
                                setForeground(foreground(started, downloaded, total))
                            }
                        }
                        it.flush()
                    }
                }
                if (destination.exists()) destination.delete()
                if (!partial.renameTo(destination)) {
                    return@withContext fail(started, "FINALIZE_FAILED")
                }
                dao.upsert(
                    started.copy(
                        status = IptvDownloadStatus.COMPLETED.name,
                        localPath = destination.absolutePath,
                        downloadedBytes = destination.length(),
                        totalBytes = destination.length(),
                        updatedAt = System.currentTimeMillis(),
                    )
                )
                Result.success()
            }
        } catch (error: IOException) {
            retryOrFail(started, "NETWORK_ERROR")
        }
    }

    private suspend fun retryOrFail(download: IptvDownload, code: String): Result {
        return if (runAttemptCount < MAX_RETRIES) {
            dao.upsert(download.copy(status = IptvDownloadStatus.QUEUED.name, failureCode = code, updatedAt = System.currentTimeMillis()))
            Result.retry()
        } else {
            fail(download, code)
        }
    }

    private suspend fun fail(download: IptvDownload, code: String): Result {
        dao.upsert(download.copy(status = IptvDownloadStatus.FAILED.name, failureCode = code, updatedAt = System.currentTimeMillis()))
        return Result.failure()
    }

    private fun foreground(download: IptvDownload, current: Long, total: Long): ForegroundInfo {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "IPTV downloads", NotificationManager.IMPORTANCE_LOW)
        )
        val progress = if (total > 0) ((current * 100) / total).toInt().coerceIn(0, 100) else 0
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download)
            .setContentTitle("Downloading IPTV content")
            .setContentText(if (total > 0) "$progress%" else "Starting download")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, total <= 0)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                download.id.hashCode(),
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(download.id.hashCode(), notification)
        }
    }

    companion object {
        const val KEY_DOWNLOAD_ID = "iptv_download_id"
        private const val CHANNEL_ID = "iptv_downloads"
        private const val MAX_RETRIES = 3
        private const val PROGRESS_STEP_BYTES = 1024L * 1024L
    }
}
