package com.streamls.helionplay.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.streamls.helionplay.data.models.iptv.IptvCustomList
import com.streamls.helionplay.data.models.iptv.IptvCustomListItem
import com.streamls.helionplay.data.models.iptv.IptvProfileItem
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvProfileLibraryDao {
    @Query("SELECT * FROM iptv_profile_items WHERE profileId = :profileId AND favorite = 1 ORDER BY updatedAt DESC")
    fun observeFavorites(profileId: String): Flow<List<IptvProfileItem>>

    @Query("SELECT * FROM iptv_profile_items WHERE profileId = :profileId AND lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeHistory(profileId: String, limit: Int = 500): Flow<List<IptvProfileItem>>

    @Query("SELECT * FROM iptv_profile_items WHERE profileId = :profileId AND positionMs > 0 AND played = 0 ORDER BY lastPlayedAt DESC")
    fun observeContinueWatching(profileId: String): Flow<List<IptvProfileItem>>

    @Query("SELECT * FROM iptv_profile_items WHERE profileId = :profileId AND followed = 1 ORDER BY updatedAt DESC")
    fun observeFollowed(profileId: String): Flow<List<IptvProfileItem>>

    @Query("SELECT * FROM iptv_profile_items WHERE profileId = :profileId AND itemId = :itemId")
    suspend fun getItem(profileId: String, itemId: String): IptvProfileItem?

    @Query("SELECT * FROM iptv_profile_items WHERE profileId IN (:profileIds)")
    suspend fun getItemsForBackup(profileIds: List<String>): List<IptvProfileItem>

    @Query("SELECT * FROM iptv_custom_lists WHERE profileId IN (:profileIds)")
    suspend fun getListsForBackup(profileIds: List<String>): List<IptvCustomList>

    @Query("SELECT * FROM iptv_custom_list_items WHERE listId IN (:listIds)")
    suspend fun getListItemsForBackup(listIds: List<String>): List<IptvCustomListItem>

    @Upsert
    suspend fun upsertItems(items: List<IptvProfileItem>)

    @Upsert
    suspend fun upsertLists(lists: List<IptvCustomList>)

    @Upsert
    suspend fun upsertListItems(items: List<IptvCustomListItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: IptvProfileItem)

    @Query("DELETE FROM iptv_profile_items WHERE profileId = :profileId AND itemId = :itemId")
    suspend fun deleteItem(profileId: String, itemId: String)

    @Query("DELETE FROM iptv_profile_items WHERE profileId = :profileId AND lastPlayedAt < :cutoff AND favorite = 0 AND followed = 0 AND positionMs = 0")
    suspend fun pruneHistory(profileId: String, cutoff: Long)

    @Query("SELECT * FROM iptv_custom_lists WHERE profileId = :profileId ORDER BY name COLLATE NOCASE")
    fun observeLists(profileId: String): Flow<List<IptvCustomList>>

    @Query("SELECT * FROM iptv_custom_list_items WHERE listId = :listId ORDER BY addedAt DESC")
    fun observeListItems(listId: String): Flow<List<IptvCustomListItem>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertList(list: IptvCustomList)

    @Delete
    suspend fun deleteList(list: IptvCustomList)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addListItem(item: IptvCustomListItem)

    @Query("DELETE FROM iptv_custom_list_items WHERE listId = :listId AND itemId = :itemId")
    suspend fun removeListItem(listId: String, itemId: String)
}
