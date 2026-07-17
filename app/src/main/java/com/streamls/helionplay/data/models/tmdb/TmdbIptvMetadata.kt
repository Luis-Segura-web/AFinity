package com.streamls.helionplay.data.models.tmdb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbSearchResponse(val results: List<TmdbSearchItem> = emptyList())

@Serializable
data class TmdbSearchItem(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
)

@Serializable
data class TmdbDetails(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("original_name") val originalName: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    val genres: List<TmdbGenre> = emptyList(),
    val runtime: Int? = null,
    val tagline: String? = null,
    val status: String? = null,
    val homepage: String? = null,
    val credits: TmdbCredits? = null,
    val videos: TmdbVideos? = null,
    @SerialName("release_dates") val releaseDates: TmdbReleaseDates? = null,
    @SerialName("external_ids") val externalIds: TmdbExternalIds? = null,
    val images: TmdbImages? = null,
)

@Serializable data class TmdbImages(val logos: List<TmdbImage> = emptyList())
@Serializable data class TmdbImage(
    @SerialName("file_path") val filePath: String,
    @SerialName("iso_639_1") val language: String? = null,
)

@Serializable data class TmdbCredits(
    val cast: List<TmdbCastMember> = emptyList(),
    val crew: List<TmdbCrewMember> = emptyList(),
)

@Serializable data class TmdbCastMember(
    val id: Int, val name: String, val character: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
)

@Serializable data class TmdbCrewMember(
    val id: Int, val name: String, val job: String? = null, val department: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
)

@Serializable data class TmdbVideos(val results: List<TmdbVideo> = emptyList())
@Serializable data class TmdbVideo(
    val key: String, val site: String? = null, val type: String? = null, val official: Boolean? = null,
)

@Serializable data class TmdbReleaseDates(val results: List<TmdbReleaseCountry> = emptyList())
@Serializable data class TmdbReleaseCountry(
    @SerialName("iso_3166_1") val country: String,
    @SerialName("release_dates") val releases: List<TmdbReleaseCertification> = emptyList(),
)
@Serializable data class TmdbReleaseCertification(val certification: String? = null, val type: Int? = null)
@Serializable data class TmdbExternalIds(@SerialName("imdb_id") val imdbId: String? = null)

@Serializable data class TmdbGenre(val id: Int, val name: String)
