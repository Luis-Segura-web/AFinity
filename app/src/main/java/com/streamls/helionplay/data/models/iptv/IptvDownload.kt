package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "iptv_downloads",
    foreignKeys = [
        ForeignKey(
            entity = IptvProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = IptvAccount::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("profileId"),
        Index("accountId"),
        Index(value = ["profileId", "itemId"], unique = true),
    ],
)
data class IptvDownload(
    @PrimaryKey val id: String,
    val profileId: String,
    val accountId: String,
    val itemId: String,
    val itemType: String,
    val providerItemId: String,
    val contentType: String,
    val categoryId: String? = null,
    val extension: String,
    val status: String,
    val localPath: String? = null,
    val downloadedBytes: Long = 0,
    val totalBytes: Long = 0,
    val failureCode: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

enum class IptvDownloadType { MOVIE, EPISODE }
enum class IptvDownloadStatus { QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED }
