package com.streamls.helionplay.data.repository.vod

import com.streamls.helionplay.data.models.vod.XtreamCategory
import com.streamls.helionplay.data.models.vod.XtreamEpisode
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.models.vod.XtreamSeries
import java.util.UUID

interface XtreamVodRepository {

    suspend fun hasActiveServer(): Boolean

    suspend fun getMovieCategories(): List<XtreamCategory>

    suspend fun getMovies(categoryId: String? = null, limit: Int? = null): List<XtreamMovie>

    suspend fun getMovieDetails(movieId: UUID, metadataLanguage: String = "en-US"): XtreamMovie?

    suspend fun getSeriesCategories(): List<XtreamCategory>

    suspend fun getSeriesList(categoryId: String? = null, limit: Int? = null): List<XtreamSeries>

    suspend fun getSeriesDetails(seriesId: UUID, metadataLanguage: String = "en-US"): Pair<XtreamSeries, Map<Int, List<XtreamEpisode>>>?
}
