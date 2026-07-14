package com.makd.afinity.ui.xtream.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.makd.afinity.ui.player.PlayerScreen
import com.makd.afinity.ui.player.components.BufferingIndicator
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
    navController: NavController? = null,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: XtreamPlayerWrapperViewModel = hiltViewModel(),
) {
    val item by viewModel.item.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val liveStreamUrl by viewModel.liveStreamUrl.collectAsState()
    val livePlaybackInfo by viewModel.livePlaybackInfo.collectAsState()
    val streamError by viewModel.streamError.collectAsState()

    LaunchedEffect(isLiveChannel, channelId, movieId, episodeId) {
        if (isLiveChannel && channelId != null) {
            viewModel.loadLiveChannel(channelId, channelName ?: "Channel")
        } else if (movieId != null) {
            viewModel.loadMovie(movieId)
        } else if (episodeId != null && seriesId != null) {
            viewModel.loadEpisode(episodeId, seriesId)
        }
    }

    when {
        isLoading || (isLiveChannel && liveStreamUrl == null && streamError == null) -> {
            Box(
                modifier = modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    BufferingIndicator()
                }
            }
        }

        streamError != null -> {
            Box(
                modifier = modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = streamError ?: "Failed to load", color = Color.White)
            }
        }

        item != null -> {
            val mediaSourceId = item?.sources?.firstOrNull()?.id ?: ""
            PlayerScreen(
                item = item!!,
                mediaSourceId = mediaSourceId,
                isLiveChannel = isLiveChannel,
                liveStreamUrl = liveStreamUrl,
                livePlaybackInfo = livePlaybackInfo,
                isXtreamSource = true,
                navController = navController,
                onBackPressed = onBackPressed,
                modifier = modifier,
            )
        }

        else -> {
            Box(
                modifier = modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "Failed to load media", color = Color.White)
            }
        }
    }
}
