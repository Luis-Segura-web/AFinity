package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "iptv_catalog_items",
    primaryKeys = ["accountId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccount::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("accountId"),
        Index(value = ["accountId", "normalizedTitle"]),
        Index(value = ["accountId", "itemType"]),
    ],
)
data class IptvCatalogItem(
    val accountId: String,
    val itemId: String,
    val itemType: String,
    val providerItemId: String,
    val title: String,
    val normalizedTitle: String,
    val originalTitle: String? = null,
    val normalizedOriginalTitle: String? = null,
    val imageUrl: String? = null,
    val categoryId: String? = null,
    val tmdbId: String? = null,
    val providerDateAdded: Long? = null,
    val providerOrder: Int = 0,
    val channelNumber: String? = null,
    val epgChannelId: String? = null,
    val catchupDays: Int = 0,
    val updatedAt: Long,
)

@Entity(
    tableName = "iptv_catalog_item_categories",
    primaryKeys = ["accountId", "itemId", "itemType", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccount::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("accountId"),
        Index(value = ["accountId", "itemType", "categoryId", "providerOrder"]),
    ],
)
data class IptvCatalogItemCategory(
    val accountId: String,
    val itemId: String,
    val itemType: String,
    val categoryId: String,
    val providerOrder: Int,
    val updatedAt: Long,
)

enum class IptvCatalogItemType { MOVIE, SERIES, CHANNEL, EPISODE }
