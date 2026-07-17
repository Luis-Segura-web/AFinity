package com.streamls.helionplay.ui.iptv

import android.content.res.Configuration
import com.streamls.helionplay.R

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streamls.helionplay.data.models.iptv.IptvProvider
import com.streamls.helionplay.data.models.iptv.IptvAccount
import com.streamls.helionplay.data.repository.iptv.IptvSubscriptionStatus
import com.streamls.helionplay.data.models.iptv.IptvCatalogItemType
import com.streamls.helionplay.data.repository.iptv.IptvParentalAction
import com.streamls.helionplay.data.models.vod.XtreamMovie
import com.streamls.helionplay.data.models.vod.XtreamSeries
import com.streamls.helionplay.data.models.media.AfinityItem
import com.streamls.helionplay.data.models.livetv.AfinityChannel
import com.streamls.helionplay.ui.components.AfinitySplashScreen
import com.streamls.helionplay.ui.iptv.home.IptvHomeScreen
import com.streamls.helionplay.ui.iptv.library.IptvMyListScreen
import com.streamls.helionplay.ui.iptv.library.IptvSavedSection
import com.streamls.helionplay.ui.iptv.search.IptvSearchScreen
import com.streamls.helionplay.ui.xtream.livetv.XtreamLiveTvScreen
import com.streamls.helionplay.ui.xtream.player.XtreamPlayerLauncher
import com.streamls.helionplay.ui.xtream.series.XtreamSeriesDetailScreen
import com.streamls.helionplay.ui.xtream.detail.XtreamMovieDetailScreen
import com.streamls.helionplay.ui.xtream.vod.XtreamVodLibraryScreen
import com.streamls.helionplay.ui.xtream.vod.XtreamVodTab
import com.streamls.helionplay.ui.utils.StatusBarAppearance
import java.util.UUID
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
private fun IptvCatalogSyncScreen(state: IptvRootState) {
    val total = state.syncTotal
    AfinitySplashScreen(
        statusText = state.syncStage.ifBlank { "Preparando sincronización Xtream Codes" },
        progress = total?.takeIf { it > 0 }
            ?.let { (state.syncCompleted.toFloat() / it).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxSize(),
    )
}


@Composable
fun IptvRootScreen(
    onSettingsClick: () -> Unit = {},
    viewModel: IptvRootViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigationDrawerEnabled by viewModel.navigationDrawerEnabled.collectAsStateWithLifecycle()
    BackHandler(enabled = viewModel.canNavigateBack(state.step)) { viewModel.navigateBack() }
    when (state.step) {
        IptvEntryStep.LOADING -> CenteredProgress()
        IptvEntryStep.PROVIDER -> ServerAddressScreen(state, viewModel)
        IptvEntryStep.LOGIN -> LoginForm(state, viewModel)
        IptvEntryStep.SYNCING -> IptvCatalogSyncScreen(state)
        IptvEntryStep.PROFILE,
        IptvEntryStep.CREATE_PROFILE -> CenteredProgress()
        IptvEntryStep.CONTENT -> state.selectedProfile?.let { profile ->
            IptvContent(
                profileId = profile.id,
                metadataLanguage = profile.metadataLanguage,
                onSettingsClick = onSettingsClick,
                onChangeProfile = viewModel::changeProfile,
                onPlaybackStarted = viewModel::recordPlaybackStarted,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleFollowed = viewModel::toggleFollowed,
                onRequestPlayback = viewModel::requestPlayback,
                onRequestDownload = viewModel::requestDownload,
                navigationDrawerEnabled = navigationDrawerEnabled,
            )
        } ?: CenteredProgress()
    }
    state.parentalEditorProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = viewModel::dismissParentalEditor,
            title = { Text("Controls for " + profile.name) },
            text = {
                if (state.parentalEditorLoading) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Live TV")
                            Switch(state.parentalLiveAllowed, viewModel::updateParentalLiveAllowed)
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Downloads")
                            Switch(state.parentalDownloadsAllowed, viewModel::updateParentalDownloadsAllowed)
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Daily schedule")
                            Switch(state.parentalScheduleEnabled, viewModel::updateParentalScheduleEnabled)
                        }
                        if (state.parentalScheduleEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    state.parentalScheduleStart,
                                    viewModel::updateParentalScheduleStart,
                                    label = { Text("Start") },
                                    placeholder = { Text("08:00") },
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    state.parentalScheduleEnd,
                                    viewModel::updateParentalScheduleEnd,
                                    label = { Text("End") },
                                    placeholder = { Text("21:00") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Text("Allowed movie and series categories", style = MaterialTheme.typography.titleSmall)
                        if (state.parentalCategories.isEmpty()) {
                            Text("No provider categories available", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyColumn(Modifier.height(260.dp)) {
                                items(
                                    state.parentalCategories,
                                    key = { it.contentType + ":" + it.categoryId },
                                ) { option ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable {
                                            viewModel.toggleParentalCategory(option.contentType, option.categoryId)
                                        }.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = option.allowed,
                                            onCheckedChange = {
                                                viewModel.toggleParentalCategory(option.contentType, option.categoryId)
                                            },
                                        )
                                        Column {
                                            Text(option.name)
                                            Text(
                                                option.contentType.replaceFirstChar(Char::uppercase),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        ErrorText(state.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::saveParentalControls,
                    enabled = !state.parentalEditorLoading,
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissParentalEditor) { Text("Cancel") }
            },
        )
    }
    state.connectionWarning?.let { warning ->
        AlertDialog(
            onDismissRequest = viewModel::dismissConnectionWarning,
            title = { Text("Connection limit") },
            text = { Text(warning) },
            confirmButton = {
                TextButton(onClick = viewModel::continueAfterConnectionWarning) { Text("Retry anyway") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissConnectionWarning) { Text("Cancel") }
            },
        )
    }
    state.parentalDenial?.let { reason ->
        AlertDialog(
            onDismissRequest = viewModel::dismissParentalDenial,
            title = { Text("Parental controls") },
            text = { Text(reason) },
            confirmButton = { TextButton(onClick = viewModel::dismissParentalDenial) { Text("OK") } },
        )
    }
    if (state.requiresAdultPin) {
        AlertDialog(
            onDismissRequest = viewModel::dismissAdultPin,
            title = { Text(if (state.pendingParentalProfile != null) "Protected settings" else "Adult PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (state.pendingParentalProfile != null) "Enter an adult PIN to edit child controls." else "Enter an adult PIN to leave the child profile.")
                    OutlinedTextField(
                        value = state.adultPin,
                        onValueChange = viewModel::updateAdultPin,
                        label = { Text("PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                    ErrorText(state.error)
                }
            },
            confirmButton = { TextButton(onClick = viewModel::confirmAdultPin) { Text("Unlock") } },
            dismissButton = { TextButton(onClick = viewModel::dismissAdultPin) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ServerAddressScreen(state: IptvRootState, viewModel: IptvRootViewModel) {
    XtreamServerAddressContent(
        serverUrl = state.portalUrl,
        error = state.error,
        savedAccounts = state.accounts,
        accountAddresses = state.accountAddresses,
        onUrlChange = viewModel::updatePortalUrl,
        onConnect = viewModel::continueFromServerUrl,
        onAccountSelect = viewModel::selectAccount,
    )
}


@Composable
private fun LoginForm(state: IptvRootState, viewModel: IptvRootViewModel) {
    Box(Modifier.fillMaxSize()) {
        XtreamWelcomeContent(
            serverUrl = state.portalUrl,
            username = state.username,
            password = state.password,
            error = state.error,
            loading = state.isBusy,
            onUsernameChange = viewModel::updateUsername,
            onPasswordChange = viewModel::updatePassword,
            onLogin = viewModel::login,
            onSwitchServer = viewModel::showProviders,
        )
        if (state.requiresInsecureConfirmation) {
            AlertDialog(
                onDismissRequest = viewModel::dismissInsecureConfirmation,
                title = { Text("Insecure connection") },
                text = { Text("This portal uses HTTP. Your username and password may be visible on the network. Continue only if you trust this provider and network.") },
                confirmButton = {
                    TextButton(onClick = viewModel::confirmInsecureConnection) { Text("Continue") }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissInsecureConfirmation) { Text("Cancel") }
                },
            )
        }
    }
}

@Composable
private fun ProfileSelector(state: IptvRootState, viewModel: IptvRootViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Who's watching?", style = MaterialTheme.typography.headlineMedium) }
        items(state.profiles, key = { it.id }) { profile ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        profile.name,
                        Modifier.weight(1f).clickable { viewModel.selectProfile(profile) }.padding(20.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (profile.type == com.streamls.helionplay.data.models.iptv.IptvProfileType.CHILD.name) {
                        TextButton(onClick = { viewModel.requestParentalControls(profile) }) {
                            Text("Controls")
                        }
                    }
                }
            }
        }
        item { Button(onClick = viewModel::showCreateProfile) { Text("Add profile") } }
        item { Button(onClick = viewModel::showAccounts) { Text("Change account") } }
    }
}

@Composable
private fun ProfileForm(state: IptvRootState, viewModel: IptvRootViewModel) {
    FormColumn("Create profile") {
        OutlinedTextField(state.profileName, viewModel::updateProfileName, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
        Text("Avatar", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("sunset", "ocean", "forest").forEach { avatar ->
                Button(onClick = { viewModel.updateProfileAvatar(avatar) }) {
                    Text(avatar.uppercase())
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Child profile", Modifier.weight(1f))
            Switch(state.childProfile, viewModel::updateChildProfile)
        }
        OutlinedTextField(
            value = state.profilePin,
            onValueChange = viewModel::updateProfilePin,
            label = { Text("Optional PIN (4-8 digits)") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
        )
        ErrorText(state.error)
        Button(onClick = viewModel::createProfile) { Text("Create") }
    }
}

private enum class ContentTab(
    val label: String,
    val icon: Int,
    val selectedIcon: Int = icon,
) {
    HOME("Home", R.drawable.ic_home, R.drawable.ic_home_filled),
    TV("TV", R.drawable.ic_live_tv_nav, R.drawable.ic_live_tv_filled_nav),
    MOVIES("Movies", R.drawable.ic_movie),
    SERIES("Series", R.drawable.ic_book_series),
    FAVORITES("Favorites", R.drawable.ic_favorite, R.drawable.ic_favorite_filled),
    WATCHLIST("Watchlist", R.drawable.ic_bookmarks, R.drawable.ic_bookmarks_filled),
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun IptvContent(
    profileId: String,
    metadataLanguage: String,
    onSettingsClick: () -> Unit,
    onChangeProfile: () -> Unit,
    onPlaybackStarted: (AfinityItem) -> Unit,
    onToggleFavorite: (AfinityItem) -> Unit,
    onToggleFollowed: (AfinityItem) -> Unit,
    onRequestPlayback: (IptvParentalAction, String?, String?, () -> Unit) -> Unit,
    onRequestDownload: (AfinityItem, String?, String) -> Unit,
    navigationDrawerEnabled: Boolean,
) {
    var tabName by rememberSaveable { mutableStateOf(ContentTab.HOME.name) }
    var selectedSeriesIdValue by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMovieIdValue by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMovieCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSeriesCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    val tab = ContentTab.valueOf(tabName)
    val selectedSeriesId = selectedSeriesIdValue?.let { runCatching { UUID.fromString(it) }.getOrNull() }
    val selectedMovieId = selectedMovieIdValue?.let { runCatching { UUID.fromString(it) }.getOrNull() }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val showMainNavigation = selectedMovieId == null && selectedSeriesId == null && !showSearch
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerListState = rememberLazyListState()
    val navigationScope = rememberCoroutineScope()
    LaunchedEffect(navigationDrawerEnabled) {
        if (!navigationDrawerEnabled && drawerState.currentValue != DrawerValue.Closed) {
            drawerState.snapTo(DrawerValue.Closed)
        }
    }
    val onMenuClick: (() -> Unit)? = if (navigationDrawerEnabled) {
        { navigationScope.launch { drawerState.open() } }
    } else null
    fun selectMainTab(item: ContentTab) {
        selectedSeriesIdValue = null
        selectedMovieIdValue = null
        showSearch = false
        tabName = item.name
        navigationScope.launch { drawerState.close() }
    }
    val useDarkStatusBarIcons = MaterialTheme.colorScheme.background.luminance() > 0.5f &&
        selectedMovieId == null && selectedSeriesId == null
    StatusBarAppearance(useDarkIcons = useDarkStatusBarIcons)
    BackHandler(
        enabled = showSearch || selectedMovieId != null || selectedSeriesId != null || tab != ContentTab.HOME,
    ) {
        when {
            showSearch -> showSearch = false
            selectedMovieId != null -> selectedMovieIdValue = null
            selectedSeriesId != null -> selectedSeriesIdValue = null
            tab != ContentTab.HOME -> tabName = ContentTab.HOME.name
        }
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = navigationDrawerEnabled,
        drawerContent = {
            if (navigationDrawerEnabled) ModalDrawerSheet {
                LazyColumn(state = drawerListState, modifier = Modifier.fillMaxSize()) {
                    item(key = "drawer_header") {
                        Text("HeliONPlay", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(24.dp))
                    }
                    items(ContentTab.entries, key = { it.name }) { item ->
                        NavigationDrawerItem(
                            label = { Text(item.label) },
                            selected = tab == item && showMainNavigation,
                            onClick = { selectMainTab(item) },
                            icon = { Icon(painterResource(if (tab == item) item.selectedIcon else item.icon), item.label) },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    item(key = "drawer_settings") {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        NavigationDrawerItem(
                            label = { Text("Settings") },
                            selected = false,
                            onClick = {
                                navigationScope.launch {
                                    drawerState.close()
                                    onSettingsClick()
                                }
                            },
                            icon = { Icon(painterResource(R.drawable.ic_settings), "Settings") },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
            }
        },
    ) { Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showMainNavigation && !isLandscape && !navigationDrawerEnabled) NavigationBar {
                ContentTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item && selectedSeriesId == null && selectedMovieId == null,
                        onClick = { selectMainTab(item) },
                        icon = {
                            Icon(
                                painter = painterResource(if (tab == item) item.selectedIcon else item.icon),
                                contentDescription = item.label,
                            )
                        },
                        label = { Text(item.label) },
                    )
                }
            }
        }
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            if (showMainNavigation && isLandscape && !navigationDrawerEnabled) NavigationRail {
                ContentTab.entries.forEach { item ->
                    NavigationRailItem(
                        selected = tab == item,
                        onClick = { selectMainTab(item) },
                        icon = { Icon(painterResource(if (tab == item) item.selectedIcon else item.icon), item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
            Box(Modifier.weight(1f).fillMaxSize()) {
            val seriesId = selectedSeriesId
            if (showSearch) {
                IptvSearchScreen(
                    onBack = { showSearch = false },
                    onItemClick = { item ->
                        val itemId = runCatching { UUID.fromString(item.itemId) }.getOrNull()
                            ?: return@IptvSearchScreen
                        when (item.itemType) {
                            IptvCatalogItemType.MOVIE.name -> {
                                showSearch = false
                                selectedMovieIdValue = itemId.toString()
                                selectedMovieCategory = item.categoryId
                            }
                            IptvCatalogItemType.SERIES.name -> {
                                showSearch = false
                                selectedSeriesIdValue = itemId.toString()
                                selectedSeriesCategory = item.categoryId
                            }
                            IptvCatalogItemType.CHANNEL.name ->
                                onRequestPlayback(IptvParentalAction.PLAY_LIVE, item.categoryId, "live") {
                                    XtreamPlayerLauncher.launchLiveChannel(context, itemId, item.title, profileId)
                                }
                        }
                    },
                )
            } else if (selectedMovieId != null) {
                XtreamMovieDetailScreen(
                    movieId = selectedMovieId!!, profileId = profileId, metadataLanguage = metadataLanguage,
                    onBackClick = { selectedMovieIdValue = null },
                    onPlayClick = { movie ->
                        onRequestPlayback(IptvParentalAction.PLAY_VOD, selectedMovieCategory, "movie") {
                            onPlaybackStarted(movie)
                            XtreamPlayerLauncher.launchMovie(context, movie.id, profileId)
                        }
                    },
                    onFavoriteClick = onToggleFavorite, onAddToListClick = onToggleFollowed,
                    onDownloadClick = { onRequestDownload(it, selectedMovieCategory, "movie") },
                )
            } else if (seriesId != null) {
                XtreamSeriesDetailScreen(
                    seriesId = seriesId,
                    profileId = profileId,
                    metadataLanguage = metadataLanguage,
                    onBackClick = { selectedSeriesIdValue = null },
                    onEpisodeClick = {
                        onRequestPlayback(IptvParentalAction.PLAY_VOD, selectedSeriesCategory, "series") {
                            onPlaybackStarted(it)
                            XtreamPlayerLauncher.launchEpisode(context, it.id, seriesId, profileId)
                        }
                    },
                    onFavoriteClick = onToggleFavorite,
                    onFollowClick = onToggleFollowed,
                    onAddToListClick = {},
                    onDownloadEpisode = {
                        onRequestDownload(it, selectedSeriesCategory, "series")
                    },
                )
            } else when (tab) {
                ContentTab.HOME -> IptvHomeScreen(
                    profileId = profileId,
                    onSearchClick = { showSearch = true },
                    onProfileClick = onSettingsClick,
                    onMenuClick = onMenuClick,
                    onItemClick = { item ->
                        when (item) {
                            is XtreamMovie -> {
                                selectedMovieIdValue = item.id.toString()
                                selectedMovieCategory = item.categoryId
                            }
                            is XtreamSeries -> {
                                selectedSeriesIdValue = item.id.toString()
                                selectedSeriesCategory = item.categoryId
                            }
                        }
                    }
                )
                ContentTab.TV -> XtreamLiveTvScreen(
                    onSearchClick = { showSearch = true },
                    onProfileClick = onSettingsClick,
                    onMenuClick = onMenuClick,
                    onFavoriteClick = onToggleFavorite,
                    onCatchupClick = { channel, info ->
                        onRequestPlayback(IptvParentalAction.PLAY_LIVE, null, "live") {
                            XtreamPlayerLauncher.launchCatchup(
                                context, channel.id, channel.name, info.streamUrl, profileId,
                            )
                        }
                    },
                    onChannelClick = {
                        onRequestPlayback(IptvParentalAction.PLAY_LIVE, null, "live") {
                            onPlaybackStarted(it)
                            XtreamPlayerLauncher.launchLiveChannel(context, it.id, it.name, profileId)
                        }
                    },
                )
                ContentTab.MOVIES -> XtreamVodLibraryScreen(
                    profileId = profileId,
                    onBackClick = {},
                    onSearchClick = { showSearch = true },
                    onProfileClick = onSettingsClick,
                    onMenuClick = onMenuClick,
                    onMovieClick = { selectedMovieIdValue = it.id.toString(); selectedMovieCategory = it.categoryId },
                    onSeriesClick = { selectedSeriesIdValue = it.id.toString(); selectedSeriesCategory = it.categoryId },
                    onDownload = { onRequestDownload(it, it.categoryId, "movie") },
                    initialTab = XtreamVodTab.MOVIES,
                )
                ContentTab.SERIES -> XtreamVodLibraryScreen(
                    profileId = profileId,
                    onBackClick = {},
                    onSearchClick = { showSearch = true },
                    onProfileClick = onSettingsClick,
                    onMenuClick = onMenuClick,
                    onMovieClick = { selectedMovieIdValue = it.id.toString(); selectedMovieCategory = it.categoryId },
                    onSeriesClick = { selectedSeriesIdValue = it.id.toString(); selectedSeriesCategory = it.categoryId },
                    onDownload = { onRequestDownload(it, it.categoryId, "movie") },
                    initialTab = XtreamVodTab.SERIES,
                )
                ContentTab.FAVORITES,
                ContentTab.WATCHLIST -> IptvMyListScreen(
                    profileId = profileId,
                    section = if (tab == ContentTab.FAVORITES) {
                        IptvSavedSection.FAVORITES
                    } else {
                        IptvSavedSection.WATCHLIST
                    },
                    onSearchClick = { showSearch = true },
                    onProfileClick = onSettingsClick,
                    onMenuClick = onMenuClick,
                    onItemClick = { rawId, itemType ->
                        val itemId = runCatching { UUID.fromString(rawId) }.getOrNull()
                        if (itemId != null) when (itemType) {
                            "XtreamMovie" -> { selectedMovieIdValue = itemId.toString(); selectedMovieCategory = null }
                            "XtreamSeries" -> { selectedSeriesIdValue = itemId.toString(); selectedSeriesCategory = null }
                            "AfinityChannel" -> onRequestPlayback(IptvParentalAction.PLAY_LIVE, null, "live") {
                                XtreamPlayerLauncher.launchLiveChannel(context, itemId, "Live channel", profileId)
                            }
                        }
                    },
                )
            }
            }
        }
    } }
}

@Composable private fun FormColumn(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        content()
    }
}

@Composable private fun ErrorText(error: String?) { if (error != null) Text(error, color = MaterialTheme.colorScheme.error) }
@Composable private fun CenteredProgress() = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
