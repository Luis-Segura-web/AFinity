package com.makd.afinity.ui.xtream.vod

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makd.afinity.R
import com.makd.afinity.data.models.vod.XtreamMovie
import com.makd.afinity.data.models.vod.XtreamSeries
import com.makd.afinity.ui.components.MediaItemCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XtreamVodLibraryScreen(
    onBackClick: () -> Unit,
    onMovieClick: (XtreamMovie) -> Unit,
    onSeriesClick: (XtreamSeries) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: XtreamVodViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Xtream Movies & Series") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                !state.hasActiveServer -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No Xtream server configured. Add one in Settings.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        TabRow(selectedTabIndex = state.selectedTab.ordinal) {
                            Tab(
                                selected = state.selectedTab == XtreamVodTab.MOVIES,
                                onClick = { viewModel.selectTab(XtreamVodTab.MOVIES) },
                                text = { Text("Movies (${state.movies.size})") },
                            )
                            Tab(
                                selected = state.selectedTab == XtreamVodTab.SERIES,
                                onClick = { viewModel.selectTab(XtreamVodTab.SERIES) },
                                text = { Text("Series (${state.series.size})") },
                            )
                        }

                        when (state.selectedTab) {
                            XtreamVodTab.MOVIES -> {
                                if (state.movies.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = state.error ?: "No movies found.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 120.dp),
                                        contentPadding = PaddingValues(16.dp),
                                    ) {
                                        items(state.movies, key = { it.id }) { movie ->
                                            MediaItemCard(
                                                item = movie,
                                                onClick = { onMovieClick(movie) },
                                                cardWidth = 120.dp,
                                                modifier = Modifier.padding(8.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            XtreamVodTab.SERIES -> {
                                if (state.series.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = state.error ?: "No series found.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 120.dp),
                                        contentPadding = PaddingValues(16.dp),
                                    ) {
                                        items(state.series, key = { it.id }) { series ->
                                            MediaItemCard(
                                                item = series,
                                                onClick = { onSeriesClick(series) },
                                                cardWidth = 120.dp,
                                                modifier = Modifier.padding(8.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
