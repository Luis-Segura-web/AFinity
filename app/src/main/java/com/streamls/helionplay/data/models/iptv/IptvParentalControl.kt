package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import kotlinx.serialization.Serializable

@Entity(
    tableName = "iptv_parental_settings",
    primaryKeys = ["profileId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
@Serializable
data class IptvParentalSettings(
    val profileId: String,
    val liveTvAllowed: Boolean = false,
    val downloadsAllowed: Boolean = false,
    val scheduleEnabled: Boolean = false,
    val updatedAt: Long,
)

@Entity(
    tableName = "iptv_parental_categories",
    primaryKeys = ["profileId", "contentType", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("profileId")],
)
@Serializable
data class IptvParentalCategory(
    val profileId: String,
    val contentType: String,
    val categoryId: String,
)

@Entity(
    tableName = "iptv_parental_schedules",
    primaryKeys = ["profileId", "dayOfWeek", "startMinute", "endMinute"],
    foreignKeys = [
        ForeignKey(
            entity = IptvProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("profileId")],
)
@Serializable
data class IptvParentalSchedule(
    val profileId: String,
    val dayOfWeek: Int,
    val startMinute: Int,
    val endMinute: Int,
)
