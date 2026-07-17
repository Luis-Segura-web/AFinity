package com.streamls.helionplay.ui.xtream.vod

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streamls.helionplay.R
import com.streamls.helionplay.data.models.common.SortBy
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.ui.components.AfinityTopAppBar
import com.streamls.helionplay.ui.components.AlphabetScroller
import com.streamls.helionplay.ui.components.FullScreenEmpty
import com.streamls.helionplay.ui.components.FullScreenLoading
import com.streamls.helionplay.ui.components.MediaItemGridCard
import com.streamls.helionplay.ui.library.LibraryFilterBottomSheet
import com.streamls.helionplay.ui.library.LibraryFilterCapabilities

@Composable
fun XtreamVodLibraryScreen(
    profileId: String,
    onBackClick: () -> Unit,
    onMovieClick: (XtreamMovie) -> Unit,
    onSeriesClick: (XtreamSeries) -> Unit,
    onAddToList: (AfinityItem) -> Unit = {},
    onDownload: (XtreamMovie) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onMenuClick: (() -> Unit)? = null,
    initialTab: XtreamVodTab = XtreamVodTab.MOVIES,
    modifier: Modifier = Modifier,
    viewModel: XtreamVodViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    var showSort by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialTab, profileId) { viewModel.selectProfile(profileId, initialTab) }
    val isMovies = initialTab == XtreamVodTab.MOVIES
    val items: List<AfinityItem> = if (isMovies) state.movies else state.series
    val width = LocalConfiguration.current.screenWidthDp
    val minimumCardWidth = when { width < 600 -> 132.dp; width < 840 -> 148.dp; else -> 164.dp }

    Box(
        modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxSize()) {
            AfinityTopAppBar(
                title = { Text(if (isMovies) "Movies" else "Series", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground) },
                onSearchClick = onSearchClick,
                onMenuClick = onMenuClick,
                onProfileClick = onProfileClick,
                backgroundOpacity = { 1f },
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "all") {
                    FilterChip(
                        selected = state.selectedCategoryId == null,
                        onClick = { viewModel.selectCategory(null) },
                        label = { Text("Todos") },
                    )
                }
                items(state.categories.size, key = { "${state.categories[it].id}:$it" }) { index ->
                    val category = state.categories[index]
                    FilterChip(
                        selected = state.selectedCategoryId == category.id,
                        onClick = { viewModel.selectCategory(category.id) },
                        label = { Text(category.name, maxLines = 1) },
                    )
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                when {
                    state.isLoading -> FullScreenLoading()
                    !state.hasActiveServer -> FullScreenEmpty(message = "No hay una cuenta Xtream activa.", title = "Biblioteca no disponible")
                    items.isEmpty() -> FullScreenEmpty(
                        message = when {
                            state.selectedLetter != null -> "No hay contenido que comience con ${state.selectedLetter}."
                            !state.currentFilters.isEmpty -> "Ningún contenido coincide con los filtros."
                            else -> state.error ?: if (isMovies) "No se encontraron películas." else "No se encontraron series."
                        },
                        title = "No hay contenido",
                        actionText = if (state.selectedLetter != null || !state.currentFilters.isEmpty) "Mostrar todo" else null,
                        onActionClick = if (state.selectedLetter != null || !state.currentFilters.isEmpty) ({ viewModel.clearLetterFilter(); viewModel.updateFilters(com.streamls.helionplay.data.models.media.LibraryFilters()) }) else null,
                    )
                    else -> Row(Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minimumCardWidth),
                            state = gridState,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(items, key = { it.id }) { item ->
                                MediaItemGridCard(item = item, onClick = {
                                    when (item) { is XtreamMovie -> onMovieClick(item); is XtreamSeries -> onSeriesClick(item) }
                                })
                            }
                        }
                        Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                            AlphabetScroller(
                                onLetterSelected = viewModel::selectLetter,
                                selectedLetter = state.selectedLetter,
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = .8f)),
                            )
                        }
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 16.dp),
                ) {
                    FloatingActionButton(onClick = { showFilters = true }) {
                        BadgedBox(badge = { if (state.currentFilters.activeCount > 0) Badge { Text(state.currentFilters.activeCount.toString()) } }) {
                            Icon(painterResource(if (state.currentFilters.isEmpty) R.drawable.ic_filter else R.drawable.ic_filter_active), "Filtrar")
                        }
                    }
                    FloatingActionButton(onClick = { showSort = true }) { Icon(painterResource(R.drawable.ic_arrows_sort), "Ordenar") }
                }
            }
        }
    }

    if (showFilters) LibraryFilterBottomSheet(
        filters = state.currentFilters,
        options = state.filterOptions,
        capabilities = LibraryFilterCapabilities(
            genres = true,
            ratings = false,
            tags = false,
            years = true,
            videoType = false,
            seriesStatus = false,
            features = false,
        ),
        onApply = viewModel::updateFilters,
        onDismiss = { showFilters = false },
    )
    if (showSort) XtreamSortDialog(
        selected = state.currentSortBy,
        descending = state.currentSortDescending,
        onDismiss = { showSort = false },
        onSelect = { sort, desc -> viewModel.updateSort(sort, desc); showSort = false },
    )
}

@Composable
private fun XtreamSortDialog(
    selected: SortBy?,
    descending: Boolean,
    onDismiss: () -> Unit,
    onSelect: (SortBy?, Boolean) -> Unit,
) {
    var isAscending by rememberSaveable { mutableStateOf(!descending) }
    var selectedSort by rememberSaveable { mutableStateOf(selected) }
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.92f).dp

    Dialog(
        onDismissRequest = {
            onSelect(selectedSort, !isAscending)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .heightIn(max = maxDialogHeight)
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.sort_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(16.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = isAscending,
                            onClick = { isAscending = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) {
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.sort_ascending))
                        }
                        SegmentedButton(
                            selected = !isAscending,
                            onClick = { isAscending = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) {
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.sort_descending))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            null to "Predeterminado",
                            SortBy.NAME to stringResource(R.string.sort_option_title),
                            SortBy.IMDB_RATING to stringResource(R.string.sort_option_imdb),
                            SortBy.RELEASE_DATE to stringResource(R.string.sort_option_release_date),
                        ).forEach { (sort, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSort = sort }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selectedSort == sort,
                                    onClick = { selectedSort = sort },
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(onClick = { onSelect(selectedSort, !isAscending) }) {
                        Text(stringResource(R.string.action_apply))
                    }
                }
            }
        }
    }
}
