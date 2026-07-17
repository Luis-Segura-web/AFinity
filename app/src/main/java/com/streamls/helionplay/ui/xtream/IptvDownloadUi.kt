package com.streamls.helionplay.ui.xtream

import com.streamls.helionplay.data.models.download.DownloadInfo
import com.streamls.helionplay.data.models.download.DownloadStatus
import com.streamls.helionplay.data.models.iptv.IptvDownload
import com.streamls.helionplay.data.models.iptv.IptvDownloadStatus
import com.streamls.helionplay.data.models.media.AfinityItem
import java.util.UUID

fun IptvDownload.toDownloadInfo(item: AfinityItem): DownloadInfo {
    val visualStatus = when (status) {
        IptvDownloadStatus.QUEUED.name -> DownloadStatus.QUEUED
        IptvDownloadStatus.DOWNLOADING.name -> DownloadStatus.DOWNLOADING
        IptvDownloadStatus.PAUSED.name -> DownloadStatus.PAUSED
        IptvDownloadStatus.COMPLETED.name -> DownloadStatus.COMPLETED
        else -> DownloadStatus.FAILED
    }
    return DownloadInfo(
        id = id.asUuid(),
        itemId = item.id,
        itemName = item.name,
        itemType = itemType,
        sourceId = providerItemId,
        sourceName = item.sources.firstOrNull()?.name ?: item.name,
        status = visualStatus,
        progress = if (totalBytes > 0) downloadedBytes.toFloat() / totalBytes else 0f,
        bytesDownloaded = downloadedBytes,
        totalBytes = totalBytes,
        filePath = localPath,
        error = failureCode,
        createdAt = createdAt,
        updatedAt = updatedAt,
        serverId = accountId,
        userId = profileId.asUuid(),
        imageUrl = item.images.primary?.toString(),
    )
}

private fun String.asUuid(): UUID = runCatching(UUID::fromString).getOrElse {
    UUID.nameUUIDFromBytes(toByteArray())
}
