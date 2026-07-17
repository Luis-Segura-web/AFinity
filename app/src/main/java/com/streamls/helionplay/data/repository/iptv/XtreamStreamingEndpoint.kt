package com.streamls.helionplay.data.repository.iptv

import java.net.URI

data class XtreamStreamingEndpoint(val address: String, val port: Int?)

object XtreamStreamingEndpointResolver {
    fun resolve(
        portalUrl: String,
        advertisedUrl: String?,
        advertisedProtocol: String?,
        httpPort: String?,
        httpsPort: String?,
    ): XtreamStreamingEndpoint {
        val portal = URI(portalUrl)
        val protocol = advertisedProtocol?.trim()?.lowercase()
            ?.takeIf { it == "http" || it == "https" }
            ?: portal.scheme?.lowercase()?.takeIf { it == "http" || it == "https" }
            ?: "http"
        val host = advertisedUrl?.trim()
            ?.removePrefix("http://")?.removePrefix("https://")
            ?.substringBefore('/')?.substringBefore(':')?.takeIf(String::isNotBlank)
            ?: portal.host
            ?: portalUrl.substringAfter("://").substringBefore(':').substringBefore('/')
        val port = (if (protocol == "https") httpsPort else httpPort)
            ?.trim()?.toIntOrNull()?.takeIf { it in 1..65535 }
            ?: portal.port.takeIf { it in 1..65535 }
        return XtreamStreamingEndpoint("$protocol://$host", port)
    }
}
