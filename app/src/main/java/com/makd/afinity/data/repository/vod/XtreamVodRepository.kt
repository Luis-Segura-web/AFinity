package com.makd.afinity.data.repository.vod

import com.makd.afinity.data.models.vod.XtreamCategory
import com.makd.afinity.data.models.vod.XtreamEpisode
import com.makd.afinity.data.models.vod.XtreamMovie
import com.makd.afinity.data.models.vod.XtreamSeries
import java.util.UUID

interface XtreamVodRepository {

    suspend fun hasActiveServer(): Boolean

    suspend fun getMovieCategories(): List<XtreamCategory>

    suspend fun getMovies(categoryId: String? = null): List<XtreamMovie>

    suspend fun getMovieDetails(movieId: UUID): XtreamMovie?

    suspend fun getSeriesCategories(): List<XtreamCategory>

    suspend fun getSeriesList(categoryId: String? = null): List<XtreamSeries>

    suspend fun getSeriesDetails(seriesId: UUID): Pair<XtreamSeries, Map<Int, List<XtreamEpisode>>>?
}
