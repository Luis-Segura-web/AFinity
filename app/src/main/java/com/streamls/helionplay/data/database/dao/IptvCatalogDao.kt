package com.streamls.helionplay.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.streamls.helionplay.data.models.iptv.IptvCatalogItem
import com.streamls.helionplay.data.models.iptv.IptvCatalogCategory
import com.streamls.helionplay.data.models.iptv.IptvCatalogItemCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvCatalogDao {
    @Query(
        """SELECT * FROM iptv_catalog_items
           WHERE accountId = :accountId
             AND (normalizedTitle LIKE '%' || :query || '%'
                  OR normalizedOriginalTitle LIKE '%' || :query || '%')
           ORDER BY CASE WHEN normalizedTitle LIKE :query || '%' THEN 0 ELSE 1 END,
                    title COLLATE NOCASE
           LIMIT :limit"""
    )
    fun search(accountId: String, query: String, limit: Int = 200): Flow<List<IptvCatalogItem>>

    @Query("SELECT COUNT(*) FROM iptv_catalog_items WHERE accountId = :accountId")
    fun observeCount(accountId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM iptv_catalog_items WHERE accountId = :accountId")
    suspend fun count(accountId: String): Int

    @Query("SELECT COUNT(*) FROM iptv_catalog_items WHERE accountId = :accountId AND itemType = :itemType")
    suspend fun countByType(accountId: String, itemType: String): Int

    @Query("SELECT * FROM iptv_catalog_categories WHERE accountId = :accountId AND contentType = :contentType ORDER BY providerOrder ASC")
    suspend fun getCategories(accountId: String, contentType: String): List<IptvCatalogCategory>

    @Query("SELECT COUNT(*) FROM iptv_catalog_categories WHERE accountId = :accountId AND contentType = :contentType")
    suspend fun countCategories(accountId: String, contentType: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<IptvCatalogCategory>)

    @Query("DELETE FROM iptv_catalog_categories WHERE accountId = :accountId AND contentType = :contentType AND updatedAt < :syncStartedAt")
    suspend fun deleteStaleCategories(accountId: String, contentType: String, syncStartedAt: Long)

    @Query("SELECT MAX(updatedAt) FROM iptv_catalog_items WHERE accountId = :accountId")
    suspend fun lastUpdatedAt(accountId: String): Long?

    @Query("SELECT * FROM iptv_catalog_items WHERE accountId = :accountId AND itemType = :itemType ORDER BY providerOrder ASC")
    suspend fun getByType(accountId: String, itemType: String): List<IptvCatalogItem>

    @Query("""SELECT item.* FROM iptv_catalog_items AS item
        INNER JOIN iptv_catalog_item_categories AS relation
          ON relation.accountId = item.accountId AND relation.itemId = item.itemId
        WHERE item.accountId = :accountId AND item.itemType = :itemType
          AND relation.itemType = :itemType AND relation.categoryId = :categoryId
        ORDER BY relation.providerOrder ASC""")
    suspend fun getByTypeAndCategory(
        accountId: String,
        itemType: String,
        categoryId: String,
    ): List<IptvCatalogItem>

    @Query("SELECT COUNT(*) FROM iptv_catalog_item_categories WHERE accountId = :accountId AND itemType = :itemType")
    suspend fun countItemCategories(accountId: String, itemType: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItemCategories(items: List<IptvCatalogItemCategory>)

    @Query("DELETE FROM iptv_catalog_item_categories WHERE accountId = :accountId AND itemType = :itemType AND updatedAt < :syncStartedAt")
    suspend fun deleteStaleItemCategories(accountId: String, itemType: String, syncStartedAt: Long)

    @Query("SELECT * FROM iptv_catalog_items WHERE accountId = :accountId AND itemId = :itemId LIMIT 1")
    suspend fun getItem(accountId: String, itemId: String): IptvCatalogItem?

    @Query("UPDATE iptv_catalog_items SET tmdbId = :tmdbId WHERE accountId = :accountId AND itemId = :itemId")
    suspend fun updateTmdbId(accountId: String, itemId: String, tmdbId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(items: List<IptvCatalogItem>)

    @Query("DELETE FROM iptv_catalog_items WHERE accountId = :accountId AND updatedAt < :syncStartedAt")
    suspend fun deleteStale(accountId: String, syncStartedAt: Long)
    @Query("DELETE FROM iptv_catalog_items WHERE accountId = :accountId AND itemType = :itemType AND updatedAt < :syncStartedAt")
    suspend fun deleteStaleByType(accountId: String, itemType: String, syncStartedAt: Long)
}
