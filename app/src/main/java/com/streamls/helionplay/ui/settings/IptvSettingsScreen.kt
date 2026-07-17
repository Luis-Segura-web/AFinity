package com.streamls.helionplay.ui.settings

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streamls.helionplay.R
import com.streamls.helionplay.core.AppConstants
import com.streamls.helionplay.data.database.dao.IptvAccountWithRelations
import com.streamls.helionplay.navigation.LocalPlayerOffset
import com.streamls.helionplay.ui.settings.servers.components.SectionHeader
import com.streamls.helionplay.ui.components.SettingsDivider
import com.streamls.helionplay.ui.components.SettingsGroup
import com.streamls.helionplay.ui.components.SettingsItem
import com.streamls.helionplay.ui.settings.appearance.AppearanceOptionsScreen
import com.streamls.helionplay.ui.settings.downloads.IptvDownloadSettingsScreen
import com.streamls.helionplay.ui.settings.player.PlayerOptionsScreen
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

private enum class IptvSettingsPane { ACCOUNTS, SYNC, APPEARANCE, PLAYER, DOWNLOADS, LICENSES }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun IptvSettingsScreen(
    onBackClick: () -> Unit,
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IptvSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val defaultDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
    val directive = PaneScaffoldDirective(
        maxHorizontalPartitions = if (isLandscape) 2 else defaultDirective.maxHorizontalPartitions,
        horizontalPartitionSpacerSize = 0.dp,
        maxVerticalPartitions = defaultDirective.maxVerticalPartitions,
        verticalPartitionSpacerSize = defaultDirective.verticalPartitionSpacerSize,
        defaultPanePreferredWidth = 420.dp,
        excludedBounds = defaultDirective.excludedBounds,
    )
    var activeRole by rememberSaveable { mutableStateOf(ListDetailPaneScaffoldRole.List) }
    var pane by rememberSaveable { mutableStateOf<IptvSettingsPane?>(null) }
    var pendingDelete by remember { mutableStateOf<IptvAccountWithRelations?>(null) }
    val navigator = key(isLandscape) {
        val history = mutableListOf(
            ThreePaneScaffoldDestinationItem<IptvSettingsPane>(ListDetailPaneScaffoldRole.List, null)
        )
        pane?.let { history += ThreePaneScaffoldDestinationItem(activeRole, it) }
        rememberListDetailPaneScaffoldNavigator(
            scaffoldDirective = directive,
            initialDestinationHistory = history,
        )
    }
    LaunchedEffect(navigator.currentDestination) {
        navigator.currentDestination?.let {
            activeRole = it.pane
            pane = it.contentKey
        }
    }
    val scope = rememberCoroutineScope()
    val settingsListState = rememberLazyListState()
    val isDualPane =
        navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Expanded &&
            navigator.scaffoldValue[ListDetailPaneScaffoldRole.Detail] == PaneAdaptedValue.Expanded
    val navigateBack = { scope.launch { navigator.navigateBack() }; Unit }
    val openPane: (IptvSettingsPane) -> Unit = {
        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, it) }
    }

    val list: @Composable () -> Unit = {
        IptvSettingsList(
            accountCount = state.accounts.size,
            activeAccount = state.accounts.firstOrNull { it.account.id == state.activeAccountId },
            exportingLogs = state.exportingLogs,
            onBack = onBackClick,
            endPadding = if (isDualPane) 0.dp else 16.dp,
            onPane = openPane,
            onExportLogs = viewModel::exportLogs,
            listState = settingsListState,
        )
    }
    val detail: @Composable () -> Unit = {
        when (pane) {
            IptvSettingsPane.ACCOUNTS -> IptvAccountsSettings(
                state = state,
                onBack = navigateBack,
                onAdd = onAddAccount,
                onActivate = viewModel::activate,
                onSync = viewModel::synchronizeNow,
                onEdit = viewModel::beginEdit,
                onDelete = { id -> pendingDelete = state.accounts.firstOrNull { it.account.id == id } },
            )
            IptvSettingsPane.SYNC -> IptvSyncSettings(state, navigateBack, viewModel::setSyncInterval, viewModel::synchronizeSection)
            IptvSettingsPane.APPEARANCE -> AppearanceOptionsScreen(onBackClick = navigateBack, iptvMode = true)
            IptvSettingsPane.PLAYER -> PlayerOptionsScreen(onBackClick = navigateBack, iptvMode = true)
            IptvSettingsPane.DOWNLOADS -> IptvDownloadSettingsScreen(onBackClick = navigateBack)
            IptvSettingsPane.LICENSES -> LicensesScreen(onBackClick = navigateBack)
            null -> Unit
        }
    }

    NavigableListDetailPaneScaffold(
        navigator = navigator,
        modifier = modifier,
        listPane = { AnimatedPane(modifier = Modifier.preferredWidth(420.dp)) { list() } },
        detailPane = {
            AnimatedPane(
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                )
            ) { detail() }
        },
    )

    state.message?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            text = { Text(message) },
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("OK") } },
        )
    }
    pendingDelete?.let { relation ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar ${relation.account.name}") },
            text = { Text("Se eliminarán el catálogo local, progreso, listas y descargas asociados a esta cuenta.") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(relation.account.id); pendingDelete = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } },
        )
    }
    if (state.editingAccountId != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissEdit,
            title = { Text(stringResource(R.string.title_edit_server)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(state.editName, viewModel::updateEditName, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(state.editUrl, viewModel::updateEditUrl, label = { Text("URL") }, singleLine = true)
                OutlinedTextField(state.editUsername, viewModel::updateEditUsername, label = { Text("Usuario") }, singleLine = true)
                OutlinedTextField(state.editPassword, viewModel::updateEditPassword, label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            } },
            confirmButton = { TextButton(onClick = viewModel::saveEdit, enabled = state.busyAccountId == null) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = viewModel::dismissEdit) { Text("Cancelar") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IptvSettingsList(
    accountCount: Int,
    activeAccount: IptvAccountWithRelations?,
    exportingLogs: Boolean,
    onBack: () -> Unit,
    endPadding: androidx.compose.ui.unit.Dp,
    onPane: (IptvSettingsPane) -> Unit,
    onExportLogs: () -> Unit,
    listState: LazyListState,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.cd_back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = padding.calculateTopPadding() + 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            activeAccount?.let { relation ->
                item(key = "account_profile") {
                    IptvAccountProfileHeader(
                        relation = relation,
                        modifier = Modifier.padding(start = 16.dp, end = endPadding, top = 8.dp, bottom = 8.dp),
                        onControlPanelClick = { onPane(IptvSettingsPane.ACCOUNTS) },
                    )
                }
            }
            item {
                SettingsGroup(title = stringResource(R.string.pref_group_general), endPadding = endPadding) {
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_database),
                        title = stringResource(R.string.pref_downloads_and_storage),
                        subtitle = stringResource(R.string.pref_downloads_and_storage_summary),
                        onClick = { onPane(IptvSettingsPane.DOWNLOADS) },
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_refresh),
                        title = "Sincronización",
                        subtitle = "Catálogo, guía y actualización automática",
                        onClick = { onPane(IptvSettingsPane.SYNC) },
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_user),
                        title = stringResource(R.string.pref_switch_session),
                        subtitle = stringResource(R.string.pref_switch_session_summary),
                        onClick = { onPane(IptvSettingsPane.ACCOUNTS) },
                    )
                }
            }
            item {
                SettingsGroup(title = stringResource(R.string.pref_group_connections), endPadding = endPadding) {
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_server),
                        title = "Cuentas Xtream Codes",
                        subtitle = "$accountCount cuentas configuradas",
                        onClick = { onPane(IptvSettingsPane.ACCOUNTS) },
                    )
                }
            }
            item {
                SettingsGroup(title = stringResource(R.string.pref_group_preferences), endPadding = endPadding) {
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_color_swatch),
                        title = stringResource(R.string.pref_appearance),
                        subtitle = stringResource(R.string.pref_appearance_summary),
                        onClick = { onPane(IptvSettingsPane.APPEARANCE) },
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_playback_settings),
                        title = stringResource(R.string.pref_playback),
                        subtitle = stringResource(R.string.pref_playback_summary),
                        onClick = { onPane(IptvSettingsPane.PLAYER) },
                    )
                }
            }
            item {
                SettingsGroup(title = stringResource(R.string.pref_group_about), endPadding = endPadding) {
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_versions),
                        title = stringResource(R.string.pref_version),
                        subtitle = AppConstants.VERSION_NAME,
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_source_code),
                        title = stringResource(R.string.pref_licenses),
                        subtitle = stringResource(R.string.pref_licenses_summary),
                        onClick = { onPane(IptvSettingsPane.LICENSES) },
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = painterResource(R.drawable.ic_logs),
                        title = stringResource(R.string.pref_send_logs),
                        subtitle = stringResource(R.string.pref_send_logs_summary),
                        onClick = onExportLogs.takeUnless { exportingLogs },
                        trailing = if (exportingLogs) ({ CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }) else null,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IptvSyncSettings(
    state: IptvSettingsState,
    onBack: () -> Unit,
    onInterval: (Int) -> Unit,
    onSync: (String) -> Unit,
) {
    var showFrequency by remember { mutableStateOf(false) }
    val frequencyText = when (state.syncIntervalMinutes) { 180 -> "Cada 3 horas"; 360 -> "Cada 6 horas"; 720 -> "Cada 12 horas"; 1440 -> "Cada 24 horas"; else -> "Solo manual" }
    Scaffold(
        topBar = { TopAppBar(title = { Text("Sincronización", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)) }, navigationIcon = { IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.cd_back)) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)) },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 16.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            item { SettingsGroup(title = "Actualización automática") {
                SettingsItem(icon = painterResource(R.drawable.ic_schedule), title = "Frecuencia", subtitle = frequencyText, onClick = { showFrequency = true })
                state.activeAccountId?.let { id -> state.lastSyncByAccount[id]?.takeIf { it > 0 }?.let { time -> SettingsDivider(); SettingsItem(icon = painterResource(R.drawable.ic_calendar), title = "Última sincronización", subtitle = DateFormat.getDateTimeInstance().format(Date(time))) } }
            } }
            item { SettingsGroup(title = "Sincronización manual") {
                listOf(
                    Triple("Todo", R.drawable.ic_refresh, "Actualiza canales, guía, películas y series"),
                    Triple("TV", R.drawable.ic_live_tv_nav, "Actualiza canales y categorías de televisión"),
                    Triple("Películas", R.drawable.ic_movie, "Actualiza el catálogo y categorías de películas"),
                    Triple("Series", R.drawable.ic_book_series, "Actualiza el catálogo y categorías de series"),
                    Triple("EPG", R.drawable.ic_calendar, "Descarga y reemplaza la guía de programación"),
                ).forEachIndexed { index, item ->
                    if (index > 0) SettingsDivider()
                    SettingsItem(icon = painterResource(item.second), title = "Sincronizar ${item.first.lowercase()}", subtitle = if (state.syncOperation == item.first) state.syncProgressText ?: "Sincronizando…" else item.third, onClick = if (state.syncOperation == null) ({ onSync(item.first) }) else null, trailing = if (state.syncOperation == item.first && state.syncProgress == null) ({ CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }) else null)
                }
            } }
            if (state.syncOperation != null && state.syncProgress != null) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(progress = { state.syncProgress }, modifier = Modifier.fillMaxWidth())
                    Text(state.syncProgressText.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (showFrequency) AlertDialog(
        onDismissRequest = { showFrequency = false }, title = { Text("Frecuencia de actualización") },
        text = { Column { listOf(180 to "Cada 3 horas", 360 to "Cada 6 horas (recomendado)", 720 to "Cada 12 horas", 1440 to "Cada 24 horas", 0 to "Solo manual").forEach { option -> TextButton(onClick = { onInterval(option.first); showFrequency = false }, modifier = Modifier.fillMaxWidth()) { Text(option.second, modifier = Modifier.fillMaxWidth()) } } } },
        confirmButton = {}, dismissButton = { TextButton(onClick = { showFrequency = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun IptvAccountProfileHeader(
    relation: IptvAccountWithRelations,
    modifier: Modifier = Modifier,
    onControlPanelClick: () -> Unit,
) {
    val account = relation.account
    Column(modifier = modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Text(account.username.take(1).uppercase(), style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        Text(account.username, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(50), modifier = Modifier.height(32.dp)) {
                Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(R.drawable.ic_server), null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(account.name, style = MaterialTheme.typography.labelLarge)
                    account.subscriptionStatus?.takeIf(String::isNotBlank)?.let { status ->
                        VerticalDivider(Modifier.height(12.dp))
                        Text(status, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onControlPanelClick),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_admin_panel_settings), stringResource(R.string.cd_control_panel), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IptvAccountsSettings(
    state: IptvSettingsState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onActivate: (String) -> Unit,
    onSync: (String) -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val playerOffset = LocalPlayerOffset.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cuentas Xtream Codes", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.cd_back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                modifier = Modifier.padding(bottom = playerOffset),
                shape = RoundedCornerShape(16.dp),
            ) { Icon(painterResource(R.drawable.ic_add), "Añadir cuenta") }
        },
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val activeAccount = state.accounts.firstOrNull { it.account.id == state.activeAccountId }
        val savedAccounts = state.accounts.filter { it.account.id != state.activeAccountId }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(layoutDirection) + 16.dp,
                top = padding.calculateTopPadding() + 16.dp,
                end = padding.calculateEndPadding(layoutDirection) + 16.dp,
                bottom = max(padding.calculateBottomPadding(), playerOffset) + 100.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (activeAccount != null) {
                item(key = "header_active") { SectionHeader("Cuenta activa") }
                item(key = activeAccount.account.id) {
                    IptvAccountCard(activeAccount, true, state, onActivate, onSync, onEdit, onDelete)
                }
            }
            if (savedAccounts.isNotEmpty()) {
                item(key = "header_saved") {
                    SectionHeader(
                        "Cuentas guardadas",
                        if (activeAccount != null) Modifier.padding(top = 8.dp) else Modifier,
                    )
                }
            }
            items(savedAccounts, key = { it.account.id }) { relation ->
                IptvAccountCard(relation, false, state, onActivate, onSync, onEdit, onDelete)
            }
            if (state.accounts.isEmpty()) item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    Text("No hay cuentas Xtream Codes", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun IptvAccountCard(
    relation: IptvAccountWithRelations,
    active: Boolean,
    state: IptvSettingsState,
    onActivate: (String) -> Unit,
    onSync: (String) -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val account = relation.account
    val busy = state.busyAccountId == account.id
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_server), null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(account.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(relation.addresses.firstOrNull()?.normalizedUrl.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (busy) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                else AccountOptionsMenu(onEdit = { onEdit(account.id) }, onDelete = { onDelete(account.id) })
            }
            account.subscriptionStatus?.let { Text("Estado: $it", style = MaterialTheme.typography.labelMedium) }
            state.lastSyncByAccount[account.id]?.takeIf { it > 0 }?.let {
                Text("Última sincronización: ${DateFormat.getDateTimeInstance().format(Date(it))}", style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!active) TextButton(onClick = { onActivate(account.id) }, enabled = !busy) { Text("Usar") }
                TextButton(onClick = { onSync(account.id) }, enabled = !busy) { Text("Sincronizar") }
            }
        }
    }
}

@Composable
private fun AccountOptionsMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(28.dp)) { Icon(painterResource(R.drawable.ic_dots_vertical), stringResource(R.string.cd_server_options), modifier = Modifier.size(20.dp)) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, shape = RoundedCornerShape(12.dp)) {
            DropdownMenuItem(text = { Text(stringResource(R.string.title_edit_server)) }, onClick = { expanded = false; onEdit() }, leadingIcon = { Icon(painterResource(R.drawable.ic_edit), null, modifier = Modifier.size(20.dp)) })
            DropdownMenuItem(text = { Text(stringResource(R.string.cd_delete_server), color = MaterialTheme.colorScheme.error) }, onClick = { expanded = false; onDelete() }, leadingIcon = { Icon(painterResource(R.drawable.ic_delete), null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) })
        }
    }
}

@Composable
private fun SettingsDetailPlaceholder() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Selecciona una opción", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
