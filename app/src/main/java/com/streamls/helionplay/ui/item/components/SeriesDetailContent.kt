package com.streamls.helionplay.ui.item.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.streamls.helionplay.R
import com.streamls.helionplay.data.models.extensions.primaryBlurHash
import com.streamls.helionplay.data.models.extensions.primaryImageUrl
import com.streamls.helionplay.data.models.extensions.showPrimaryImageUrl
import com.streamls.helionplay.data.models.mdblist.MdbListRating
import com.streamls.helionplay.data.models.mdblist.MdbListRatingBadges
import com.streamls.helionplay.data.models.media.AfinityBoxSet
import com.streamls.helionplay.data.models.media.AfinityEpisode
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.media.AfinitySeason
import com.streamls.helionplay.data.models.media.AfinityShow
import com.streamls.helionplay.data.models.tmdb.TmdbReview
import com.streamls.helionplay.navigation.Destination
import com.streamls.helionplay.ui.components.AsyncImage
import com.streamls.helionplay.ui.components.MediaCountBadge
import com.streamls.helionplay.ui.components.PlayedBadge
import com.streamls.helionplay.ui.item.components.shared.BaseMediaDetailContent
import com.streamls.helionplay.ui.item.components.shared.NextUpSection
import com.streamls.helionplay.ui.theme.CardDimensions
import com.streamls.helionplay.ui.theme.CardDimensions.portraitWidth

@Composable
fun SeriesDetailContent(
    item: AfinityShow,
    seasons: List<AfinitySeason>,
    nextEpisode: AfinityEpisode?,
    specialFeatures: List<AfinityItem>,
    containingBoxSets: List<AfinityBoxSet>,
    tmdbReviews: List<TmdbReview> = emptyList(),
    mdbRatings: List<MdbListRating> = emptyList(),
    mdbRatingBadges: MdbListRatingBadges = MdbListRatingBadges(),
    omdbAwards: String? = null,
    isRatingsFromCache: Boolean = false,
    onEpisodeClick: (AfinityEpisode) -> Unit,
    onSpecialFeatureClick: (AfinityItem) -> Unit,
    navController: NavController?,
    onSeasonClick: ((AfinitySeason) -> Unit)? = null,
    widthSizeClass: WindowWidthSizeClass,
) {
    BaseMediaDetailContent(
        item = item,
        specialFeatures = specialFeatures,
        containingBoxSets = containingBoxSets,
        tmdbReviews = tmdbReviews,
        mdbRatings = mdbRatings,
        mdbRatingBadges = mdbRatingBadges,
        omdbAwards = omdbAwards,
        isRatingsFromCache = isRatingsFromCache,
        onSpecialFeatureClick = onSpecialFeatureClick,
        onBoxSetClick = { boxSet ->
            val route = Destination.createItemDetailRoute(boxSet.id.toString())
            navController?.navigate(route)
        },
        onPersonClick = { personId ->
            val route = Destination.createPersonRoute(personId.toString())
            navController?.navigate(route)
        },
        widthSizeClass = widthSizeClass,
    ) {
        if (nextEpisode != null) {
            NextUpSection(
                episode = nextEpisode,
                onEpisodeClick = onEpisodeClick,
                widthSizeClass = widthSizeClass,
            )
        }

        if (seasons.isNotEmpty()) {
            SeasonsSection(
                seasons = seasons,
                navController = navController,
                onSeasonClick = onSeasonClick,
                widthSizeClass = widthSizeClass,
            )
        }
    }
}

@Composable
internal fun SeasonsSection(
    seasons: List<AfinitySeason>,
    navController: NavController?,
    onSeasonClick: ((AfinitySeason) -> Unit)? = null,
    widthSizeClass: WindowWidthSizeClass,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.seasons_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )

        val cardWidth = widthSizeClass.portraitWidth

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 0.dp),
        ) {
            items(seasons, key = { it.id.toString() }) { season ->
                SeasonCard(
                    season = season,
                    onClick = {
                        if (onSeasonClick != null) {
                            onSeasonClick(season)
                        } else {
                            val route = Destination.createEpisodeListRoute(
                                seasonId = season.id.toString(),
                                seasonName = season.name,
                                seriesId = season.seriesId.toString(),
                            )
                            navController?.navigate(route)
                        }
                    },
                    cardWidth = cardWidth,
                )
            }
        }
    }
}

@Composable
internal fun SeasonCard(season: AfinitySeason, onClick: () -> Unit, cardWidth: Dp) {

    Column(modifier = Modifier.width(cardWidth)) {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().aspectRatio(CardDimensions.ASPECT_RATIO_PORTRAIT),
            colors =
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    imageUrl = season.images.primaryImageUrl ?: season.images.showPrimaryImageUrl,
                    contentDescription = season.name,
                    blurHash =
                        season.images.primaryBlurHash ?: season.images.showPrimaryImageBlurHash,
                    targetWidth = cardWidth,
                    targetHeight = cardWidth * 3f / 2f,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )

                val visuallyPlayed = season.played

                if (visuallyPlayed) {
                    PlayedBadge(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                } else {
                    season.unplayedItemCount?.let { unwatchedCount ->
                        if (unwatchedCount > 0) {
                            MediaCountBadge(
                                text =
                                    if (unwatchedCount > 99)
                                        stringResource(R.string.home_episode_count_plus)
                                    else
                                        stringResource(
                                            R.string.home_episode_count_fmt,
                                            unwatchedCount,
                                        ),
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = season.name,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
        )

        season.productionYear?.let { year ->
            Text(
                text = year.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
