package com.scramble.launcher.ui.theme

import android.graphics.Color as AndroidColor
import android.view.View
import android.view.Window
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography as M3Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrambleTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFFF9A7E),
            onPrimary = Color(0xFF421408),
            primaryContainer = Color(0xFF692817),
            onPrimaryContainer = Color(0xFFFFDBD0),
            secondary = Color(0xFF84D4CC),
            background = Color(0xFF101918),
            surface = Color(0xFF17211F),
            surfaceContainerLow = Color(0xFF1B2624),
            surfaceContainerHighest = Color(0xFF34413E),
            onSurface = Color(0xFFE5EFEB),
            onSurfaceVariant = Color(0xFFBBCAC5),
            error = Color(0xFFFFB4AB)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFB13E27),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF8DED6),
            onPrimaryContainer = Color(0xFF45180D),
            secondary = Color(0xFF176A66),
            background = Color(0xFFF2F5F2),
            surface = Color(0xFFFAFCF9),
            surfaceContainerLow = Color(0xFFEDF1ED),
            surfaceContainerHighest = Color(0xFFDCE5DF),
            onSurface = Color(0xFF17211E),
            onSurfaceVariant = Color(0xFF4F5D57),
            error = Color(0xFFBA1A1A)
        )
    }

    // Edge-to-edge
    SideEffect {
        val window: Window = (context as android.app.Activity).window
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
        val decorView = window.decorView
        decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        window.setDecorFitsSystemWindows(false)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = M3Typography(),
        content = content
    )
}
