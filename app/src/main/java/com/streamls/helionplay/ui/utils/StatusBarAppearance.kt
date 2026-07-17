package com.streamls.helionplay.ui.utils

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat

@Composable
fun StatusBarAppearance(useDarkIcons: Boolean) {
    val activity = LocalContext.current as? Activity ?: return
    val defaultDarkIcons = MaterialTheme.colorScheme.background.luminance() > 0.5f

    DisposableEffect(activity, useDarkIcons, defaultDarkIcons) {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.isAppearanceLightStatusBars = useDarkIcons
        onDispose { controller.isAppearanceLightStatusBars = defaultDarkIcons }
    }
}
