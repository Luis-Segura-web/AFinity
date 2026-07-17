package com.streamls.helionplay.data.network

import com.streamls.helionplay.data.models.xtream.XtreamAuthResponseDto
import com.streamls.helionplay.data.models.xtream.XtreamLiveCategoryDto
import com.streamls.helionplay.data.models.xtream.XtreamLiveStreamDto
import com.streamls.helionplay.data.models.xtream.XtreamSeriesCategoryDto
import com.streamls.helionplay.data.models.xtream.XtreamSeriesDto
import com.streamls.helionplay.data.models.xtream.XtreamSeriesInfoDto
import com.streamls.helionplay.data.models.xtream.XtreamShortEpgDto
import com.streamls.helionplay.data.models.xtream.XtreamVodCategoryDto
import com.streamls.helionplay.data.models.xtream.XtreamVodInfoDto
import com.streamls.helionplay.data.models.xtream.XtreamVodStreamDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface XtreamApiService {

    @GET("player_api.php") suspend fun authenticate(): Response<XtreamAuthResponseDto>

    @GET("player_api.php?action=get_live_categories")
    suspend fun getLiveCategories(): Response<List<XtreamLiveCategoryDto>>

    @GET("player_api.php?action=get_live_streams")
    suspend fun getLiveStreams(
        @Query("category_id") categoryId: String? = null
    ): Response<List<XtreamLiveStreamDto>>

    @GET("player_api.php?action=get_vod_categories")
    suspend fun getVodCategories(): Response<List<XtreamVodCategoryDto>>

    @GET("player_api.php?action=get_vod_streams")
    suspend fun getVodStreams(
        @Query("category_id") categoryId: String? = null
    ): Response<List<XtreamVodStreamDto>>

    @GET("player_api.php?action=get_vod_info")
    suspend fun getVodInfo(@Query("vod_id") vodId: String): Response<XtreamVodInfoDto>

    @GET("player_api.php?action=get_series_categories")
    suspend fun getSeriesCategories(): Response<List<XtreamSeriesCategoryDto>>

    @GET("player_api.php?action=get_series")
    suspend fun getSeries(
        @Query("category_id") categoryId: String? = null
    ): Response<List<XtreamSeriesDto>>

    @GET("player_api.php?action=get_series_info")
    suspend fun getSeriesInfo(@Query("series_id") seriesId: String): Response<XtreamSeriesInfoDto>

    @GET("player_api.php?action=get_short_epg")
    suspend fun getShortEpg(
        @Query("stream_id") streamId: String,
        @Query("limit") limit: Int = 50,
    ): Response<XtreamShortEpgDto>
}
