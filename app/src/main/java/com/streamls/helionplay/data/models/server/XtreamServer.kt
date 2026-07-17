package com.streamls.helionplay.data.models.server

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "xtream_servers")
data class XtreamServer(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val username: String,
    val port: Int? = null,
    val createdAt: Long,
)
