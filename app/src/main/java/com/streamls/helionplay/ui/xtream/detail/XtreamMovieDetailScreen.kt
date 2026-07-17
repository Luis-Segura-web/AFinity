package com.streamls.helionplay.ui.xtream.detail

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.R
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.models.iptv.IptvDownload
import com.streamls.helionplay.data.models.media.AfinityMovie
import com.streamls.helionplay.data.models.media.AfinityPerson
import com.streamls.helionplay.data.models.media.AfinityPersonImage
import androidx.core.net.toUri
import org.jellyfin.sdk.model.api.PersonKind
import com.streamls.helionplay.ui.item.components.shared.ActionButtonsRow
import com.streamls.helionplay.ui.item.components.shared.BaseMediaDetailContent
import com.streamls.helionplay.ui.item.components.shared.HeroSection
import com.streamls.helionplay.ui.item.components.shared.LandscapeBackdrop
import com.streamls.helionplay.ui.item.components.shared.MetadataRow
import com.streamls.helionplay.ui.item.components.shared.PrimaryPlaybackButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import java.time.LocalDate
import com.streamls.helionplay.data.repository.vod.XtreamVodRepository
import com.streamls.helionplay.data.repository.iptv.IptvProfileLibraryRepository
import com.streamls.helionplay.data.repository.iptv.IptvDownloadRepository
import com.streamls.helionplay.ui.xtream.toDownloadInfo
import com.streamls.helionplay.ui.components.AsyncImage
import com.streamls.helionplay.ui.components.AfinityTopAppBar
import com.streamls.helionplay.ui.components.OutlinedBackdropTitle
import com.streamls.helionplay.ui.utils.rememberTopBarOpacity
import com.streamls.helionplay.ui.utils.StatusBarAppearance
import com.streamls.helionplay.ui.utils.verticalLayoutOffset
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

data class XtreamMovieDetailState(
    val movie: XtreamMovie? = null,
    val download: IptvDownload? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class XtreamMovieDetailViewModel @Inject constructor(
    private val repository: XtreamVodRepository,
    private val profileLibrary: IptvProfileLibraryRepository,
    private val downloadRepository: IptvDownloadRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(XtreamMovieDetailState())
    val state = _state.asStateFlow()
    private var profileId: String? = null
    private var downloadJob: Job? = null

    fun load(movieId: UUID, profileId: String, language: String) {
        this.profileId = profileId
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            downloadRepository.observeDownloads(profileId).collect { downloads ->
                _state.update { current ->
                    current.copy(download = downloads.firstOrNull { it.itemId == movieId.toString() })
                }
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val movie = repository.getMovieDetails(movieId, language) ?: return@runCatching null
                val stored = profileLibrary.getItem(profileId, movieId.toString())
                if (stored == null) movie else movie.copy(
                    favorite = stored.favorite,
                    liked = stored.followed,
                    played = stored.played,
                    playbackPositionTicks = stored.positionMs * 10_000L,
                    runtimeTicks = if (stored.durationMs > 0) stored.durationMs * 10_000L else movie.runtimeTicks,
                )
            }
                .onSuccess { movie ->
                    _state.update { it.copy(movie = movie, isLoading = false, error = if (movie == null) "Movie not found" else null) }
                }.onFailure { error ->
                    _state.update { it.copy(isLoading = false, error = error.message ?: "Unable to load movie") }
                }
        }
    }

    fun toggleFavorite() {
        val profile = profileId ?: return
        val movie = _state.value.movie ?: return
        viewModelScope.launch {
            val value = profileLibrary.toggleFavorite(profile, movie)
            _state.update { it.copy(movie = it.movie?.copy(favorite = value)) }
        }
    }

    fun toggleFollowed() {
        val profile = profileId ?: return
        val movie = _state.value.movie ?: return
        viewModelScope.launch {
            val value = profileLibrary.toggleFollowed(profile, movie)
            _state.update { it.copy(movie = it.movie?.copy(liked = value)) }
        }
    }

    fun togglePlayed() {
        val profile = profileId ?: return
        val movie = _state.value.movie ?: return
        viewModelScope.launch {
            val value = profileLibrary.togglePlayed(profile, movie)
            _state.update { it.copy(movie = it.movie?.copy(played = value, playbackPositionTicks = 0L)) }
        }
    }

    fun pauseDownload() = _state.value.download?.let { viewModelScope.launch { downloadRepository.pause(it) } }
    fun resumeDownload() = _state.value.download?.let { viewModelScope.launch { downloadRepository.resume(it) } }
    fun cancelDownload() = _state.value.download?.let { viewModelScope.launch { downloadRepository.remove(it) } }
}

