package com.streamls.helionplay.ui.xtream.series

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.streamls.helionplay.R
import com.streamls.helionplay.ui.components.OutlinedBackdropTitle
import com.streamls.helionplay.data.models.vod.XtreamEpisode
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.data.models.media.AfinityShow
import com.streamls.helionplay.data.models.media.AfinityEpisode
import com.streamls.helionplay.data.models.media.AfinitySeason
import com.streamls.helionplay.data.models.media.AfinityImages
import com.streamls.helionplay.data.models.media.AfinityPerson
import com.streamls.helionplay.data.models.media.AfinityPersonImage
import org.jellyfin.sdk.model.api.PersonKind
import com.streamls.helionplay.data.models.common.EpisodeLayout
import com.streamls.helionplay.ui.components.AsyncImage
import com.streamls.helionplay.ui.components.AfinityTopAppBar
import com.streamls.helionplay.ui.item.components.EpisodeDetailOverlay
import com.streamls.helionplay.ui.item.components.SeasonCard
import com.streamls.helionplay.ui.item.components.SeriesDetailContent as OriginalSeriesDetailContent
import com.streamls.helionplay.ui.item.components.SeasonDetailContent as OriginalSeasonDetailContent
import com.streamls.helionplay.ui.components.ContinueWatchingCard
import com.streamls.helionplay.ui.components.EpisodeListCard
import com.streamls.helionplay.ui.item.components.shared.ActionButtonsRow
import com.streamls.helionplay.ui.item.components.shared.BaseMediaDetailContent
import com.streamls.helionplay.ui.item.components.shared.HeroSection
import com.streamls.helionplay.ui.item.components.shared.LandscapeBackdrop
import com.streamls.helionplay.ui.item.components.shared.MetadataRow
import com.streamls.helionplay.ui.item.components.shared.PrimaryPlaybackButton
import com.streamls.helionplay.ui.item.components.shared.PlaybackSelection
import com.streamls.helionplay.ui.utils.rememberTopBarOpacity
import com.streamls.helionplay.ui.utils.StatusBarAppearance
import com.streamls.helionplay.ui.xtream.player.XtreamPlayerLauncher
import com.streamls.helionplay.ui.xtream.toDownloadInfo
import com.streamls.helionplay.ui.utils.verticalLayoutOffset
import com.streamls.helionplay.ui.theme.CardDimensions
import com.streamls.helionplay.ui.theme.CardDimensions.landscapeWidth
import com.streamls.helionplay.ui.theme.CardDimensions.portraitWidth
import com.streamls.helionplay.util.rememberPreferencesRepository
import androidx.core.net.toUri
import androidx.paging.PagingData
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import java.util.UUID

@Composable
fun XtreamSeriesDetailScreen(
    seriesId: UUID,
    profileId: String? = null,
    metadataLanguage: String = "en-US",
    onBackClick: () -> Unit,
    onEpisodeClick: (XtreamEpisode) -> Unit,
    onFavoriteClick: (XtreamSeries) -> Unit = {},
    onFollowClick: (XtreamSeries) -> Unit = {},
    onAddToListClick: (XtreamSeries) -> Unit = {},
    onDownloadEpisode: (XtreamEpisode) -> Unit = {},
    initialSeason: Int? = null,
    onSeasonClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: XtreamSeriesDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(seriesId, metadataLanguage, profileId) {
        viewModel.load(seriesId, metadataLanguage, profileId)
    }
    DisposableEffect(lifecycleOwner, seriesId, profileId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshProgress()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    when {
        state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.series == null -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(state.error ?: "Series not found", color = MaterialTheme.colorScheme.error)
        }
        else -> {
            val playEpisode: (XtreamEpisode) -> Unit = { episode ->
                val profileId = viewModel.activeProfileId()
                if (profileId != null) {
                    XtreamPlayerLauncher.launchEpisode(context, episode.id, seriesId, profileId)
                } else {
                    onEpisodeClick(episode)
                }
            }
            SeriesDetailContent(
            series = state.series!!, episodesBySeason = state.episodesBySeason,
            downloads = state.downloads,
            onBackClick = onBackClick, onEpisodeClick = playEpisode,
            onFavoriteClick = { value -> viewModel.toggleFavorite(); onFavoriteClick(value) },
            onFollowClick = { value -> viewModel.toggleFollowed(); onFollowClick(value) },
            onAddToListClick = onAddToListClick, onDownloadEpisode = onDownloadEpisode,
            initialSeason = initialSeason, onSeasonClick = onSeasonClick,
            modifier = modifier,
            viewModel = viewModel,
        )
        }
    }
}

