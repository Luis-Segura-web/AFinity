package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "iptv_catalog_categories",
    primaryKeys = ["accountId", "contentType", "categoryId"],
    foreignKeys = [ForeignKey(
        entity = IptvAccount::class,
        parentColumns = ["id"], childColumns = ["accountId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("accountId"), Index(value = ["accountId", "contentType", "providerOrder"])],
)
data class IptvCatalogCategory(
    val accountId: String,
    val contentType: String,
    val categoryId: String,
    val name: String,
    val providerOrder: Int,
    val updatedAt: Long,
)
