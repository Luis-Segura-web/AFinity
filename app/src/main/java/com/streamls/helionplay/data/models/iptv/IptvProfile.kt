package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "iptv_profiles",
    foreignKeys =
        [
            ForeignKey(
                entity = IptvAccount::class,
                parentColumns = ["id"],
                childColumns = ["accountId"],
                onDelete = ForeignKey.CASCADE,
            )
        ],
    indices =
        [
            Index(value = ["accountId"]),
            Index(value = ["accountId", "name"], unique = true),
        ],
)
@Serializable
data class IptvProfile(
    @PrimaryKey val id: String,
    val accountId: String,
    val name: String,
    val avatarKey: String,
    val type: String,
    val pinHash: String? = null,
    val metadataLanguage: String,
    val createdAt: Long,
    val updatedAt: Long,
)
