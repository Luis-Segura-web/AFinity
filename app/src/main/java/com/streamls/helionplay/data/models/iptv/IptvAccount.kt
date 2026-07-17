package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "iptv_accounts",
    indices = [Index(value = ["identityHash"], unique = true)],
)
@Serializable
data class IptvAccount(
    @PrimaryKey val id: String,
    val name: String,
    val provider: String,
    val identityHash: String,
    val username: String,
    val subscriptionStatus: String? = null,
    val expirationEpochSeconds: Long? = null,
    val isTrial: Boolean? = null,
    val activeConnections: Int? = null,
    val maxConnections: Int? = null,
    val allowedOutputFormats: String? = null,
    val lastValidatedAt: Long? = null,
    val expirationNotificationsEnabled: Boolean? = true,
    val expirationNotificationDays: String? = "7,3,1",
    @ColumnInfo(defaultValue = "0") val xmltvEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "0") val epgOffsetMinutes: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
)
