package com.streamls.helionplay.ui.iptv

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamls.helionplay.R
import com.streamls.helionplay.data.models.iptv.IptvAccount
import com.streamls.helionplay.ui.components.LoadingButton
import com.streamls.helionplay.util.isInsecurePublicUrl

@Composable
internal fun XtreamServerAddressContent(
    serverUrl: String,
    error: String?,
    savedAccounts: List<IptvAccount>,
    accountAddresses: Map<String, String>,
    onUrlChange: (String) -> Unit,
    onConnect: () -> Unit,
    onAccountSelect: (IptvAccount) -> Unit,
) {
    var showAddServerInput by remember(savedAccounts) {
        mutableStateOf(savedAccounts.isEmpty())
    }
    XtreamLoginContainer {
        XtreamLoginHeader(connected = false, serverUrl = serverUrl)
        Spacer(Modifier.height(it))
        XtreamLoginError(error)
        XtreamInsecureBanner(serverUrl)
        if (savedAccounts.isNotEmpty() && !showAddServerInput) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.login_saved_servers), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showAddServerInput = true }) {
                    Icon(painterResource(R.drawable.ic_plus), null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.login_add_new_server))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                savedAccounts.forEach { account ->
                    SavedXtreamAccountCard(
                        account = account,
                        address = accountAddresses[account.id].orEmpty(),
                        onClick = { onAccountSelect(account) },
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = serverUrl,
                onValueChange = onUrlChange,
                placeholder = { Text(stringResource(R.string.xtream_server_url_placeholder)) },
                label = { Text(stringResource(R.string.login_server_url_label)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_link_rotated), null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onConnect() }),
                modifier = Modifier.fillMaxWidth(),
                colors = loginFieldColors(),
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onConnect,
                enabled = serverUrl.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(stringResource(R.string.login_btn_connect), style = MaterialTheme.typography.titleMedium) }
        }
        if (savedAccounts.isNotEmpty() && showAddServerInput) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { showAddServerInput = false }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.login_btn_cancel))
            }
        }
    }
}

@Composable
private fun SavedXtreamAccountCard(
    account: IptvAccount,
    address: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    account.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(account.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun XtreamWelcomeContent(
    serverUrl: String,
    username: String,
    password: String,
    error: String?,
    loading: Boolean,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    onSwitchServer: () -> Unit,
) {
    XtreamLoginContainer {
        XtreamLoginHeader(connected = true, serverUrl = serverUrl)
        TextButton(onClick = onSwitchServer) { Text(stringResource(R.string.login_switch_server)) }
        Spacer(Modifier.height(16.dp))
        XtreamLoginError(error)
        XtreamInsecureBanner(serverUrl)
        XtreamPasswordForm(username, password, loading, onUsernameChange, onPasswordChange, onLogin)
    }
}

@Composable
private fun XtreamLoginContainer(content: @Composable (spacing: androidx.compose.ui.unit.Dp) -> Unit) {
    val configuration = LocalConfiguration.current
    val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val top = if (landscape) 16.dp else 64.dp
    val bottom = if (landscape) 32.dp else 64.dp
    val spacing = if (landscape) 16.dp else 32.dp
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 550.dp).fillMaxSize().imePadding()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
            ) {
                Spacer(Modifier.height(top))
                content(spacing)
                Spacer(Modifier.height(bottom))
            }
        }
    }
}

@Composable
private fun XtreamLoginHeader(connected: Boolean, serverUrl: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (!connected) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(
                    painterResource(R.drawable.ic_launcher_monochrome), null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Conéctate a tu servidor Xtream Codes",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            Surface(
                shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.padding(bottom = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_server), null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        serverUrl.removePrefix("http://").removePrefix("https://"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                stringResource(R.string.login_welcome_back),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun XtreamPasswordForm(
    username: String,
    password: String,
    loading: Boolean,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var passwordVisible by remember { mutableStateOf(false) }
    val passwordFocus = remember { FocusRequester() }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedTextField(
            value = username, onValueChange = onUsernameChange,
            label = { Text(stringResource(R.string.login_username_label)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_user), null) },
            singleLine = true, shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { passwordFocus.requestFocus() }),
            modifier = Modifier.fillMaxWidth(), colors = loginFieldColors(),
        )
        OutlinedTextField(
            value = password, onValueChange = onPasswordChange,
            label = { Text(stringResource(R.string.login_password_label)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_lock_filled), null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(painterResource(if (passwordVisible) R.drawable.ic_visibility else R.drawable.ic_visibility_off), null)
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true, shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); onLogin() }),
            modifier = Modifier.fillMaxWidth().focusRequester(passwordFocus), colors = loginFieldColors(),
        )
        Spacer(Modifier.height(8.dp))
        LoadingButton(
            loading = loading,
            text = stringResource(R.string.login_btn_sign_in),
            onClick = onLogin,
            enabled = username.isNotBlank() && password.isNotBlank(),
        )
    }
}

@Composable
private fun XtreamLoginError(error: String?) {
    AnimatedVisibility(
        visible = error != null,
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
    ) {
        LoginBanner(error.orEmpty())
    }
}

@Composable
private fun XtreamInsecureBanner(serverUrl: String) {
    AnimatedVisibility(
        visible = isInsecurePublicUrl(serverUrl),
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
    ) { LoginBanner(stringResource(R.string.warning_http_insecure)) }
}

@Composable
private fun LoginBanner(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.padding(bottom = 16.dp).fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(12.dp))
            Text(
                message, color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun loginFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    focusedBorderColor = Color.Transparent,
    unfocusedBorderColor = Color.Transparent,
)