@Composable
fun XtreamMovieDetailScreen(
    movieId: UUID,
    profileId: String,
    metadataLanguage: String,
    onBackClick: () -> Unit,
    onPlayClick: (XtreamMovie) -> Unit,
    onFavoriteClick: (XtreamMovie) -> Unit,
    onAddToListClick: (XtreamMovie) -> Unit,
    onDownloadClick: (XtreamMovie) -> Unit,
    viewModel: XtreamMovieDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(movieId, profileId, metadataLanguage) { viewModel.load(movieId, profileId, metadataLanguage) }
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.movie == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(state.error ?: "Movie not found", color = MaterialTheme.colorScheme.error)
        }
        else -> OriginalMovieDetailContent(
            state.movie!!,
            onBackClick,
            onPlayClick,
            { viewModel.toggleFavorite() },
            { viewModel.toggleFollowed() },
            onDownloadClick,
            state.download,
            viewModel::togglePlayed,
            viewModel::pauseDownload,
            viewModel::resumeDownload,
            viewModel::cancelDownload,
        )
    }
}

@Composable
private fun OriginalMovieDetailContent(
    movie: XtreamMovie,
    onBackClick: () -> Unit,
    onPlayClick: (XtreamMovie) -> Unit,
    onFavoriteClick: (XtreamMovie) -> Unit,
    onAddToListClick: (XtreamMovie) -> Unit,
    onDownloadClick: (XtreamMovie) -> Unit,
    download: IptvDownload?,
    onToggleWatched: () -> Unit,
    onPauseDownload: () -> Unit,
    onResumeDownload: () -> Unit,
    onCancelDownload: () -> Unit,
) {
    val item = movie.toOriginalMovieModel()
    val uriHandler = LocalUriHandler.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val lazyListState = rememberLazyListState()
    val topBarOpacity by rememberTopBarOpacity(lazyListState)
    StatusBarAppearance(
        useDarkIcons = MaterialTheme.colorScheme.background.luminance() > 0.5f &&
            topBarOpacity >= 0.65f,
    )
    Box(Modifier.fillMaxSize()) {
        if (isLandscape) {
            LandscapeMovieDetailContent(
                movie = movie,
                item = item,
                uriHandler = uriHandler,
                lazyListState = lazyListState,
                onPlayClick = onPlayClick,
                onFavoriteClick = onFavoriteClick,
                onAddToListClick = onAddToListClick,
                onDownloadClick = onDownloadClick,
                download = download,
                onToggleWatched = onToggleWatched,
                onPauseDownload = onPauseDownload,
                onResumeDownload = onResumeDownload,
                onCancelDownload = onCancelDownload,
            )
        } else LazyColumn(state = lazyListState, modifier = Modifier.fillMaxSize()) {
            item { HeroSection(item) }
            item {
                Column(
                    Modifier.fillMaxWidth().verticalLayoutOffset((-110).dp)
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (movie.images.logo != null) {
                        AsyncImage(
                            imageUrl = movie.images.logo.toString(), contentDescription = movie.name,
                            contrastShadow = true,
                            targetWidth = 320.dp, targetHeight = 120.dp,
                            modifier = Modifier.fillMaxWidth(0.8f).height(120.dp).align(Alignment.CenterHorizontally),
                            contentScale = ContentScale.Fit, alignment = Alignment.Center,
                        )
                    } else OutlinedBackdropTitle(
                        text = movie.name,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 32.sp),
                        maxLines = 3,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MetadataRow(item)
                    PrimaryPlaybackButton(
                        item = item, nextEpisode = null, selectedMediaSource = null, isLoading = false,
                        onPlayRequested = { _, _ -> onPlayClick(movie) },
                    )
                    ActionButtonsRow(
                        item = item, isInWatchlist = item.liked, hasTrailer = movie.trailerUrl != null, downloadInfo = download?.toDownloadInfo(movie),
                        onPlayTrailer = { movie.trailerUrl?.let(uriHandler::openUri) }, onToggleWatchlist = { onAddToListClick(movie) }, onShufflePlay = {},
                        onToggleFavorite = { onFavoriteClick(movie) }, onToggleWatched = onToggleWatched,
                        onDownloadClick = { onDownloadClick(movie) }, onPauseDownload = onPauseDownload, onResumeDownload = onResumeDownload,
                        onCancelDownload = onCancelDownload, canDownload = movie.canDownload,
                        showTrailer = true,
                        showWatched = true,
                        showDownload = movie.canDownload,
                    )
                    BaseMediaDetailContent(
                        item = item, specialFeatures = emptyList(), containingBoxSets = emptyList(),
                        tmdbReviews = emptyList(), onSpecialFeatureClick = {}, onBoxSetClick = {},
                        onPersonClick = {}, widthSizeClass = WindowWidthSizeClass.Compact, typeSpecificContent = {},
                    )
                }
            }
        }
        AfinityTopAppBar(
            title = {},
            onHomeClick = onBackClick,
            backgroundOpacity = { topBarOpacity },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun LandscapeMovieDetailContent(
    movie: XtreamMovie,
    item: AfinityMovie,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    lazyListState: androidx.compose.foundation.lazy.LazyListState,
    onPlayClick: (XtreamMovie) -> Unit,
    onFavoriteClick: (XtreamMovie) -> Unit,
    onAddToListClick: (XtreamMovie) -> Unit,
    onDownloadClick: (XtreamMovie) -> Unit,
    download: IptvDownload?,
    onToggleWatched: () -> Unit,
    onPauseDownload: () -> Unit,
    onResumeDownload: () -> Unit,
    onCancelDownload: () -> Unit,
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
            LandscapeBackdrop(item = item, modifier = Modifier.fillMaxSize())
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
                        if (movie.images.logo != null) {
                            AsyncImage(
                                imageUrl = movie.images.logo.toString(),
                                contentDescription = movie.name,
                                contrastShadow = true,
                                targetWidth = 300.dp,
                                targetHeight = 150.dp,
                                modifier = Modifier.fillMaxWidth(0.8f).height(150.dp).align(Alignment.Start),
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart,
                            )
                        } else OutlinedBackdropTitle(
                            text = movie.name,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 32.sp),
                            maxLines = 3,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MetadataRow(item)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.widthIn(max = 200.dp)) {
                                PrimaryPlaybackButton(
                                    item = item,
                                    nextEpisode = null,
                                    selectedMediaSource = null,
                                    isLoading = false,
                                    onPlayRequested = { _, _ -> onPlayClick(movie) },
                                )
                            }
                            ActionButtonsRow(
                                item = item,
                                isInWatchlist = item.liked,
                                hasTrailer = movie.trailerUrl != null,
                                downloadInfo = download?.toDownloadInfo(movie),
                                onPlayTrailer = { movie.trailerUrl?.let(uriHandler::openUri) },
                                onToggleWatchlist = { onAddToListClick(movie) },
                                onShufflePlay = {},
                                onToggleFavorite = { onFavoriteClick(movie) },
                                onToggleWatched = onToggleWatched,
                                onDownloadClick = { onDownloadClick(movie) },
                                onPauseDownload = onPauseDownload,
                                onResumeDownload = onResumeDownload,
                                onCancelDownload = onCancelDownload,
                                canDownload = movie.canDownload,
                                showTrailer = true,
                                showWatched = true,
                                showDownload = movie.canDownload,
                                isLandscape = true,
                                modifier = Modifier.weight(2f),
                            )
                        }
                        BaseMediaDetailContent(
                            item = item,
                            specialFeatures = emptyList(),
                            containingBoxSets = emptyList(),
                            tmdbReviews = emptyList(),
                            onSpecialFeatureClick = {},
                            onBoxSetClick = {},
                            onPersonClick = {},
                            widthSizeClass = WindowWidthSizeClass.Expanded,
                            typeSpecificContent = {},
                        )
                    }
                }
            }
        }
    }
}

