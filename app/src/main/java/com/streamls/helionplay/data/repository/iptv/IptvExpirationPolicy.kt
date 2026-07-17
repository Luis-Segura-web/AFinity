package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.models.iptv.IptvAccount
import java.time.Clock

data class IptvExpirationAlert(
    val accountId: String,
    val accountName: String,
    val expirationEpochSeconds: Long,
    val daysRemaining: Int,
) {
    val deduplicationKey: String
        get() = "$accountId:$expirationEpochSeconds:$daysRemaining"
}

object IptvExpirationPolicy {
    val defaultThresholds = setOf(7, 3, 1)

    fun parseThresholds(raw: String?): Set<Int> {
        if (raw == null) return defaultThresholds
        return raw.split(",")
            .map(String::trim)
            .mapNotNull(String::toIntOrNull)
            .filter { it in 1..365 }
            .toSet()
    }

    fun alertFor(
        account: IptvAccount,
        clock: Clock = Clock.systemDefaultZone(),
        thresholds: Set<Int> = parseThresholds(account.expirationNotificationDays),
    ): IptvExpirationAlert? {
        if (account.expirationNotificationsEnabled == false) return null
        val expiration = account.expirationEpochSeconds ?: return null
        val days = IptvSubscriptionStatus.daysRemaining(expiration, clock) ?: return null
        val daysAsInt = days.toInt()
        if (daysAsInt !in thresholds) return null
        return IptvExpirationAlert(account.id, account.name, expiration, daysAsInt)
    }
}
