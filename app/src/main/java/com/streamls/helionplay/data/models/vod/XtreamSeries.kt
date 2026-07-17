package com.streamls.helionplay.data.models.vod

import com.streamls.helionplay.data.models.media.AfinityChapter
import com.streamls.helionplay.data.models.media.AfinityExternalUrl
import com.streamls.helionplay.data.models.media.AfinityImages
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.media.AfinitySource
import java.util.UUID

data class XtreamSeries(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String? = null,
    override val overview: String = "",
    override val played: Boolean = false,
    override val favorite: Boolean = false,
    override val liked: Boolean = false,
    override val canPlay: Boolean = false,
    override val canDownload: Boolean = false,
    override val sources: List<AfinitySource> = emptyList(),
    override val runtimeTicks: Long = 0,
    override val playbackPositionTicks: Long = 0,
    override val unplayedItemCount: Int? = null,
    override val images: AfinityImages,
    override val chapters: List<AfinityChapter> = emptyList(),
    override val providerIds: Map<String, String>? = null,
    override val externalUrls: List<AfinityExternalUrl>? = null,
    val seriesId: Int,
    val categoryId: String?,
    val rating: Float?,
    val genre: String?,
    val releaseDate: String?,
    val dateAddedEpochSeconds: Long? = null,
    val cast: String?,
    val director: String?,
    val seasonImages: Map<Int, String> = emptyMap(),
    val seasonEpisodeCounts: Map<Int, Int> = emptyMap(),
    val castCredits: List<XtreamCredit> = emptyList(),
    val directors: List<XtreamCredit> = emptyList(),
    val writers: List<XtreamCredit> = emptyList(),
    val trailerUrl: String? = null,
    val tagline: String? = null,
    val officialRating: String? = null,
    val status: String? = null,
) : AfinityItem
