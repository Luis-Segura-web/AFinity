package com.streamls.helionplay.data.models.iptv

import com.streamls.helionplay.data.models.media.AfinityChapter
import com.streamls.helionplay.data.models.media.AfinityExternalUrl
import com.streamls.helionplay.data.models.media.AfinityImages
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.media.AfinitySource
import com.streamls.helionplay.data.models.media.AfinitySourceType
import java.util.UUID

data class OfflineIptvItem(
    override val id: UUID,
    override val name: String,
    val filePath: String,
    val extension: String,
    override val images: AfinityImages = AfinityImages(),
    override val originalTitle: String? = null,
    override val overview: String = "",
    override val played: Boolean = false,
    override val favorite: Boolean = false,
    override val liked: Boolean = false,
    override val canPlay: Boolean = true,
    override val canDownload: Boolean = false,
    override val runtimeTicks: Long = 0,
    override val playbackPositionTicks: Long = 0,
    override val unplayedItemCount: Int? = null,
    override val chapters: List<AfinityChapter> = emptyList(),
    override val providerIds: Map<String, String>? = null,
    override val externalUrls: List<AfinityExternalUrl>? = null,
) : AfinityItem {
    override val sources: List<AfinitySource> = listOf(
        AfinitySource(
            id = "offline",
            name = name,
            type = AfinitySourceType.LOCAL,
            path = filePath,
            size = java.io.File(filePath).length(),
            mediaStreams = emptyList(),
            container = extension,
        )
    )
}
