package com.streamls.helionplay.data.repository.iptv

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IptvSubscriptionStatusTest {
    private val clock = Clock.fixed(Instant.parse("2026-07-14T12:00:00Z"), ZoneOffset.UTC)

    @Test
    fun calculatesCalendarDaysRemaining() {
        val expiration = Instant.parse("2026-07-21T00:00:00Z").epochSecond
        assertEquals(7, IptvSubscriptionStatus.daysRemaining(expiration, clock))
    }

    @Test
    fun returnsNegativeDaysForExpiredSubscription() {
        val expiration = Instant.parse("2026-07-12T23:59:59Z").epochSecond
        assertEquals(-2, IptvSubscriptionStatus.daysRemaining(expiration, clock))
    }

    @Test
    fun ignoresMissingOrNonPositiveExpiration() {
        assertNull(IptvSubscriptionStatus.daysRemaining(null, clock))
        assertNull(IptvSubscriptionStatus.daysRemaining(0, clock))
    }

    @Test
    fun normalizesAllowedFormats() {
        assertEquals("m3u8,ts", IptvSubscriptionStatus.normalizedFormats(listOf("TS", " m3u8 ", "ts")))
    }
}
