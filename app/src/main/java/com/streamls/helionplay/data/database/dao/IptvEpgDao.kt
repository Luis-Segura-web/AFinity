package com.streamls.helionplay.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.streamls.helionplay.data.models.iptv.IptvEpgProgram

@Dao
interface IptvEpgDao {
    @Query("SELECT * FROM iptv_epg_programs WHERE accountId = :accountId AND channelEpgId = :channelEpgId COLLATE NOCASE AND endEpochSeconds >= :fromEpoch AND startEpochSeconds <= :toEpoch ORDER BY startEpochSeconds LIMIT :limit")
    suspend fun getPrograms(
        accountId: String, channelEpgId: String, fromEpoch: Long, toEpoch: Long, limit: Int,
    ): List<IptvEpgProgram>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(programs: List<IptvEpgProgram>)

    @Query("DELETE FROM iptv_epg_programs WHERE accountId = :accountId AND source = :source")
    suspend fun deleteSource(accountId: String, source: String)

    @Query("DELETE FROM iptv_epg_programs WHERE accountId = :accountId AND source = :source AND updatedAt < :importStartedAt")
    suspend fun deleteOlderSourceRows(accountId: String, source: String, importStartedAt: Long)

    @Query("DELETE FROM iptv_epg_programs WHERE endEpochSeconds < :cutoffEpoch")
    suspend fun prune(cutoffEpoch: Long)

    @Transaction
    suspend fun replaceSource(accountId: String, source: String, programs: List<IptvEpgProgram>) {
        deleteSource(accountId, source)
        if (programs.isNotEmpty()) upsert(programs)
    }
}
