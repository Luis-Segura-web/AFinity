package com.streamls.helionplay.data.repository.livetv

import com.streamls.helionplay.data.models.livetv.AfinityChannel
import com.streamls.helionplay.data.models.livetv.AfinityProgram
import com.streamls.helionplay.data.models.livetv.LiveTvPlaybackInfo
import java.util.UUID

data class XtreamLiveCategory(val id: String, val name: String)

interface XtreamLiveTvRepository {

    suspend fun hasActiveServer(): Boolean

    suspend fun getCategories(): List<XtreamLiveCategory>
    suspend fun fetchCategories(): List<XtreamLiveCategory>

    suspend fun getChannels(categoryId: String? = null): List<AfinityChannel>
    suspend fun fetchChannels(categoryId: String? = null): List<AfinityChannel>

    suspend fun getChannel(channelId: UUID): AfinityChannel?

    suspend fun getPrograms(channelId: UUID, limit: Int = 50): List<AfinityProgram>

    suspend fun synchronizePrograms(channels: List<AfinityChannel>, limit: Int = 100): Int

    suspend fun getChannelPlaybackInfo(channelId: UUID): LiveTvPlaybackInfo?

    suspend fun getCatchupPlaybackInfo(channelId: UUID, program: AfinityProgram): LiveTvPlaybackInfo?
}
