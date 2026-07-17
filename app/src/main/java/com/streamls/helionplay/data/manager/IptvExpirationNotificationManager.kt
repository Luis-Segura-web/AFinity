package com.streamls.helionplay.data.manager

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import com.streamls.helionplay.MainActivity
import com.streamls.helionplay.R
import com.streamls.helionplay.data.repository.iptv.IptvExpirationAlert
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IptvExpirationNotificationManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val sent = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    init {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Subscription expiration", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Xtream account expiration reminders"
            }
        )
    }

    fun notifyIfNeeded(alert: IptvExpirationAlert): Boolean {
        if (sent.getBoolean(alert.deduplicationKey, false)) return false
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.accountId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = "${alert.accountName} expires in ${alert.daysRemaining} ${if (alert.daysRemaining == 1) "day" else "days"}."
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_live_tv_nav)
            .setContentTitle("IPTV subscription expiring")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(alert.deduplicationKey.hashCode(), notification)
        sent.edit().putBoolean(alert.deduplicationKey, true).apply()
        return true
    }

    private companion object {
        const val CHANNEL_ID = "iptv_subscription_expiration"
        const val PREFERENCES = "iptv_expiration_notifications"
    }
}
