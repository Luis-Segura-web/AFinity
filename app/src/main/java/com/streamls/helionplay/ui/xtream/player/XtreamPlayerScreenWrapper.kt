package com.streamls.helionplay.ui.xtream.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.streamls.helionplay.R
import com.streamls.helionplay.ui.livetv.LiveTvTab
import com.streamls.helionplay.ui.livetv.tabs.LiveTvGuideTab
import com.streamls.helionplay.ui.player.PlayerScreen
import com.streamls.helionplay.ui.player.components.BufferingIndicator
import com.streamls.helionplay.ui.xtream.livetv.XtreamLiveTvViewModel
import java.util.UUID

@androidx.media3.common.util.UnstableApi
@Composable
fun XtreamPlayerScreenWrapper(
    isLiveChannel: Boolean,
    channelId: UUID? = null,
    channelName: String? = null,
    movieId: UUID? = null,
    episodeId: UUID? = null,
    seriesId: UUID? = null,
    downloadId: String? = null,
    catchupUrl: String? = null,
    profileId: String,
    navController: NavController? = null,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: XtreamPlayerWrapperViewModel = hiltViewModel(),
    guideViewModel: XtreamLiveTvViewModel = hiltViewModel(),
) {
    val item by viewModel.item.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val liveStreamUrl by viewModel.liveStreamUrl.collectAsState()
    val livePlaybackInfo by viewModel.livePlaybackInfo.collectAsState()
    val streamError by viewModel.streamError.collectAsState()
    val startPositionMs by viewModel.startPositionMs.collectAsState()
    val guideState by guideViewModel.uiState.collectAsState()
    val isLivePlayback by viewModel.isLivePlayback.collectAsState()
    val hasEpisodeQueue by viewModel.hasEpisodeQueue.collectAsState()
    val episodeQueue by viewModel.episodeQueueState.collectAsState()
    val episodeIndex by viewModel.episodeIndexState.collectAsState()
    val hasPreviousEpisode by viewModel.hasPreviousEpisode.collectAsState()
    val hasNextEpisode by viewModel.hasNextEpisode.collectAsState()
    var showGuide by remember { mutableStateOf(false) }

    LaunchedEffect(isLiveChannel, channelId, movieId, episodeId, downloadId, catchupUrl) {
        when {
            downloadId != null -> viewModel.loadDownload(downloadId, profileId)
            catchupUrl != null && channelId != null -> viewModel.loadCatchup(channelId, channelName ?: "Channel", catchupUrl)
            isLiveChannel && channelId != null -> viewModel.loadLiveChannel(channelId, channelName ?: "Channel")
            movieId != null -> viewModel.loadMovie(movieId, profileId)
            episodeId != null && seriesId != null -> viewModel.loadEpisode(episodeId, seriesId, profileId)
        }
    }

    when {
        isLoading || (isLivePlayback && liveStreamUrl == null && streamError == null) ->
            Box(modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) { BufferingIndicator() }
        streamError != null -> Box(modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Text(streamError ?: "Failed to load", color = Color.White)
        }
        item != null -> PlayerScreen(
            item = item!!,
            mediaSourceId = item?.sources?.firstOrNull()?.id.orEmpty(),
            startPositionMs = startPositionMs,
            isLiveChannel = isLivePlayback,
            liveStreamUrl = liveStreamUrl,
            livePlaybackInfo = livePlaybackInfo,
            isXtreamSource = true,
            onPlaybackProgress = { position, duration, played -> viewModel.saveProgress(profileId, position, duration, played) },
            onNextLiveChannel = { viewModel.zapLiveChannel(1) },
            onPreviousLiveChannel = { viewModel.zapLiveChannel(-1) },
            onNextXtreamItem = { viewModel.playAdjacentEpisode(1) },
            onPreviousXtreamItem = { viewModel.playAdjacentEpisode(-1) },
            hasXtreamQueue = hasEpisodeQueue,
            hasNextXtreamItem = hasNextEpisode,
            hasPreviousXtreamItem = hasPreviousEpisode,
            xtreamQueue = episodeQueue,
            xtreamQueueIndex = episodeIndex,
            onJumpToXtreamItem = viewModel::playEpisode,
            onLiveGuideClick = {
                showGuide = true
                guideViewModel.selectTab(LiveTvTab.GUIDE)
            },
            navController = navController,
            onBackPressed = onBackPressed,
            modifier = modifier,
        )
        else -> Box(modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Text("Failed to load media", color = Color.White)
        }
    }

    if (showGuide && isLivePlayback) {
        BackHandler { showGuide = false }
        val screenWidth = LocalConfiguration.current.screenWidthDp
        val widthSizeClass = when {
            screenWidth < 600 -> WindowWidthSizeClass.Compact
            screenWidth < 840 -> WindowWidthSizeClass.Medium
            else -> WindowWidthSizeClass.Expanded
        }
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            LiveTvGuideTab(
                uiState = guideState,
                onChannelClick = { channel ->
                    showGuide = false
                    viewModel.loadLiveChannel(channel.id, channel.name)
                },
                onJumpToNow = guideViewModel::jumpToNow,
                onNavigateTime = guideViewModel::navigateEpgTime,
                modifier = Modifier.fillMaxSize().padding(top = 56.dp),
                widthSizeClass = widthSizeClass,
            )
            Text(
                text = stringResource(R.string.livetv_tab_guide),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
            )
            IconButton(
                onClick = { showGuide = false },
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(40.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.cd_back),
                )
            }
        }
    }
}
