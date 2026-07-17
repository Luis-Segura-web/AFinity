package com.streamls.helionplay.data.models.iptv

import java.time.Instant

data class XmltvChannel(
    val id: String,
    val displayNames: Map<String, String>,
    val iconUrl: String?,
)

data class XmltvProgram(
    val channelId: String,
    val start: Instant,
    val stop: Instant,
    val titles: Map<String, String>,
    val descriptions: Map<String, String>,
    val categories: List<String>,
    val iconUrl: String?,
    val episodeNumber: String?,
)

data class XmltvDocument(
    val channels: List<XmltvChannel>,
    val programs: List<XmltvProgram>,
)
