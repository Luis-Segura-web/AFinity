package com.streamls.helionplay.data.repository.iptv

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class ParsedXtreamConnection(
    val portalUrl: String,
    val username: String,
    val password: String,
)

object XtreamConnectionParser {
    fun parse(value: String): ParsedXtreamConnection? {
        val candidate = value.trim().let { if ("://" in it) it else "http://$it" }
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase()?.takeIf { it == "http" || it == "https" } ?: return null
        val authority = uri.rawAuthority?.takeIf { it.isNotBlank() } ?: return null
        val query = parseQuery(uri.rawQuery)
        val username = query["username"]?.takeIf { it.isNotBlank() } ?: return null
        val password = query["password"]?.takeIf { it.isNotBlank() } ?: return null
        return ParsedXtreamConnection(
            portalUrl = normalizePortalUrl("$scheme://$authority"),
            username = username,
            password = password,
        )
    }

    fun normalizePortalUrl(value: String): String {
        val candidate = value.trim().let { if ("://" in it) it else "http://$it" }
        val uri = URI(candidate)
        val scheme = uri.scheme.lowercase()
        val host = uri.host?.lowercase() ?: throw IllegalArgumentException("Invalid portal host")
        val port = if (uri.port >= 0) ":${uri.port}" else ""
        val path = uri.path.orEmpty().trimEnd('/').takeUnless {
            it.endsWith("/get.php", true) || it.endsWith("/player_api.php", true)
        }.orEmpty()
        return "$scheme://$host$port$path".trimEnd('/')
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> =
        rawQuery.orEmpty().split('&').mapNotNull { part ->
            val separator = part.indexOf('=')
            if (separator <= 0) return@mapNotNull null
            decode(part.substring(0, separator)).lowercase() to decode(part.substring(separator + 1))
        }.toMap()

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())
}
