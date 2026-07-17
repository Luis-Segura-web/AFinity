package com.streamls.helionplay.data.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import com.streamls.helionplay.data.repository.iptv.IptvAccountRepository
import com.streamls.helionplay.data.repository.iptv.IptvCatalogRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber

@HiltWorker
class IptvCatalogSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val accounts: IptvAccountRepository,
    private val catalog: IptvCatalogRepository,
    private val securePreferences: SecurePreferencesRepository,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val originalAccountId = securePreferences.getActiveXtreamServerId()
        val rows = accounts.observeAccounts().first()
        if (rows.isEmpty()) return@withContext Result.success()

        var failures = 0
        try {
            rows.forEach { row ->
                val account = row.account
                if (!securePreferences.switchXtreamContext(account.id)) {
                    failures++
                    return@forEach
                }
                securePreferences.saveActiveXtreamServerId(account.id)
                runCatching { catalog.synchronizeIfExpired(account.id) }
                    .onFailure {
                        failures++
                        Timber.w(it, "IPTV catalog sync failed for account ${account.id}")
                    }
            }
        } finally {
            if (originalAccountId != null) {
                securePreferences.switchXtreamContext(originalAccountId)
                securePreferences.saveActiveXtreamServerId(originalAccountId)
            } else {
                securePreferences.clearActiveXtreamCache()
            }
        }
        if (failures == 0) Result.success() else Result.retry()
    }

    companion object {
        const val WORK_NAME = "helionplay_iptv_catalog_sync"
    }
}
