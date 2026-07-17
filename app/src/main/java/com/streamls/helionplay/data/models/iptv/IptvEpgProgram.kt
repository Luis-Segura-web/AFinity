package com.streamls.helionplay.data.models.iptv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "iptv_epg_programs",
    primaryKeys = ["accountId", "channelEpgId", "startEpochSeconds"],
    foreignKeys = [ForeignKey(
        entity = IptvAccount::class,
        parentColumns = ["id"], childColumns = ["accountId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [
        Index("accountId"),
        Index(value = ["accountId", "channelEpgId", "startEpochSeconds", "endEpochSeconds"]),
        Index(value = ["accountId", "endEpochSeconds"]),
    ],
)
data class IptvEpgProgram(
    val accountId: String,
    val channelEpgId: String,
    val startEpochSeconds: Long,
    val endEpochSeconds: Long,
    val title: String,
    val description: String,
    val iconUrl: String? = null,
    val categories: String = "",
    val episodeNumber: String? = null,
    val source: String,
    val updatedAt: Long,
)
