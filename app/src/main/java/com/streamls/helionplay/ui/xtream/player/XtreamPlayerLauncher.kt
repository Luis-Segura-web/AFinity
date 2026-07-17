package com.streamls.helionplay.ui.xtream.player

import android.content.Context
import android.content.Intent
import androidx.media3.common.util.UnstableApi
import com.streamls.helionplay.ui.player.PlayerActivity
import java.util.UUID
import timber.log.Timber

object XtreamPlayerLauncher {

    @UnstableApi
    fun launchDownload(context: Context, downloadId: String, profileId: String) {
        val intent =
            Intent(context, PlayerActivity::class.java).apply {
                putExtra("itemId", UUID.randomUUID().toString())
                putExtra("xtreamDownloadId", downloadId)
                putExtra("isXtreamSource", true)
                putExtra("iptvProfileId", profileId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        context.startActivity(intent)
    }

    @UnstableApi
    fun launchCatchup(
        context: Context, channelId: UUID, channelName: String, streamUrl: String, profileId: String,
    ) {
        val intent = Intent(context, PlayerActivity::class.java).apply {
            putExtra("itemId", channelId.toString())
            putExtra("xtreamCatchupUrl", streamUrl)
            putExtra("channelName", channelName)
            putExtra("isXtreamSource", true)
            putExtra("iptvProfileId", profileId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    @UnstableApi
    fun launchLiveChannel(context: Context, channelId: UUID, channelName: String, profileId: String = "") {
        Timber.d("XtreamPlayerLauncher: Launching live channel $channelName ($channelId)")

        val intent =
            Intent(context, PlayerActivity::class.java).apply {
                putExtra("itemId", channelId.toString())
                putExtra("isLiveChannel", true)
                putExtra("channelName", channelName)
                putExtra("isXtreamSource", true)
                putExtra("iptvProfileId", profileId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

        context.startActivity(intent)
    }

    @UnstableApi
    fun launchMovie(context: Context, movieId: UUID, profileId: String = "") {
        Timber.d("XtreamPlayerLauncher: Launching movie $movieId")

        val intent =
            Intent(context, PlayerActivity::class.java).apply {
                putExtra("itemId", movieId.toString())
                putExtra("isXtreamSource", true)
                putExtra("iptvProfileId", profileId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

        context.startActivity(intent)
    }

    @UnstableApi
    fun launchEpisode(context: Context, episodeId: UUID, seriesId: UUID, profileId: String = "") {
        Timber.d("XtreamPlayerLauncher: Launching episode $episodeId (series $seriesId)")

        val intent =
            Intent(context, PlayerActivity::class.java).apply {
                putExtra("itemId", episodeId.toString())
                putExtra("isXtreamSource", true)
                putExtra("iptvProfileId", profileId)
                putExtra("xtreamIsSeriesEpisode", true)
                putExtra("xtreamSeriesId", seriesId.toString())
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

        context.startActivity(intent)
    }
}
