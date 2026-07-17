package com.streamls.helionplay

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.streamls.helionplay.data.repository.PreferencesRepository
import com.streamls.helionplay.ui.iptv.IptvRootScreen
import com.streamls.helionplay.ui.settings.IptvSettingsScreen
import com.streamls.helionplay.ui.xtream.login.XtreamLoginScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.streamls.helionplay.navigation.Destination
import com.streamls.helionplay.ui.theme.AFinityTheme
import com.streamls.helionplay.ui.theme.ThemeMode
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var preferencesRepository: PreferencesRepository

    private val showNotificationRationale = MutableStateFlow(false)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (!isGranted) {
                lifecycleScope.launch {
                    preferencesRepository.setNotificationPermissionDeclined(true)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        WindowCompat.setDecorFitsSystemWindows(window, false)

        splashScreen.setKeepOnScreenCondition { false }

        setContent {
            @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
            val windowSize = calculateWindowSizeClass(this)
            val themeMode by
                preferencesRepository
                    .getThemeModeFlow()
                    .collectAsStateWithLifecycle(initialValue = "SYSTEM")
            val dynamicColors by
                preferencesRepository
                    .getDynamicColorsFlow()
                    .collectAsStateWithLifecycle(initialValue = true)

            val appFont by
                preferencesRepository
                    .getAppFontFlow()
                    .collectAsStateWithLifecycle(initialValue = "DEFAULT")
            AFinityTheme(themeMode = themeMode, dynamicColor = dynamicColors, appFont = appFont) {
                val windowInsetsController =
                    WindowCompat.getInsetsController(window, window.decorView)
                val mode = ThemeMode.fromString(themeMode)
                val systemInDarkTheme = isSystemInDarkTheme()

                val isLightTheme =
                    when (mode) {
                        ThemeMode.SYSTEM -> !systemInDarkTheme
                        ThemeMode.LIGHT -> true
                        ThemeMode.DARK,
                        ThemeMode.AMOLED -> false
                    }

                windowInsetsController.isAppearanceLightStatusBars = isLightTheme
                windowInsetsController.isAppearanceLightNavigationBars = isLightTheme

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    MainContent(modifier = Modifier.fillMaxSize())
                }

                val showRationale by showNotificationRationale.collectAsStateWithLifecycle()
                if (showRationale) {
                    AlertDialog(
                        onDismissRequest = {
                            showNotificationRationale.value = false
                            lifecycleScope.launch {
                                preferencesRepository.setNotificationPermissionDeclined(true)
                            }
                        },
                        title = { Text(stringResource(R.string.notification_permission_title)) },
                        text = { Text(stringResource(R.string.notification_permission_message)) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showNotificationRationale.value = false
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                }
                            ) {
                                Text(stringResource(R.string.notification_permission_yes))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showNotificationRationale.value = false
                                    lifecycleScope.launch {
                                        preferencesRepository.setNotificationPermissionDeclined(
                                            true
                                        )
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.notification_permission_no))
                            }
                        },
                    )
                }
            }
        }
        lifecycleScope.launch {
            val alreadyGranted =
                ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            val declined = preferencesRepository.getNotificationPermissionDeclined()
            if (!alreadyGranted && !declined) {
                showNotificationRationale.value = true
            }
        }

    }

}

@Composable
private fun MainContent(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Destination.HOME.route,
        modifier = modifier,
    ) {
        composable(Destination.HOME.route) {
            IptvRootScreen(
                onSettingsClick = { navController.navigate(Destination.SETTINGS_ROUTE) },
            )
        }
        composable(Destination.SETTINGS_ROUTE) {
            IptvSettingsScreen(
                onBackClick = { navController.popBackStack() },
                onAddAccount = { navController.navigate(Destination.XTREAM_LOGIN_ROUTE) },
            )
        }
        composable(Destination.XTREAM_LOGIN_ROUTE) {
            XtreamLoginScreen(
                onBackClick = { navController.popBackStack() },
                onLoginSuccess = { navController.popBackStack() },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

sealed class AuthenticationState {
    object Loading : AuthenticationState()
    object Authenticated : AuthenticationState()
    object NotAuthenticated : AuthenticationState()
}
