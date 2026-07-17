package com.streamls.helionplay.data.repository.segments

import com.streamls.helionplay.data.models.media.AfinitySegment
import java.util.UUID

interface SegmentsRepository {
    suspend fun getSegments(itemId: UUID): List<AfinitySegment>
}
