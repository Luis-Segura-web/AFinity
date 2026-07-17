package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.models.iptv.IptvAccount
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class IptvExpirationPolicyTest {
    private val clock = Clock.fixed(Instant.parse("2026-07-14T12:00:00Z"), ZoneOffset.UTC)

    @Test
    fun emitsDefaultSevenThreeAndOneDayAlerts() {
        listOf(7, 3, 1).forEach { days ->
            val expiration = Instant.parse("2026-07-14T00:00:00Z").plusSeconds(days * 86_400L).epochSecond
            assertEquals(days, IptvExpirationPolicy.alertFor(account(expiration), clock)?.daysRemaining)
        }
    }

    @Test
    fun skipsDatesOutsideConfiguredThresholds() {
        val expiration = Instant.parse("2026-07-19T00:00:00Z").epochSecond
        assertNull(IptvExpirationPolicy.alertFor(account(expiration), clock))
    }

    @Test
    fun deduplicationKeyIncludesExpirationAndThreshold() {
        val first = IptvExpirationPolicy.alertFor(
            account(Instant.parse("2026-07-21T00:00:00Z").epochSecond), clock
        )!!
        val second = first.copy(expirationEpochSeconds = first.expirationEpochSeconds + 86_400L)
        assertNotEquals(first.deduplicationKey, second.deduplicationKey)
    }

    @Test
    fun respectsCustomThresholdsAndDisabledAccounts() {
        val expiration = Instant.parse("2026-07-19T00:00:00Z").epochSecond
        val custom = account(expiration).copy(expirationNotificationDays = "14,5")
        assertEquals(5, IptvExpirationPolicy.alertFor(custom, clock)?.daysRemaining)
        assertNull(
            IptvExpirationPolicy.alertFor(
                custom.copy(expirationNotificationsEnabled = false), clock
            )
        )
    }

    @Test
    fun parsesValidUniqueThresholds() {
        assertEquals(setOf(14, 7, 1), IptvExpirationPolicy.parseThresholds("14, 7,7,1,0,400,x"))
        assertEquals(setOf(7, 3, 1), IptvExpirationPolicy.parseThresholds(null))
    }

    private fun account(expiration: Long) = IptvAccount(
        id = "account",
        name = "Home",
        provider = "XTREAM_CODES",
        identityHash = "identity",
        username = "user",
        expirationEpochSeconds = expiration,
        createdAt = 0,
        updatedAt = 0,
    )
}
