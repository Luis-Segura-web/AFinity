package com.streamls.helionplay.data.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.iptv.IptvCatalogRepository
import com.streamls.helionplay.data.repository.iptv.IptvAccountRepository
import com.streamls.helionplay.data.repository.iptv.XtreamAddressResolution
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

@HiltWorker
class ActiveIptvCatalogSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val catalog: IptvCatalogRepository,
    private val securePreferences: SecurePreferencesRepository,
    private val accountRepository: IptvAccountRepository,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val accountId = securePreferences.getActiveXtreamServerId()
            ?: return@withContext Result.success()
        if (accountRepository.activateXtreamAccount(accountId) !is XtreamAddressResolution.Success) {
            return@withContext Result.retry()
        }
        runCatching { catalog.synchronizeIfExpired(accountId) }.fold(
            onSuccess = { Result.success() },
            onFailure = {
                Timber.w(it, "IPTV catalog sync failed for active account")
                Result.retry()
            },
        )
    }

    companion object {
        const val WORK_NAME = "helionplay_active_iptv_catalog_sync"
    }
}
