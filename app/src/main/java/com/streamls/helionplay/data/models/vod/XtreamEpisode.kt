package com.streamls.helionplay.data.models.vod

import com.streamls.helionplay.data.models.media.AfinityChapter
import com.streamls.helionplay.data.models.media.AfinityExternalUrl
import com.streamls.helionplay.data.models.media.AfinityImages
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.media.AfinitySource
import java.util.UUID

data class XtreamEpisode(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String? = null,
    override val overview: String = "",
    override val played: Boolean = false,
    override val favorite: Boolean = false,
    override val liked: Boolean = false,
    override val canPlay: Boolean = true,
    override val canDownload: Boolean = false,
    override val sources: List<AfinitySource> = emptyList(),
    override val runtimeTicks: Long = 0,
    override val playbackPositionTicks: Long = 0,
    override val unplayedItemCount: Int? = null,
    override val images: AfinityImages,
    override val chapters: List<AfinityChapter> = emptyList(),
    override val providerIds: Map<String, String>? = null,
    override val externalUrls: List<AfinityExternalUrl>? = null,
    val episodeId: String,
    val seriesId: Int,
    val seriesName: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
) : AfinityItem
