package com.streamls.helionplay.ui.iptv.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streamls.helionplay.data.models.iptv.IptvProfileItem
import com.streamls.helionplay.ui.components.AfinityTopAppBar
import com.streamls.helionplay.ui.components.AsyncImage
import com.streamls.helionplay.ui.components.FullScreenEmpty
import com.streamls.helionplay.ui.components.SectionRowHeader
import com.streamls.helionplay.ui.theme.CardDimensions.landscapeWidth
import com.streamls.helionplay.ui.theme.CardDimensions.portraitWidth

enum class IptvSavedSection { FAVORITES, WATCHLIST }

@Composable
fun IptvMyListScreen(
    profileId: String,
    section: IptvSavedSection,
    onItemClick: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onMenuClick: (() -> Unit)? = null,
    viewModel: IptvMyListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val items = if (section == IptvSavedSection.FAVORITES) state.favorites else state.followed
    val movies = remember(items) { items.filter { it.itemType == "XtreamMovie" } }
    val series = remember(items) { items.filter { it.itemType == "XtreamSeries" } }
    val channels = remember(items) { items.filter { it.itemType == "AfinityChannel" } }
    val widthClass = LocalConfiguration.current.screenWidthDp.toWidthSizeClass()
    val title = if (section == IptvSavedSection.FAVORITES) "Favorites" else "Watchlist"

    LaunchedEffect(profileId) { viewModel.selectProfile(profileId) }

    Scaffold(
        modifier = modifier,
        topBar = {
            AfinityTopAppBar(
                title = {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                },
                onSearchClick = onSearchClick,
                onMenuClick = onMenuClick,
                onProfileClick = onProfileClick,
                backgroundOpacity = { 1f },
            )
        },
    ) { padding ->
        if (items.isEmpty()) {
            FullScreenEmpty(
                modifier = Modifier.padding(padding),
                title = if (section == IptvSavedSection.FAVORITES) "No favorites yet" else "Your watchlist is empty",
                message = if (section == IptvSavedSection.FAVORITES) {
                    "Items you mark as favorites will appear here."
                } else {
                    "Movies and series you add to your watchlist will appear here."
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                item(key = "saved_movies") { SavedRow("Movies", movies, widthClass.portraitWidth, false, onItemClick) }
                item(key = "saved_series") { SavedRow("TV shows", series, widthClass.portraitWidth, false, onItemClick) }
                if (section == IptvSavedSection.FAVORITES) {
                    item(key = "saved_channels") { SavedRow("TV channels", channels, widthClass.landscapeWidth, true, onItemClick) }
                }
            }
        }
    }
}

@Composable
private fun SavedRow(
    title: String,
    items: List<IptvProfileItem>,
    cardWidth: Dp,
    landscape: Boolean,
    onItemClick: (String, String) -> Unit,
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionRowHeader(title = title)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.itemId }) { item ->
                SavedMediaCard(item, cardWidth, landscape) {
                    onItemClick(item.itemId, item.itemType)
                }
            }
        }
    }
}

@Composable
private fun SavedMediaCard(item: IptvProfileItem, cardWidth: Dp, landscape: Boolean, onClick: () -> Unit) {
    Column(Modifier.width(cardWidth)) {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().aspectRatio(if (landscape) 16f / 9f else 2f / 3f),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    imageUrl = item.imageUrl,
                    contentDescription = item.title,
                    targetWidth = cardWidth,
                    targetHeight = if (landscape) cardWidth * 9f / 16f else cardWidth * 3f / 2f,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (item.durationMs > 0 && item.positionMs > 0) {
                    LinearProgressIndicator(
                        progress = { (item.positionMs.toFloat() / item.durationMs).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).align(Alignment.BottomCenter),
                    )
                }
            }
        }
        Text(
            item.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun Int.toWidthSizeClass(): WindowWidthSizeClass = when {
    this < 600 -> WindowWidthSizeClass.Compact
    this < 840 -> WindowWidthSizeClass.Medium
    else -> WindowWidthSizeClass.Expanded
}
