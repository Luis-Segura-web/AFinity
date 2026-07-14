package com.makd.afinity.data.models.livetv

object XtreamStreamUrlBuilder {

    private fun buildBase(host: String, port: Int?): String {
        var base = host.trim()
        if (!base.startsWith("http://") && !base.startsWith("https://")) {
            base = "http://$base"
        }
        base = base.trimEnd('/')
        if (port != null && !base.substringAfter("://").contains(":")) {
            base = "$base:$port"
        }
        return base
    }

    fun liveUrl(
        host: String,
        port: Int?,
        username: String,
        password: String,
        streamId: Int,
        ext: String = "m3u8",
    ): String = "${buildBase(host, port)}/live/$username/$password/$streamId.$ext"

    fun vodUrl(
        host: String,
        port: Int?,
        username: String,
        password: String,
        vodId: Int,
        ext: String,
    ): String = "${buildBase(host, port)}/movie/$username/$password/$vodId.$ext"

    fun seriesEpisodeUrl(
        host: String,
        port: Int?,
        username: String,
        password: String,
        episodeId: String,
        ext: String,
    ): String = "${buildBase(host, port)}/series/$username/$password/$episodeId.$ext"
}
