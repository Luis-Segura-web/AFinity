package com.streamls.helionplay.data.repository.iptv

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object IptvSubscriptionStatus {
    fun daysRemaining(
        expirationEpochSeconds: Long?,
        clock: Clock = Clock.systemDefaultZone(),
    ): Long? {
        if (expirationEpochSeconds == null || expirationEpochSeconds <= 0) return null
        val zone = clock.zone
        val today = LocalDate.now(clock)
        val expiration = Instant.ofEpochSecond(expirationEpochSeconds).atZone(zone).toLocalDate()
        return ChronoUnit.DAYS.between(today, expiration)
    }

    fun normalizedFormats(raw: List<String>?): String? = raw
        ?.asSequence()
        ?.map(String::trim)
        ?.filter(String::isNotEmpty)
        ?.map(String::lowercase)
        ?.distinct()
        ?.sorted()
        ?.joinToString(",")
        ?.takeIf(String::isNotEmpty)
}
