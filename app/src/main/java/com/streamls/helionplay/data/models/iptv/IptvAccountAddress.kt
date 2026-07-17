package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "iptv_account_addresses",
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
            Index(value = ["accountId", "normalizedUrl"], unique = true),
        ],
)
@Serializable
data class IptvAccountAddress(
    @PrimaryKey val id: String,
    val accountId: String,
    val url: String,
    val normalizedUrl: String,
    val priority: Int,
    val allowInsecure: Boolean,
    val enabled: Boolean,
    val lastSuccessfulAt: Long? = null,
)
