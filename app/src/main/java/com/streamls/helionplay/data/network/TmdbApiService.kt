package com.streamls.helionplay.data.network

import com.streamls.helionplay.data.models.tmdb.TmdbReviewResponse
import com.streamls.helionplay.data.models.tmdb.TmdbDetails
import com.streamls.helionplay.data.models.tmdb.TmdbSearchResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {

    @GET("3/search/movie")
    suspend fun searchMovies(
        @Header("Authorization") authorization: String,
        @Query("query") query: String,
        @Query("language") language: String,
        @Query("year") year: Int? = null,
    ): TmdbSearchResponse

    @GET("3/search/tv")
    suspend fun searchSeries(
        @Header("Authorization") authorization: String,
        @Query("query") query: String,
        @Query("language") language: String,
        @Query("first_air_date_year") year: Int? = null,
    ): TmdbSearchResponse

    @GET("3/movie/{id}")
    suspend fun getIptvMovieDetails(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int,
        @Query("language") language: String,
        @Query("append_to_response") appendToResponse: String = "credits,videos,release_dates,external_ids,images",
        @Query("include_image_language") includeImageLanguage: String = "en,null",
    ): TmdbDetails

    @GET("3/tv/{id}")
    suspend fun getIptvSeriesDetails(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int,
        @Query("language") language: String,
        @Query("append_to_response") appendToResponse: String = "credits,videos,external_ids,images",
        @Query("include_image_language") includeImageLanguage: String = "en,null",
    ): TmdbDetails

    @GET("3/authentication")
    suspend fun validateReadAccessToken(
        @Header("Authorization") authorization: String,
    ): Response<ResponseBody>

    @GET("3/movie/{movie_id}/reviews")
    suspend fun getMovieReviews(
        @Path("movie_id") movieId: String,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
    ): TmdbReviewResponse

    @GET("3/tv/{series_id}/reviews")
    suspend fun getSeriesReviews(
        @Path("series_id") seriesId: String,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
    ): TmdbReviewResponse

    @GET("3/authentication")
    suspend fun validateApiKey(@Query("api_key") apiKey: String): Response<ResponseBody>
}
