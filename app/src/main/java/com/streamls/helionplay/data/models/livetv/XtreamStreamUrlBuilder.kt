package com.streamls.helionplay.data.models.livetv

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object XtreamStreamUrlBuilder {
    private val catchupTime = DateTimeFormatter.ofPattern("yyyy-MM-dd:HH-mm")

    private fun buildBase(host: String, port: Int?): String {
        var base = host.trim()
        if (!base.startsWith("http://") && !base.startsWith("https://")) base = "http://$base"
        base = base.trimEnd('/')
        if (port != null && !base.substringAfter("://").contains(":")) base = "$base:$port"
        return base
    }

    fun liveUrl(host: String, port: Int?, username: String, password: String, streamId: Int, ext: String = "m3u8"): String =
        "${buildBase(host, port)}/live/$username/$password/$streamId.$ext"

    fun vodUrl(host: String, port: Int?, username: String, password: String, vodId: Int, ext: String): String =
        "${buildBase(host, port)}/movie/$username/$password/$vodId.$ext"

    fun seriesEpisodeUrl(host: String, port: Int?, username: String, password: String, episodeId: String, ext: String): String =
        "${buildBase(host, port)}/series/$username/$password/$episodeId.$ext"

    fun catchupUrl(
        host: String,
        port: Int?,
        username: String,
        password: String,
        streamId: Int,
        start: Instant,
        durationMinutes: Int,
        serverOffsetMinutes: Int = 0,
        ext: String = "ts",
    ): String {
        require(durationMinutes > 0) { "Catch-up duration must be positive" }
        val safeExtension = ext.lowercase().filter(Char::isLetterOrDigit).take(8).ifBlank { "ts" }
        val offset = ZoneOffset.ofTotalSeconds(serverOffsetMinutes.coerceIn(-1080, 1080) * 60)
        val formattedStart = catchupTime.format(start.atOffset(offset))
        return "${buildBase(host, port)}/timeshift/$username/$password/$durationMinutes/$formattedStart/$streamId.$safeExtension"
    }
}
