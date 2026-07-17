package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.database.dao.IptvParentalRules
import java.time.LocalDateTime

enum class IptvParentalAction { PLAY_VOD, PLAY_LIVE, DOWNLOAD }

sealed interface IptvParentalDecision {
    data object Allowed : IptvParentalDecision
    data class Denied(val reason: String) : IptvParentalDecision
}

object IptvParentalPolicy {
    fun evaluate(
        rules: IptvParentalRules,
        action: IptvParentalAction,
        categoryId: String?,
        contentType: String?,
        now: LocalDateTime,
    ): IptvParentalDecision {
        val settings = rules.settings
        if (action == IptvParentalAction.PLAY_LIVE && !settings.liveTvAllowed) {
            return IptvParentalDecision.Denied("Live TV is disabled for this profile")
        }
        if (action == IptvParentalAction.DOWNLOAD && !settings.downloadsAllowed) {
            return IptvParentalDecision.Denied("Downloads are disabled for this profile")
        }
        if (settings.scheduleEnabled && !isInsideSchedule(rules, now)) {
            return IptvParentalDecision.Denied("This profile cannot start new content at this time")
        }
        if (action == IptvParentalAction.PLAY_VOD) {
            if (categoryId == null || contentType == null) {
                return IptvParentalDecision.Denied("Content without an allowed category is blocked")
            }
            val allowed = rules.categories.any {
                it.contentType == contentType && it.categoryId == categoryId
            }
            if (!allowed) return IptvParentalDecision.Denied("This category is not allowed")
        }
        return IptvParentalDecision.Allowed
    }

    private fun isInsideSchedule(rules: IptvParentalRules, now: LocalDateTime): Boolean {
        val day = now.dayOfWeek.value
        val minute = now.hour * 60 + now.minute
        val previousDay = if (day == 1) 7 else day - 1
        return rules.schedules.any { schedule ->
            if (schedule.startMinute <= schedule.endMinute) {
                schedule.dayOfWeek == day && minute in schedule.startMinute until schedule.endMinute
            } else {
                (schedule.dayOfWeek == day && minute >= schedule.startMinute) ||
                    (schedule.dayOfWeek == previousDay && minute < schedule.endMinute)
            }
        }
    }
}
