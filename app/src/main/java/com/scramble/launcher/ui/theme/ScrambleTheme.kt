package com.scramble.launcher.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * The single theme entry point. Dark mode follows the system (the old build always rendered
 * light and shipped a dead dark palette). Edge-to-edge lives in each activity via
 * enableEdgeToEdge(), not in a theme SideEffect — no deprecated systemUiVisibility casts here.
 */
@Composable
fun ScrambleTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val isDark = darkTheme ?: rememberWallpaperBrightness()
    val colorScheme = if (isDark) ScrambleDarkColors else ScrambleLightColors
    CompositionLocalProvider(
        LocalScrambleGlass provides if (isDark) GlassDark else GlassLight
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScrambleTypography,
            shapes = ScrambleShapes,
            content = content
        )
    }
}

/** Wallpaper luminance picks the glass and text ramp; System mode is the safe fallback. */
@Composable
private fun rememberWallpaperBrightness(): Boolean {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    var dark by remember(context) { mutableStateOf(systemDark) }

    DisposableEffect(context, systemDark) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            dark = systemDark
            onDispose { }
        } else {
            val manager = WallpaperManager.getInstance(context)
            fun update(colors: WallpaperColors?) {
                dark = if (colors == null) {
                    systemDark
                } else {
                    colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT == 0
                }
            }
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if (which and WallpaperManager.FLAG_SYSTEM != 0) update(colors)
            }
            update(manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
            manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            onDispose { manager.removeOnColorsChangedListener(listener) }
        }
    }
    return dark
}
