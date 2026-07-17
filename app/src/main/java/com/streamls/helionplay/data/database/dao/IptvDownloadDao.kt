package com.streamls.helionplay.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.streamls.helionplay.data.models.iptv.IptvDownload
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDownloadDao {
    @Query("SELECT * FROM iptv_downloads WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeDownloads(profileId: String): Flow<List<IptvDownload>>

    @Query("SELECT * FROM iptv_downloads WHERE id = :id")
    suspend fun getDownload(id: String): IptvDownload?

    @Query("SELECT * FROM iptv_downloads WHERE profileId = :profileId AND itemId = :itemId LIMIT 1")
    suspend fun getForItem(profileId: String, itemId: String): IptvDownload?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: IptvDownload)

    @Query("DELETE FROM iptv_downloads WHERE id = :id")
    suspend fun delete(id: String)
}
