package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.database.dao.IptvProfileLibraryDao
import com.streamls.helionplay.data.models.iptv.IptvCustomList
import com.streamls.helionplay.data.models.iptv.IptvCustomListItem
import com.streamls.helionplay.data.models.iptv.IptvProfileItem
import com.streamls.helionplay.data.models.media.AfinityItem
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IptvProfileLibraryRepository @Inject constructor(
    private val dao: IptvProfileLibraryDao,
) {
    fun observeFavorites(profileId: String) = dao.observeFavorites(profileId)
    fun observeHistory(profileId: String) = dao.observeHistory(profileId)
    fun observeContinueWatching(profileId: String) = dao.observeContinueWatching(profileId)
    fun observeFollowed(profileId: String) = dao.observeFollowed(profileId)
    fun observeLists(profileId: String) = dao.observeLists(profileId)
    fun observeListItems(listId: String) = dao.observeListItems(listId)
    suspend fun getItem(profileId: String, itemId: String) = dao.getItem(profileId, itemId)
    suspend fun getItems(profileId: String) = dao.getItemsForBackup(listOf(profileId))

    suspend fun recordPlaybackStarted(profileId: String, item: AfinityItem) {
        val now = System.currentTimeMillis()
        val existing = dao.getItem(profileId, item.id.toString())
        dao.upsertItem(
            existing?.copy(
                title = item.name,
                imageUrl = item.images.primary?.toString(),
                lastPlayedAt = now,
                updatedAt = now,
            ) ?: IptvProfileItem(
                profileId = profileId,
                itemId = item.id.toString(),
                itemType = item::class.simpleName.orEmpty(),
                title = item.name,
                imageUrl = item.images.primary?.toString(),
                lastPlayedAt = now,
                createdAt = now,
                updatedAt = now,
            )
        )
        dao.pruneHistory(profileId, now - HISTORY_RETENTION_MS)
    }

    suspend fun toggleFavorite(profileId: String, item: AfinityItem): Boolean {
        val next = !(dao.getItem(profileId, item.id.toString())?.favorite ?: false)
        setFavorite(profileId, item, next)
        return next
    }

    suspend fun setFavorite(profileId: String, item: AfinityItem, favorite: Boolean) {
        val now = System.currentTimeMillis()
        val existing = dao.getItem(profileId, item.id.toString())
        dao.upsertItem(
            existing?.copy(favorite = favorite, updatedAt = now)
                ?: IptvProfileItem(
                    profileId = profileId,
                    itemId = item.id.toString(),
                    itemType = item::class.simpleName.orEmpty(),
                    title = item.name,
                    imageUrl = item.images.primary?.toString(),
                    favorite = favorite,
                    createdAt = now,
                    updatedAt = now,
                )
        )
    }

    suspend fun toggleFollowed(profileId: String, item: AfinityItem): Boolean {
        val now = System.currentTimeMillis()
        val existing = dao.getItem(profileId, item.id.toString())
        val next = !(existing?.followed ?: false)
        dao.upsertItem(
            existing?.copy(followed = next, updatedAt = now)
                ?: IptvProfileItem(
                    profileId = profileId, itemId = item.id.toString(),
                    itemType = item::class.simpleName.orEmpty(), title = item.name,
                    imageUrl = item.images.primary?.toString(), followed = next,
                    createdAt = now, updatedAt = now,
                )
        )
        return next
    }

    suspend fun togglePlayed(profileId: String, item: AfinityItem): Boolean {
        val existing = dao.getItem(profileId, item.id.toString())
        val next = !(existing?.played ?: false)
        updateProgress(profileId, item, positionMs = 0, durationMs = existing?.durationMs ?: 0, played = next)
        return next
    }

    suspend fun updateProgress(
        profileId: String, item: AfinityItem, positionMs: Long, durationMs: Long, played: Boolean,
    ) {
        val now = System.currentTimeMillis()
        val existing = dao.getItem(profileId, item.id.toString())
        val safeDuration = durationMs.coerceAtLeast(0)
        val safePosition = if (played) 0 else positionMs.coerceAtLeast(0)
        dao.upsertItem(
            existing?.copy(
                title = item.name, imageUrl = item.images.primary?.toString(),
                positionMs = safePosition, durationMs = safeDuration, played = played,
                lastPlayedAt = now, updatedAt = now,
            ) ?: IptvProfileItem(
                profileId = profileId, itemId = item.id.toString(),
                itemType = item::class.simpleName.orEmpty(), title = item.name,
                imageUrl = item.images.primary?.toString(), played = played,
                positionMs = safePosition, durationMs = safeDuration, lastPlayedAt = now,
                createdAt = now, updatedAt = now,
            )
        )
    }

    suspend fun createList(profileId: String, name: String): IptvCustomList {
        require(name.isNotBlank()) { "List name is required" }
        val now = System.currentTimeMillis()
        return IptvCustomList(
            id = UUID.randomUUID().toString(),
            profileId = profileId,
            name = name.trim(),
            createdAt = now,
            updatedAt = now,
        ).also { dao.insertList(it) }
    }

    suspend fun deleteList(list: IptvCustomList) = dao.deleteList(list)

    suspend fun addToList(listId: String, item: AfinityItem) {
        dao.addListItem(
            IptvCustomListItem(
                listId = listId, itemId = item.id.toString(),
                itemType = item::class.simpleName.orEmpty(), title = item.name,
                imageUrl = item.images.primary?.toString(),
                addedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun removeFromList(listId: String, itemId: String) {
        dao.removeListItem(listId, itemId)
    }

    private companion object {
        const val HISTORY_RETENTION_MS = 90L * 24 * 60 * 60 * 1000
    }
}
