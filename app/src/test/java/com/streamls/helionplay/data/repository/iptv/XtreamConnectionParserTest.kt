package com.streamls.helionplay.data.repository.iptv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class XtreamConnectionParserTest {
    @Test
    fun parsesGetPhpLink() {
        val parsed = XtreamConnectionParser.parse(
            "https://Example.com:8080/get.php?username=user%40mail&password=p%20ass&type=m3u_plus"
        )

        assertEquals("https://example.com:8080", parsed?.portalUrl)
        assertEquals("user@mail", parsed?.username)
        assertEquals("p ass", parsed?.password)
    }

    @Test
    fun parsesPlayerApiLinkWithoutScheme() {
        val parsed = XtreamConnectionParser.parse(
            "provider.example/player_api.php?username=test&password=secret"
        )

        assertEquals("http://provider.example", parsed?.portalUrl)
        assertEquals("test", parsed?.username)
        assertEquals("secret", parsed?.password)
    }

    @Test
    fun rejectsLinksWithoutCredentials() {
        assertNull(XtreamConnectionParser.parse("https://provider.example/get.php"))
    }
}