private fun XtreamMovie.toOriginalMovieModel() = AfinityMovie(
    id = id, name = name, originalTitle = originalTitle, overview = overview, sources = sources,
    played = played, favorite = favorite, liked = liked, canPlay = canPlay, canDownload = canDownload,
    runtimeTicks = runtimeTicks, playbackPositionTicks = playbackPositionTicks,
    premiereDate = releaseDate?.let { runCatching { LocalDate.parse(it.take(10)).atStartOfDay() }.getOrNull() },
    dateCreated = null, people = buildList {
        cast.forEach { credit -> add(credit.toOriginalPerson(PersonKind.ACTOR, "cast")) }
        directors.forEach { credit -> add(credit.toOriginalPerson(PersonKind.DIRECTOR, "director")) }
        writers.forEach { credit -> add(credit.toOriginalPerson(PersonKind.WRITER, "writer")) }
    },
    genres = genre?.split(",")?.map(String::trim)?.filter(String::isNotBlank).orEmpty(),
    communityRating = rating, officialRating = officialRating, criticRating = null, status = status ?: "Released",
    productionYear = releaseDate?.take(4)?.toIntOrNull(), endDate = null, trailer = trailerUrl, tagline = tagline,
    images = images, chapters = chapters, trickplayInfo = null, providerIds = providerIds, externalUrls = externalUrls,
)

