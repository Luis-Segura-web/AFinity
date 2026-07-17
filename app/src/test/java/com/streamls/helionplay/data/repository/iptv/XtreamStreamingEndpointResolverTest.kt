package com.streamls.helionplay.data.repository.iptv

import org.junit.Assert.assertEquals
import org.junit.Test

class XtreamStreamingEndpointResolverTest {
    @Test
    fun `uses advertised https endpoint independently from portal`() {
        val result = XtreamStreamingEndpointResolver.resolve(
            portalUrl = "https://portal.example:2083",
            advertisedUrl = "stream.example",
            advertisedProtocol = "https",
            httpPort = "2086",
            httpsPort = "8443",
        )
        assertEquals("https://stream.example", result.address)
        assertEquals(8443, result.port)
    }

    @Test
    fun `falls back to portal endpoint when server info is absent`() {
        val result = XtreamStreamingEndpointResolver.resolve(
            portalUrl = "http://portal.example:8080",
            advertisedUrl = null,
            advertisedProtocol = null,
            httpPort = null,
            httpsPort = null,
        )
        assertEquals("http://portal.example", result.address)
        assertEquals(8080, result.port)
    }
}
