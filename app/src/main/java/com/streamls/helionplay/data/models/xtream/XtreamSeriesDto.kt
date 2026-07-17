package com.streamls.helionplay.data.models.xtream

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class XtreamSeriesCategoryDto(
    @SerialName("category_id") val categoryId: String,
    @SerialName("category_name") val categoryName: String,
    @SerialName("parent_id") val parentId: Int? = null,
)

@Serializable
data class XtreamSeriesDto(
    @SerialName("num") val num: Int? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("series_id") val seriesId: Int,
    @SerialName("cover") val cover: String? = null,
    @SerialName("plot") val plot: String? = null,
    @SerialName("cast") val cast: String? = null,
    @SerialName("director") val director: String? = null,
    @SerialName("genre") val genre: String? = null,
    @SerialName("releaseDate") val releaseDate: String? = null,
    @SerialName("release_date") val releaseDateAlt: String? = null,
    @SerialName("last_modified") val lastModified: String? = null,
    @SerialName("rating") val rating: String? = null,
    @SerialName("rating_5based") val rating5based: Double? = null,
    @SerialName("backdrop_path") val backdropPath: List<String>? = null,
    @SerialName("youtube_trailer") val youtubeTrailer: String? = null,
    @SerialName("tmdb") val tmdb: JsonElement? = null,
    @SerialName("tmdb_id") val tmdbId: JsonElement? = null,
    @SerialName("episode_run_time") val episodeRunTime: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
)

@Serializable
data class XtreamSeriesInfoDto(
    @SerialName("info") val info: XtreamSeriesInfoDetailsDto? = null,
    @SerialName("seasons") val seasons: List<XtreamSeasonDto>? = null,
    @SerialName("episodes") val episodes: Map<String, List<XtreamEpisodeDto>> = emptyMap(),
)

@Serializable
data class XtreamSeriesInfoDetailsDto(
    @SerialName("name") val name: String? = null,
    @SerialName("plot") val plot: String? = null,
    @SerialName("cast") val cast: String? = null,
    @SerialName("director") val director: String? = null,
    @SerialName("genre") val genre: String? = null,
    @SerialName("releaseDate") val releaseDate: String? = null,
    @SerialName("release_date") val releaseDateAlt: String? = null,
    @SerialName("rating") val rating: String? = null,
    @SerialName("cover") val cover: String? = null,
    @SerialName("backdrop_path") val backdropPath: List<String>? = null,
    @SerialName("youtube_trailer") val youtubeTrailer: String? = null,
    @SerialName("tmdb") val tmdb: JsonElement? = null,
    @SerialName("tmdb_id") val tmdbId: JsonElement? = null,
)

@Serializable
data class XtreamSeasonDto(
    @SerialName("season_number") val seasonNumber: Int? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("cover") val cover: String? = null,
    @SerialName("air_date") val airDate: String? = null,
)

@Serializable
data class XtreamEpisodeDto(
    @SerialName("id") val id: String,
    @SerialName("episode_num") val episodeNum: Int? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("container_extension") val containerExtension: String? = null,
    @SerialName("info") val info: XtreamEpisodeInfoDto? = null,
    @SerialName("season") val season: Int? = null,
    @SerialName("added") val added: String? = null,
)

@Serializable
data class XtreamEpisodeInfoDto(
    @SerialName("duration_secs") val durationSecs: Int? = null,
    @SerialName("duration") val duration: String? = null,
    @SerialName("plot") val plot: String? = null,
    @SerialName("movie_image") val movieImage: String? = null,
    @SerialName("releasedate") val releaseDate: String? = null,
    @SerialName("rating") val rating: Double? = null,
)
