package com.streamls.helionplay.ui.item.components.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.media.AfinitySeason
import com.streamls.helionplay.data.models.media.AfinityShow
import com.streamls.helionplay.ui.components.AsyncImage

@Composable
fun LandscapeBackdrop(item: AfinityItem, modifier: Modifier = Modifier) {
    val images = item.images
    val fallbackUrls = remember(item.id, images) {
        when (item) {
            is AfinityShow -> listOfNotNull(images.backdrop, images.thumb, images.primary)
            is AfinitySeason -> listOfNotNull(
                images.backdrop,
                images.showBackdrop,
                images.thumb,
                images.showThumb,
                images.primary,
                images.showPrimary,
            )
            else -> listOfNotNull(images.backdrop, images.primary)
        }.map { it.toString() }.distinct()
    }
    var urlIndex by remember(item.id, images) { mutableIntStateOf(0) }

    LaunchedEffect(fallbackUrls) { urlIndex = 0 }

    fallbackUrls.getOrNull(urlIndex)?.let { imageUrl ->
        AsyncImage(
            imageUrl = imageUrl,
            contentDescription = null,
            targetWidth = 1920.dp,
            targetHeight = 1080.dp,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            onError = {
                if (urlIndex < fallbackUrls.lastIndex) urlIndex++
            },
        )
    }
}
