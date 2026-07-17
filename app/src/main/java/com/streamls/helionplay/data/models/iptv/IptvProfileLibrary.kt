package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import kotlinx.serialization.Serializable

@Entity(
    tableName = "iptv_profile_items",
    primaryKeys = ["profileId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("profileId"),
        Index(value = ["profileId", "favorite"]),
        Index(value = ["profileId", "lastPlayedAt"]),
    ],
)
@Serializable
data class IptvProfileItem(
    val profileId: String,
    val itemId: String,
    val itemType: String,
    val title: String,
    val imageUrl: String? = null,
    val favorite: Boolean = false,
    val followed: Boolean = false,
    val played: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val lastPlayedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "iptv_custom_lists",
    foreignKeys = [
        ForeignKey(
            entity = IptvProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("profileId"), Index(value = ["profileId", "name"], unique = true)],
)
@Serializable
data class IptvCustomList(
    @androidx.room.PrimaryKey val id: String,
    val profileId: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "iptv_custom_list_items",
    primaryKeys = ["listId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvCustomList::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("listId")],
)
@Serializable
data class IptvCustomListItem(
    val listId: String,
    val itemId: String,
    val itemType: String,
    val title: String,
    val imageUrl: String? = null,
    val addedAt: Long,
)