private fun com.streamls.helionplay.data.models.vod.XtreamCredit.toOriginalPerson(
    kind: PersonKind, namespace: String,
) = AfinityPerson(
    id = UUID.nameUUIDFromBytes(("tmdb:" + namespace + ":" + id.toString()).toByteArray()),
    name = name, type = kind, role = role,
    image = AfinityPersonImage(profileUrl?.toUri(), null),
)

@Composable
private fun MovieDetailContent(
    movie: XtreamMovie,
    onBackClick: () -> Unit,
    onPlayClick: (XtreamMovie) -> Unit,
    onFavoriteClick: (XtreamMovie) -> Unit,
    onAddToListClick: (XtreamMovie) -> Unit,
    onDownloadClick: (XtreamMovie) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Box(Modifier.fillMaxWidth().height(440.dp)) {
                    AsyncImage(
                        imageUrl = (movie.images.backdrop ?: movie.images.primary)?.toString(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.99f }.drawWithCache {
                            val fade = Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height * 0.65f, endY = size.height)
                            onDrawWithContent { drawContent(); drawRect(fade, blendMode = BlendMode.DstIn) }
                        },
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                    )
                }
            }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (movie.images.logo != null) {
                        AsyncImage(
                            imageUrl = movie.images.logo.toString(), contentDescription = movie.name,
                            contrastShadow = true,
                            modifier = Modifier.fillMaxWidth(0.62f).height(88.dp), contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                        )
                    } else OutlinedBackdropTitle(
                        text = movie.name,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Start,
                        maxLines = 2,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        movie.releaseDate?.take(4)?.let { Text(it) }
                        movie.rating?.let { Text("★ %.1f".format(it)) }
                        movie.genre?.takeIf { it.isNotBlank() }?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    Button(onClick = { onPlayClick(movie) }) {
                        Icon(painterResource(R.drawable.ic_player_play_filled), null)
                        Spacer(Modifier.width(8.dp)); Text("Play")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DetailAction(R.drawable.ic_favorite, "Favorite") { onFavoriteClick(movie) }
                        DetailAction(R.drawable.ic_bookmarks, "Watchlist") { onAddToListClick(movie) }
                        if (movie.canDownload) DetailAction(R.drawable.ic_download, "Download") { onDownloadClick(movie) }
                    }
                    if (movie.overview.isNotBlank()) Text(movie.overview, style = MaterialTheme.typography.bodyLarge)
                    movie.originalTitle?.takeIf { it != movie.name }?.let {
                        Text("Original title: $it", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        FilledTonalIconButton(onClick = onBackClick, modifier = Modifier.statusBarsPadding().padding(16.dp).align(Alignment.TopStart)) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = "Back")
        }
    }
}

@Composable
private fun DetailAction(icon: Int, label: String, action: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(onClick = action) { Icon(painterResource(icon), contentDescription = label) }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
