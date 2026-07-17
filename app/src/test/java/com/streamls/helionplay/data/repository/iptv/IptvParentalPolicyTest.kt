package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.database.dao.IptvParentalRules
import com.streamls.helionplay.data.models.iptv.IptvParentalCategory
import com.streamls.helionplay.data.models.iptv.IptvParentalSchedule
import com.streamls.helionplay.data.models.iptv.IptvParentalSettings
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertIs

class IptvParentalPolicyTest {
    private val mondayNoon = LocalDateTime.of(2026, 7, 13, 12, 0)

    @Test
    fun blocksLiveTvWhenDisabled() {
        val decision = IptvParentalPolicy.evaluate(
            rules = rules(liveTvAllowed = false),
            action = IptvParentalAction.PLAY_LIVE,
            categoryId = "1",
            contentType = "live",
            now = mondayNoon,
        )

        assertIs<IptvParentalDecision.Denied>(decision)
    }

    @Test
    fun allowsOnlyConfiguredVodCategories() {
        val allowedRules = rules(
            categories = listOf(IptvParentalCategory("profile", "movie", "kids")),
        )

        assertIs<IptvParentalDecision.Allowed>(
            IptvParentalPolicy.evaluate(
                allowedRules,
                IptvParentalAction.PLAY_VOD,
                "kids",
                "movie",
                mondayNoon,
            )
        )
        assertIs<IptvParentalDecision.Denied>(
            IptvParentalPolicy.evaluate(
                allowedRules,
                IptvParentalAction.PLAY_VOD,
                "adult",
                "movie",
                mondayNoon,
            )
        )
    }

    @Test
    fun overnightScheduleContinuesOnFollowingDay() {
        val scheduledRules = rules(
            scheduleEnabled = true,
            schedules = listOf(IptvParentalSchedule("profile", 1, 22 * 60, 2 * 60)),
        )

        assertIs<IptvParentalDecision.Allowed>(
            IptvParentalPolicy.evaluate(
                scheduledRules,
                IptvParentalAction.PLAY_LIVE,
                "1",
                "live",
                LocalDateTime.of(2026, 7, 14, 1, 0),
            )
        )
        assertIs<IptvParentalDecision.Denied>(
            IptvParentalPolicy.evaluate(
                scheduledRules,
                IptvParentalAction.PLAY_LIVE,
                "1",
                "live",
                LocalDateTime.of(2026, 7, 14, 3, 0),
            )
        )
    }

    @Test
    fun blocksDownloadsWhenDisabled() {
        assertIs<IptvParentalDecision.Denied>(
            IptvParentalPolicy.evaluate(
                rules(downloadsAllowed = false),
                IptvParentalAction.DOWNLOAD,
                "kids",
                "movie",
                mondayNoon,
            )
        )
    }

    private fun rules(
        liveTvAllowed: Boolean = true,
        downloadsAllowed: Boolean = true,
        scheduleEnabled: Boolean = false,
        categories: List<IptvParentalCategory> = emptyList(),
        schedules: List<IptvParentalSchedule> = emptyList(),
    ) = IptvParentalRules(
        settings = IptvParentalSettings(
            profileId = "profile",
            liveTvAllowed = liveTvAllowed,
            downloadsAllowed = downloadsAllowed,
            scheduleEnabled = scheduleEnabled,
            updatedAt = 0,
        ),
        categories = categories,
        schedules = schedules,
    )
}