@Composable
private fun SeriesDetailContent(
    series: XtreamSeries,
    episodesBySeason: Map<Int, List<XtreamEpisode>>,
    downloads: Map<String, com.streamls.helionplay.data.models.iptv.IptvDownload>,
    onBackClick: () -> Unit,
    onEpisodeClick: (XtreamEpisode) -> Unit,
    onFavoriteClick: (XtreamSeries) -> Unit,
    onFollowClick: (XtreamSeries) -> Unit,
    onAddToListClick: (XtreamSeries) -> Unit,
    onDownloadEpisode: (XtreamEpisode) -> Unit,
    initialSeason: Int?,
    onSeasonClick: ((Int) -> Unit)?,
    modifier: Modifier,
    viewModel: XtreamSeriesDetailViewModel,
) {
    val seasons = episodesBySeason.keys.sorted()
    val orderedEpisodes = remember(episodesBySeason) {
        episodesBySeason.values.flatten().sortedWith(
            compareBy<XtreamEpisode> { it.seasonNumber }.thenBy { it.episodeNumber },
        )
    }
    val nextEpisode = orderedEpisodes.firstOrNull {
        !it.played && it.playbackPositionTicks > 0L
    } ?: orderedEpisodes.firstOrNull { !it.played }
        ?: orderedEpisodes.firstOrNull()
    var selectedSeason by rememberSaveable(series.id.toString(), initialSeason) {
        mutableIntStateOf(initialSeason ?: nextEpisode?.seasonNumber ?: seasons.firstOrNull() ?: 1)
    }
    var openedSeason by rememberSaveable(series.id.toString(), initialSeason) {
        androidx.compose.runtime.mutableStateOf(initialSeason)
    }
    var selectedEpisode by remember(series.id) { androidx.compose.runtime.mutableStateOf<XtreamEpisode?>(null) }
    val item = series.toOriginalShowModel(seasons.size, episodesBySeason.values.sumOf(List<XtreamEpisode>::size))
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val lazyListState = rememberLazyListState()
    val topBarOpacity by rememberTopBarOpacity(lazyListState)
    StatusBarAppearance(
        useDarkIcons = MaterialTheme.colorScheme.background.luminance() > 0.5f &&
            topBarOpacity >= 0.65f,
    )
    val uriHandler = LocalUriHandler.current
    val visibleSeason = openedSeason ?: selectedSeason
    val firstEpisode = if (openedSeason == null) {
        nextEpisode
    } else {
        episodesBySeason[visibleSeason]?.firstOrNull {
            !it.played && it.playbackPositionTicks > 0L
        } ?: episodesBySeason[visibleSeason]?.firstOrNull { !it.played }
            ?: episodesBySeason[visibleSeason]?.firstOrNull()
    }
    val visibleSeasons = if (openedSeason == null) seasons else emptyList()
    val visibleEpisodes = if (openedSeason == null) emptyList() else episodesBySeason[visibleSeason].orEmpty()
    val metadataItem = if (openedSeason == null) item else
        series.toOriginalSeason(visibleSeason, visibleEpisodes.size)
    val openSeason: (Int) -> Unit = { season ->
        selectedSeason = season
        if (onSeasonClick != null) onSeasonClick(season) else openedSeason = season
    }
    val openEpisode: (XtreamEpisode) -> Unit = { selectedEpisode = it }
    BackHandler(enabled = openedSeason != null && selectedEpisode == null) {
        if (initialSeason != null) onBackClick() else openedSeason = null
    }

    Box(modifier.fillMaxSize()) {
        if (isLandscape) {
            LandscapeSeriesDetailContent(
                series, item, metadataItem, visibleSeasons, visibleSeason, openSeason,
                visibleEpisodes, firstEpisode, lazyListState,
                uriHandler, if (openedSeason == null) onEpisodeClick else openEpisode, onFavoriteClick, onFollowClick,
                onAddToListClick, onDownloadEpisode,
                viewModel::togglePlayed,
            )
        } else {
            PortraitSeriesDetailContent(
                series, item, metadataItem, visibleSeasons, visibleSeason, openSeason,
                visibleEpisodes, firstEpisode, lazyListState,
                uriHandler, if (openedSeason == null) onEpisodeClick else openEpisode, onFavoriteClick, onFollowClick,
                onAddToListClick, onDownloadEpisode,
                viewModel::togglePlayed,
            )
        }
        AfinityTopAppBar(
            title = {},
            onHomeClick = {
                if (openedSeason != null && initialSeason == null) openedSeason = null else onBackClick()
            },
            backgroundOpacity = { topBarOpacity },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        selectedEpisode?.let { episode ->
            val originalEpisode = episode.toOriginalEpisode(series.id)
            val download = downloads[episode.id.toString()]
            EpisodeDetailOverlay(
                episode = originalEpisode,
                isInWatchlist = episode.liked,
                downloadInfo = download?.toDownloadInfo(episode),
                onDismiss = { selectedEpisode = null },
                onPlayClick = { _, _ -> selectedEpisode = null; onEpisodeClick(episode) },
                onToggleFavorite = {
                    viewModel.toggleEpisodeFavorite(episode) { value ->
                        selectedEpisode = selectedEpisode?.copy(favorite = value)
                    }
                },
                onToggleWatchlist = {
                    viewModel.toggleEpisodeFollowed(episode) { value ->
                        selectedEpisode = selectedEpisode?.copy(liked = value)
                    }
                },
                onToggleWatched = {
                    viewModel.toggleEpisodePlayed(episode) { value ->
                        selectedEpisode = selectedEpisode?.copy(played = value, playbackPositionTicks = 0)
                    }
                },
                onDownloadClick = { onDownloadEpisode(episode) },
                onPauseDownload = { download?.let(viewModel::pauseDownload) },
                onResumeDownload = { download?.let(viewModel::resumeDownload) },
                onCancelDownload = { download?.let(viewModel::cancelDownload) },
                canDownload = episode.canDownload,
            )
        }
    }
}

@Composable
private fun LandscapeSeriesDetailContent(
    series: XtreamSeries,
    item: AfinityShow,
    metadataItem: com.streamls.helionplay.data.models.media.AfinityItem,
    seasons: List<Int>,
    selectedSeason: Int,
    onSeasonSelected: (Int) -> Unit,
    episodes: List<XtreamEpisode>,
    firstEpisode: XtreamEpisode?,
    lazyListState: androidx.compose.foundation.lazy.LazyListState,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    onEpisodeClick: (XtreamEpisode) -> Unit,
    onFavoriteClick: (XtreamSeries) -> Unit,
    onFollowClick: (XtreamSeries) -> Unit,
    onAddToListClick: (XtreamSeries) -> Unit,
    onDownloadEpisode: (XtreamEpisode) -> Unit,
    onToggleWatched: () -> Unit,
) {
    val density = LocalDensity.current
    val statusBarHeight = WindowInsets.statusBars.getTop(density)
    val displayCutoutLeft = WindowInsets.displayCutout.getLeft(density, LayoutDirection.Ltr)
    val colors = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = colors.copy(
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color.White.copy(alpha = 0.7f),
            outline = Color.White.copy(alpha = 0.5f),
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            LandscapeBackdrop(item = metadataItem, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
            Image(
                painter = painterResource(R.drawable.mask),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
            )
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = with(density) { statusBarHeight.toDp() } + 64.dp,
                    start = with(density) { displayCutoutLeft.toDp() } + 16.dp,
                    end = 16.dp,
                    bottom = 16.dp,
                ),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SeriesLogoHeader(series, true)
                        MetadataRow(metadataItem)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.widthIn(max = 200.dp)) {
                                PrimaryPlaybackButton(
                                    item = item,
                                    nextEpisode = firstEpisode?.toOriginalEpisode(series.id),
                                    selectedMediaSource = null,
                                    isLoading = false,
                                    onPlayRequested = { _, _ -> firstEpisode?.let(onEpisodeClick) },
                                )
                            }
                            SeriesActionButtons(
                                series, item, uriHandler, true, onFavoriteClick, onFollowClick,
                                onAddToListClick, Modifier.weight(2f),
                                onToggleWatched,
                            )
                        }
                        XtreamSeasonAndEpisodes(
                            series, seasons, selectedSeason, onSeasonSelected, episodes,
                            firstEpisode, onEpisodeClick, onDownloadEpisode,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitSeriesDetailContent(
    series: XtreamSeries,
    item: AfinityShow,
    metadataItem: com.streamls.helionplay.data.models.media.AfinityItem,
    seasons: List<Int>,
    selectedSeason: Int,
    onSeasonSelected: (Int) -> Unit,
    episodes: List<XtreamEpisode>,
    firstEpisode: XtreamEpisode?,
    lazyListState: androidx.compose.foundation.lazy.LazyListState,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    onEpisodeClick: (XtreamEpisode) -> Unit,
    onFavoriteClick: (XtreamSeries) -> Unit,
    onFollowClick: (XtreamSeries) -> Unit,
    onAddToListClick: (XtreamSeries) -> Unit,
    onDownloadEpisode: (XtreamEpisode) -> Unit,
    onToggleWatched: () -> Unit,
) {
    LazyColumn(state = lazyListState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { HeroSection(metadataItem) }
        item {
            Column(
                Modifier.fillMaxWidth().verticalLayoutOffset((-110).dp)
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SeriesLogoHeader(series, false)
                MetadataRow(metadataItem)
                PrimaryPlaybackButton(
                    item = item,
                    nextEpisode = firstEpisode?.toOriginalEpisode(series.id),
                    selectedMediaSource = null,
                    isLoading = false,
                    onPlayRequested = { _, _ -> firstEpisode?.let(onEpisodeClick) },
                )
                SeriesActionButtons(
                    series, item, uriHandler, false, onFavoriteClick, onFollowClick, onAddToListClick,
                    onToggleWatched = onToggleWatched,
                )
                XtreamSeasonAndEpisodes(
                    series, seasons, selectedSeason, onSeasonSelected, episodes,
                    firstEpisode, onEpisodeClick, onDownloadEpisode,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.SeriesLogoHeader(series: XtreamSeries, isLandscape: Boolean) {
    if (series.images.logo != null) {
        AsyncImage(
            imageUrl = series.images.logo.toString(),
            contentDescription = series.name,
            contrastShadow = true,
            targetWidth = if (isLandscape) 300.dp else 320.dp,
            targetHeight = if (isLandscape) 150.dp else 120.dp,
            modifier = Modifier.fillMaxWidth(0.8f).height(if (isLandscape) 150.dp else 120.dp)
                .align(if (isLandscape) Alignment.Start else Alignment.CenterHorizontally),
            contentScale = ContentScale.Fit,
            alignment = if (isLandscape) Alignment.CenterStart else Alignment.Center,
        )
    } else OutlinedBackdropTitle(
        text = series.name,
        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 32.sp),
        maxLines = 3,
        textAlign = if (isLandscape) TextAlign.Start else TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SeriesActionButtons(
    series: XtreamSeries,
    item: AfinityShow,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    isLandscape: Boolean,
    onFavoriteClick: (XtreamSeries) -> Unit,
    onFollowClick: (XtreamSeries) -> Unit,
    onAddToListClick: (XtreamSeries) -> Unit,
    modifier: Modifier = Modifier,
    onToggleWatched: () -> Unit,
) = ActionButtonsRow(
    item = item,
    isInWatchlist = item.liked,
    hasTrailer = item.trailer != null,
    downloadInfo = null,
    hasPlayableItems = item.canPlay,
    onPlayTrailer = { item.trailer?.let(uriHandler::openUri) },
    onToggleWatchlist = { onFollowClick(series) },
    onShufflePlay = {},
    onToggleFavorite = { onFavoriteClick(series) },
    onToggleWatched = onToggleWatched,
    onDownloadClick = {},
    onPauseDownload = {},
    onResumeDownload = {},
    onCancelDownload = {},
    canDownload = false,
    showTrailer = true,
    showShuffle = false,
    showWatched = true,
    showDownload = false,
    isLandscape = isLandscape,
    modifier = modifier,
)

@Composable
private fun SeriesInformation(item: AfinityShow, widthSizeClass: WindowWidthSizeClass) {
    BaseMediaDetailContent(
        item = item,
        specialFeatures = emptyList(),
        containingBoxSets = emptyList(),
        tmdbReviews = emptyList(),
        onSpecialFeatureClick = {},
        onBoxSetClick = {},
        onPersonClick = {},
        widthSizeClass = widthSizeClass,
        typeSpecificContent = {},
    )
}

@Composable
private fun XtreamSeasonAndEpisodes(
    series: XtreamSeries,
    seasons: List<Int>,
    selectedSeason: Int,
    onSeasonSelected: (Int) -> Unit,
    episodes: List<XtreamEpisode>,
    firstEpisode: XtreamEpisode?,
    onEpisodeClick: (XtreamEpisode) -> Unit,
    onDownloadEpisode: (XtreamEpisode) -> Unit,
) {
    val configuration = LocalConfiguration.current
    val widthSizeClass = when {
        configuration.screenWidthDp >= 840 -> WindowWidthSizeClass.Expanded
        configuration.screenWidthDp >= 600 -> WindowWidthSizeClass.Medium
        else -> WindowWidthSizeClass.Compact
    }
    if (seasons.isNotEmpty()) {
        val seasonModels = seasons.map { number ->
            series.toOriginalSeason(number, series.seasonEpisodeCounts[number] ?: 0)
        }
        OriginalSeriesDetailContent(
            item = series.toOriginalShowModel(seasons.size, series.seasonEpisodeCounts.values.sum()),
            seasons = seasonModels,
            nextEpisode = firstEpisode?.toOriginalEpisode(series.id),
            specialFeatures = emptyList(),
            containingBoxSets = emptyList(),
            onEpisodeClick = { original ->
                (episodes.firstOrNull { it.id == original.id } ?: firstEpisode?.takeIf { it.id == original.id })
                    ?.let(onEpisodeClick)
            },
            onSpecialFeatureClick = {},
            navController = null,
            onSeasonClick = { season -> onSeasonSelected(season.indexNumber) },
            widthSizeClass = widthSizeClass,
        )
    } else if (episodes.isNotEmpty()) {
        val season = series.toOriginalSeason(selectedSeason, episodes.size)
        val originalEpisodes = remember(episodes, series.id) { episodes.map { it.toOriginalEpisode(series.id) } }
        val episodesPagingFlow = remember(originalEpisodes) {
            flowOf(PagingData.from(originalEpisodes))
        }
        OriginalSeasonDetailContent(
            season = season,
            episodesPagingData = episodesPagingFlow,
            specialFeatures = emptyList(),
            containingBoxSets = emptyList(),
            onEpisodeClick = { original -> episodes.firstOrNull { it.id == original.id }?.let(onEpisodeClick) },
            onSpecialFeatureClick = {},
            navController = null,
            preferencesRepository = rememberPreferencesRepository(),
            widthSizeClass = widthSizeClass,
        )
    }
}

private fun XtreamSeries.toOriginalSeason(number: Int, count: Int) = AfinitySeason(
    id = UUID.nameUUIDFromBytes(("xtream:season:" + id + ":" + number).toByteArray()),
    name = "Season $number",
    seriesId = id,
    seriesName = name,
    originalTitle = null,
    overview = overview,
    sources = emptyList(),
    indexNumber = number,
    episodes = emptyList(),
    episodeCount = count,
    productionYear = releaseDate?.take(4)?.toIntOrNull(),
    premiereDate = null,
    people = buildList {
        castCredits.forEach { add(it.toOriginalPerson(PersonKind.ACTOR, "cast")) }
        directors.forEach { add(it.toOriginalPerson(PersonKind.DIRECTOR, "director")) }
        writers.forEach { add(it.toOriginalPerson(PersonKind.WRITER, "writer")) }
    },
    played = false,
    favorite = false,
    liked = false,
    canPlay = count > 0,
    canDownload = false,
    unplayedItemCount = count,
    images = AfinityImages(
        primary = seasonImages[number]?.toUri() ?: images.primary,
        showPrimary = images.primary,
        showBackdrop = images.backdrop,
        showLogo = images.logo,
    ),
    providerIds = providerIds,
    externalUrls = externalUrls,
)

private fun XtreamEpisode.toOriginalEpisode(seriesUuid: UUID) = AfinityEpisode(
    id = id,
    name = name,
    originalTitle = originalTitle,
    overview = overview,
    indexNumber = episodeNumber,
    indexNumberEnd = null,
    parentIndexNumber = seasonNumber,
    sources = sources,
    played = played,
    favorite = favorite,
    liked = liked,
    canPlay = canPlay,
    canDownload = canDownload,
    runtimeTicks = runtimeTicks,
    playbackPositionTicks = playbackPositionTicks,
    premiereDate = null,
    seriesName = seriesName,
    seriesId = seriesUuid,
    seriesLogo = null,
    seriesLogoBlurHash = null,
    seasonId = UUID.nameUUIDFromBytes(("xtream:season:" + seriesUuid + ":" + seasonNumber).toByteArray()),
    communityRating = null,
    people = emptyList(),
    images = images,
    chapters = chapters,
    trickplayInfo = null,
    providerIds = providerIds,
    externalUrls = externalUrls,
)

private fun XtreamSeries.toOriginalShowModel(seasonCount: Int, episodeCount: Int) = AfinityShow(
    id = id,
    name = name,
    originalTitle = originalTitle,
    overview = overview,
    sources = sources,
    seasons = emptyList(),
    played = played,
    favorite = favorite,
    liked = liked,
    canPlay = episodeCount > 0,
    canDownload = false,
    unplayedItemCount = unplayedItemCount,
    genres = genre?.split(",")?.map(String::trim)?.filter(String::isNotBlank).orEmpty(),
    people = emptyList(),
    runtimeTicks = runtimeTicks,
    communityRating = rating,
    officialRating = officialRating,
    status = status ?: "Ended",
    productionYear = releaseDate?.take(4)?.toIntOrNull(),
    premiereDate = releaseDate?.let { runCatching { LocalDate.parse(it.take(10)).atStartOfDay() }.getOrNull() },
    dateCreated = null,
    dateLastContentAdded = null,
    endDate = null,
    trailer = trailerUrl,
    tagline = tagline,
    seasonCount = seasonCount,
    episodeCount = episodeCount,
    images = images,
    chapters = chapters,
    providerIds = providerIds,
    externalUrls = externalUrls,
)

private fun com.streamls.helionplay.data.models.vod.XtreamCredit.toOriginalPerson(
    kind: PersonKind,
    namespace: String,
) = AfinityPerson(
    id = UUID.nameUUIDFromBytes(("tmdb:" + namespace + ":" + id).toByteArray()),
    name = name,
    type = kind,
    role = role,
    image = AfinityPersonImage(profileUrl?.toUri(), null),
)

@Composable
private fun EpisodeRow(episode: XtreamEpisode, onClick: () -> Unit, onDownload: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(), onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                imageUrl = (episode.images.thumb ?: episode.images.primary)?.toString(),
                contentDescription = episode.name, modifier = Modifier.width(128.dp).height(72.dp),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${episode.episodeNumber}. ${episode.name}", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (episode.overview.isNotBlank()) Text(
                    episode.overview, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDownload) { Icon(painterResource(R.drawable.ic_download), contentDescription = "Download") }
        }
    }
}
