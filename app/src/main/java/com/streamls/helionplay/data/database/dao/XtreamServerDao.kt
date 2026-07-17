package com.streamls.helionplay.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.streamls.helionplay.data.models.server.XtreamServer
import kotlinx.coroutines.flow.Flow

@Dao
interface XtreamServerDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertServer(server: XtreamServer): Long

    @Update suspend fun updateServer(server: XtreamServer)

    @Transaction
    suspend fun upsert(server: XtreamServer) {
        val id = insertServer(server)
        if (id == -1L) {
            updateServer(server)
        }
    }

    @Delete suspend fun delete(server: XtreamServer)

    @Query("DELETE FROM xtream_servers WHERE id = :serverId")
    suspend fun deleteById(serverId: String)

    @Query("SELECT * FROM xtream_servers WHERE id = :serverId")
    suspend fun getById(serverId: String): XtreamServer?

    @Query("SELECT * FROM xtream_servers") fun getAllFlow(): Flow<List<XtreamServer>>
}
