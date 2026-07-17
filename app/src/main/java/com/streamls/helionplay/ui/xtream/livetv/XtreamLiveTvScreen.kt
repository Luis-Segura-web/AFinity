@file:androidx.media3.common.util.UnstableApi

package com.streamls.helionplay.ui.xtream.livetv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streamls.helionplay.R
import com.streamls.helionplay.data.models.livetv.AfinityChannel
import com.streamls.helionplay.data.models.livetv.LiveTvPlaybackInfo
import com.streamls.helionplay.ui.components.AfinityTopAppBar
import com.streamls.helionplay.ui.components.FullScreenEmpty
import com.streamls.helionplay.ui.components.FullScreenLoading
import com.streamls.helionplay.ui.livetv.LiveTvTab
import com.streamls.helionplay.ui.livetv.tabs.LiveTvChannelsTab
import com.streamls.helionplay.ui.livetv.tabs.LiveTvGuideTab
import com.streamls.helionplay.ui.livetv.tabs.LiveTvHomeTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XtreamLiveTvScreen(
    onChannelClick: (AfinityChannel) -> Unit,
    onCatchupClick: (AfinityChannel, LiveTvPlaybackInfo) -> Unit = { _, _ -> },
    onFavoriteClick: (AfinityChannel) -> Unit = {},
    onAddToList: (AfinityChannel) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onMenuClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: XtreamLiveTvViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedLetter by viewModel.selectedLetter.collectAsStateWithLifecycle()
    val initialPage = when (state.selectedTab) {
        LiveTvTab.GUIDE -> 1
        LiveTvTab.CHANNELS -> 2
        LiveTvTab.HOME -> 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val width = LocalConfiguration.current.screenWidthDp
    val widthSizeClass = when {
        width < 600 -> WindowWidthSizeClass.Compact
        width < 840 -> WindowWidthSizeClass.Medium
        else -> WindowWidthSizeClass.Expanded
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            viewModel.setScreenVisibility(event == Lifecycle.Event.ON_RESUME)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); viewModel.setScreenVisibility(false) }
    }
    LaunchedEffect(pagerState.currentPage) {
        viewModel.selectTab(when (pagerState.currentPage) { 1 -> LiveTvTab.GUIDE; 2 -> LiveTvTab.CHANNELS; else -> LiveTvTab.HOME })
    }

    Scaffold(
        topBar = { AfinityTopAppBar(
            title = { Text("Live TV", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground) },
            onMenuClick = onMenuClick,
            onSearchClick = onSearchClick,
            onProfileClick = onProfileClick,
            backgroundOpacity = { 1f },
        ) },
        modifier = modifier,
    ) { padding ->
        when {
            state.isLoading -> FullScreenLoading(Modifier.padding(padding))
            !state.hasLiveTvAccess -> FullScreenEmpty(
                message = "No hay una cuenta Xtream activa.",
                modifier = Modifier.padding(padding),
                title = "Live TV no disponible",
                icon = painterResource(R.drawable.ic_live_tv_nav),
            )
            state.channels.isEmpty() -> FullScreenEmpty(
                message = state.error ?: "El proveedor no devolvió canales.",
                modifier = Modifier.padding(padding),
                title = "No se encontraron canales",
                icon = painterResource(R.drawable.ic_live_tv_nav),
            )
            else -> Column(Modifier.fillMaxSize().padding(padding)) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { LiveTvNavigationChip(pagerState.currentPage == 0, "Programas", R.drawable.ic_tv_prog) { scope.launch { pagerState.animateScrollToPage(0) } } }
                    item { LiveTvNavigationChip(pagerState.currentPage == 1, "Guía", R.drawable.ic_epg) { scope.launch { pagerState.animateScrollToPage(1) } } }
                    item { LiveTvNavigationChip(pagerState.currentPage == 2, "Canales", R.drawable.ic_channels) { scope.launch { pagerState.animateScrollToPage(2) } } }
                }
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), userScrollEnabled = pagerState.currentPage != 1) { page ->
                    when (page) {
                        0 -> LiveTvHomeTab(state, { onChannelClick(it.channel) }, widthSizeClass = widthSizeClass)
                        1 -> LiveTvGuideTab(state, onChannelClick, viewModel::jumpToNow, viewModel::navigateEpgTime, widthSizeClass = widthSizeClass)
                        else -> LiveTvChannelsTab(state, onChannelClick, onFavoriteClick, selectedLetter, viewModel::onLetterSelected, viewModel::clearLetterFilter)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTvNavigationChip(selected: Boolean, label: String, icon: Int, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)) },
        leadingIcon = { Icon(painterResource(icon), null, Modifier.size(18.dp)) },
        shape = CircleShape,
        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = .3f), selectedBorderColor = Color.Transparent),
        colors = FilterChipDefaults.filterChipColors(containerColor = Color.Transparent, selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer),
    )
}
