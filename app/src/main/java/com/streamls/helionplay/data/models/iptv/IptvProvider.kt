package com.streamls.helionplay.data.models.iptv

enum class IptvProvider(val enabled: Boolean) {
    XTREAM_CODES(true),
    M3U(false),
    M3U_PLUS(false),
}

enum class IptvProfileType {
    ADULT,
    CHILD,
}
