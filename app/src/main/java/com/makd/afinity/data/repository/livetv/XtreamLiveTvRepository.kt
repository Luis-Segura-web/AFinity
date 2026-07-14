package com.makd.afinity.data.repository.livetv

import com.makd.afinity.data.models.livetv.AfinityChannel
import com.makd.afinity.data.models.livetv.AfinityProgram
import com.makd.afinity.data.models.livetv.LiveTvPlaybackInfo
import java.util.UUID

interface XtreamLiveTvRepository {

    suspend fun hasActiveServer(): Boolean

    suspend fun getChannels(categoryId: String? = null): List<AfinityChannel>

    suspend fun getChannel(channelId: UUID): AfinityChannel?

    suspend fun getPrograms(channelId: UUID, limit: Int = 50): List<AfinityProgram>

    suspend fun getChannelPlaybackInfo(channelId: UUID): LiveTvPlaybackInfo?
}
