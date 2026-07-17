package com.streamls.helionplay.data.database.entities

import androidx.room.Entity
import com.streamls.helionplay.data.models.mdblist.MdbListRating
import com.streamls.helionplay.data.models.mdblist.MdbListRatingBadges
import com.streamls.helionplay.data.models.tmdb.TmdbReview
import java.util.UUID

@Entity(
    tableName = "item_metadata_cache",
    primaryKeys = ["itemId", "serverId", "userId"],
)
data class ItemMetadataCacheEntity(
    val itemId: UUID,
    val serverId: String,
    val userId: String,
    val tmdbReviews: List<TmdbReview> = emptyList(),
    val mdbRatings: List<MdbListRating> = emptyList(),
    val mdbRatingBadges: MdbListRatingBadges = MdbListRatingBadges(),
    val omdbAwards: String? = null,
    val lastUpdated: Long = System.currentTimeMillis(),
)
