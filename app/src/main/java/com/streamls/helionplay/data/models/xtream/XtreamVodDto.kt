package com.streamls.helionplay.data.models.xtream

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class XtreamVodCategoryDto(
    @SerialName("category_id") val categoryId: String,
    @SerialName("category_name") val categoryName: String,
    @SerialName("parent_id") val parentId: Int? = null,
)

@Serializable
data class XtreamVodStreamDto(
    @SerialName("num") val num: Int? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("stream_type") val streamType: String? = null,
    @SerialName("stream_id") val streamId: Int,
    @SerialName("stream_icon") val streamIcon: String? = null,
    @SerialName("rating") val rating: String? = null,
    @SerialName("rating_5based") val rating5based: Double? = null,
    @SerialName("added") val added: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("container_extension") val containerExtension: String? = null,
    @SerialName("direct_source") val directSource: String? = null,
    @SerialName("tmdb") val tmdb: JsonElement? = null,
    @SerialName("tmdb_id") val tmdbId: JsonElement? = null,
)

@Serializable
data class XtreamVodInfoDto(
    @SerialName("info") val info: XtreamVodInfoDetailsDto? = null,
    @SerialName("movie_data") val movieData: XtreamVodMovieDataDto? = null,
)

@Serializable
data class XtreamVodInfoDetailsDto(
    @SerialName("name") val name: String? = null,
    @SerialName("plot") val plot: String? = null,
    @SerialName("cast") val cast: String? = null,
    @SerialName("director") val director: String? = null,
    @SerialName("genre") val genre: String? = null,
    @SerialName("releasedate") val releaseDate: String? = null,
    @SerialName("release_date") val releaseDateAlt: String? = null,
    @SerialName("rating") val rating: String? = null,
    @SerialName("duration") val duration: String? = null,
    @SerialName("duration_secs") val durationSecs: Int? = null,
    @SerialName("cover_big") val coverBig: String? = null,
    @SerialName("movie_image") val movieImage: String? = null,
    @SerialName("backdrop_path") val backdropPath: List<String>? = null,
    @SerialName("youtube_trailer") val youtubeTrailer: String? = null,
    @SerialName("tmdb") val tmdb: JsonElement? = null,
    @SerialName("tmdb_id") val tmdbId: JsonElement? = null,
)

@Serializable
data class XtreamVodMovieDataDto(
    @SerialName("stream_id") val streamId: Int? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("container_extension") val containerExtension: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("tmdb") val tmdb: JsonElement? = null,
    @SerialName("tmdb_id") val tmdbId: JsonElement? = null,
)
