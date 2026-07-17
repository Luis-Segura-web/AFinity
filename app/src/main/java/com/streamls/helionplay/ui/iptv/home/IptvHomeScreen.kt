package com.streamls.helionplay.ui.iptv.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.ui.components.HeroCarousel
import com.streamls.helionplay.ui.components.MediaRowSection
import com.streamls.helionplay.ui.components.AfinityTopAppBar
import com.streamls.helionplay.ui.utils.rememberTopBarOpacity
import com.streamls.helionplay.ui.utils.StatusBarAppearance
import com.streamls.helionplay.R
import kotlinx.coroutines.launch

@Composable
fun IptvHomeScreen(
    profileId: String,
    onItemClick: (AfinityItem) -> Unit,
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onMenuClick: (() -> Unit)? = null,
    viewModel: IptvHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isFetchingRandom by viewModel.isFetchingRandomItem.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val noRandomMessage = androidx.compose.ui.res.stringResource(R.string.random_item_none)
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val containerSize = windowInfo.containerSize
    val heroHeight = remember(containerSize, density) {
        with(density) {
            val height = containerSize.height.toDp()
            val landscape = containerSize.width > containerSize.height
            (height * if (landscape) 0.9f else 0.5f).coerceAtMost(520.dp)
        }
    }
    val showScrollToTop by remember {
        derivedStateOf { lazyListState.firstVisibleItemIndex > 3 }
    }
    val topBarOpacity by rememberTopBarOpacity(lazyListState)
    val hasHero = state.heroItems.isNotEmpty()
    val lightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
    StatusBarAppearance(
        useDarkIcons = lightTheme && (!hasHero || topBarOpacity >= 0.65f),
    )
    LaunchedEffect(profileId) { viewModel.setProfile(profileId) }
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.error != null && state.movies.isEmpty() && state.series.isEmpty() ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
        else -> Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = if (hasHero) 0.dp else
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp,
                    bottom = 24.dp,
                ),
            ) {
            if (state.heroItems.isNotEmpty()) {
                item(key = "home_hero") {
                    HeroCarousel(
                        items = state.heroItems,
                        height = heroHeight,
                        onWatchNowClick = onItemClick,
                        onPlayTrailerClick = {},
                        onMoreInformationClick = onItemClick,
                    )
                }
            }
            if (state.continueWatching.isNotEmpty()) item(key = "home_continue") {
                MediaRowSection(
                    title = "Continue watching", items = state.continueWatching,
                    onItemClick = onItemClick, cardWidth = 132.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            if (state.followedSeries.isNotEmpty()) item(key = "home_followed") {
                MediaRowSection(
                    title = "Followed series", items = state.followedSeries,
                    onItemClick = onItemClick, cardWidth = 132.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            if (state.favorites.isNotEmpty()) item(key = "home_favorites") {
                MediaRowSection(
                    title = "Favorites", items = state.favorites,
                    onItemClick = onItemClick, cardWidth = 132.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            if (state.recommendations.isNotEmpty()) item(key = "home_recommendations") {
                MediaRowSection(
                    title = "Recommended for you", items = state.recommendations,
                    onItemClick = onItemClick, cardWidth = 132.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
                item(key = "home_movies") {
                MediaRowSection(
                    title = "Recently added movies",
                    items = state.movies,
                    onItemClick = onItemClick,
                    cardWidth = 132.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            item(key = "home_series") {
                MediaRowSection(
                    title = "Recently added series",
                    items = state.series,
                    onItemClick = onItemClick,
                    cardWidth = 132.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
                }
            }
            AfinityTopAppBar(
                title = {
                    Box(
                        modifier = Modifier.size(42.dp).background(
                            Color.Black.copy(alpha = 0.3f), CircleShape,
                        ).clip(CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_monochrome),
                            contentDescription = "HeliONPlay",
                            modifier = Modifier.fillMaxSize(),
                            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary),
                            contentScale = ContentScale.Fit,
                        )
                    }
                },
                onSearchClick = onSearchClick,
                onMenuClick = onMenuClick,
                onRandomClick = {
                    scope.launch {
                        val item = viewModel.getRandomUnwatchedItem()
                        if (item != null) onItemClick(item)
                        else snackbarHostState.showSnackbar(noRandomMessage)
                    }
                },
                onProfileClick = onProfileClick,
                backgroundOpacity = { if (hasHero) topBarOpacity else 1f },
                isFetchingRandom = isFetchingRandom,
            )
            AnimatedVisibility(
                visible = showScrollToTop,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) {
                FloatingActionButton(
                    onClick = { scope.launch { lazyListState.animateScrollToItem(0) } },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_up),
                        contentDescription = androidx.compose.ui.res.stringResource(R.string.cd_scroll_to_top),
                    )
                }
            }
            SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
        }
    }
}
