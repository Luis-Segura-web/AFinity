package com.streamls.helionplay.ui.settings.downloads

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streamls.helionplay.R
import com.streamls.helionplay.data.models.iptv.IptvDownloadStatus
import com.streamls.helionplay.navigation.LocalPlayerOffset
import com.streamls.helionplay.ui.components.SettingsDivider
import com.streamls.helionplay.ui.components.SettingsGroup
import com.streamls.helionplay.ui.components.SettingsItem
import com.streamls.helionplay.ui.components.SettingsSwitchItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IptvDownloadSettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IptvDownloadSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playerOffset = LocalPlayerOffset.current
    Scaffold(
        topBar = { TopAppBar(
            title = { Text(stringResource(R.string.pref_downloads_and_storage), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)) },
            navigationIcon = { IconButton(onClick = onBackClick) { Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.cd_back)) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        ) },
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxSize(),
    ) { padding ->
        val direction = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 16.dp,
                start = padding.calculateStartPadding(direction),
                end = padding.calculateEndPadding(direction),
                bottom = max(padding.calculateBottomPadding(), playerOffset) + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item { SettingsGroup(title = "Descargas") {
                SettingsSwitchItem(
                    title = "Descargar solo con Wi-Fi",
                    checked = state.wifiOnly,
                    onCheckedChange = viewModel::setWifiOnly,
                    icon = painterResource(R.drawable.ic_wifi),
                    subtitle = "Evita el uso de datos móviles",
                )
                SettingsDivider()
                SettingsItem(
                    icon = painterResource(R.drawable.ic_download), title = "Descargas simultáneas", subtitle = state.maxConcurrent.toString(),
                    trailing = { Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton({ viewModel.setMaxConcurrent(state.maxConcurrent - 1) }, enabled = state.maxConcurrent > 1) { Text("-") }
                        Text(state.maxConcurrent.toString(), fontWeight = FontWeight.Bold)
                        TextButton({ viewModel.setMaxConcurrent(state.maxConcurrent + 1) }, enabled = state.maxConcurrent < 3) { Text("+") }
                    } },
                )
            } }
            item { ImageCacheSettingsCard(
                state.imageCacheEnabled, state.imageCacheSizeMb.toFloat(),
                viewModel::setImageCacheEnabled, { viewModel.setImageCacheSizeMb(it.toInt()) },
                Modifier.padding(horizontal = 16.dp),
            ) }
            item { Text("CONTENIDO DESCARGADO", Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
            if (state.loading) item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            if (!state.loading && state.downloads.isEmpty()) item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Text("No hay descargas", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            items(state.downloads, key = { it.download.id }) { item ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_movie), null, Modifier.size(24.dp))
                        Text(item.title, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleSmall)
                        TextButton({ viewModel.remove(item) }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                    }
                    if (item.download.status == IptvDownloadStatus.DOWNLOADING.name || item.download.status == IptvDownloadStatus.QUEUED.name) {
                        val value = if (item.download.totalBytes > 0) item.download.downloadedBytes.toFloat() / item.download.totalBytes else 0f
                        LinearProgressIndicator(progress = { value.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    }
                    Text(item.download.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
