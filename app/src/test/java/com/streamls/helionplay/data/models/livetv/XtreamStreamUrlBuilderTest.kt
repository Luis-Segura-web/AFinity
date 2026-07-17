package com.streamls.helionplay.data.models.livetv

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class XtreamStreamUrlBuilderTest {
    @Test fun buildsCatchupWithServerLocalTimeAndSanitizedExtension() {
        assertEquals(
            "https://portal.test:8443/timeshift/user/pass/45/2026-07-14:12-00/42.ts",
            XtreamStreamUrlBuilder.catchupUrl(
                "https://portal.test", 8443, "user", "pass", 42,
                Instant.parse("2026-07-14T18:00:00Z"), 45, -360, "..TS!",
            ),
        )
    }

    @Test fun rejectsInvalidDuration() {
        assertFailsWith<IllegalArgumentException> {
            XtreamStreamUrlBuilder.catchupUrl("host", null, "u", "p", 1, Instant.EPOCH, 0)
        }
    }
}
