package com.streamls.helionplay.data.repository.iptv

import java.time.LocalTime

object IptvScheduleTime {
    fun parse(value: String): Int? = runCatching {
        val time = LocalTime.parse(value.trim())
        time.hour * 60 + time.minute
    }.getOrNull()

    fun format(minutes: Int): String {
        require(minutes in 0 until 24 * 60) { "Minutes must be within one day" }
        return "%02d:%02d".format(minutes / 60, minutes % 60)
    }
}
