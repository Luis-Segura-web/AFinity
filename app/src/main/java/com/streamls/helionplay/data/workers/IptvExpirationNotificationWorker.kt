package com.streamls.helionplay.data.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.streamls.helionplay.data.manager.IptvExpirationNotificationManager
import com.streamls.helionplay.data.repository.iptv.IptvAccountRepository
import com.streamls.helionplay.data.repository.iptv.IptvExpirationPolicy
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class IptvExpirationNotificationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParameters: WorkerParameters,
    private val accounts: IptvAccountRepository,
    private val notifications: IptvExpirationNotificationManager,
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result = runCatching {
        accounts.getAccounts().forEach { relation ->
            IptvExpirationPolicy.alertFor(relation.account)?.let(notifications::notifyIfNeeded)
        }
        Result.success()
    }.getOrElse { Result.retry() }

    companion object {
        const val WORK_NAME = "helionplay_iptv_expiration_notifications"
    }
}
