package com.streamls.helionplay.data.repository.iptv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class IptvScheduleTimeTest {
    @Test
    fun parsesAndFormatsTwentyFourHourTimes() {
        assertEquals(0, IptvScheduleTime.parse("00:00"))
        assertEquals(23 * 60 + 59, IptvScheduleTime.parse("23:59"))
        assertEquals("08:05", IptvScheduleTime.format(8 * 60 + 5))
    }

    @Test
    fun rejectsInvalidTimes() {
        assertNull(IptvScheduleTime.parse("24:00"))
        assertNull(IptvScheduleTime.parse("8pm"))
        assertFailsWith<IllegalArgumentException> { IptvScheduleTime.format(1440) }
    }
}
