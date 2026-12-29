package com.scramble.launcher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * The single theme entry point. Dark mode follows the system (the old build always rendered
 * light and shipped a dead dark palette). Edge-to-edge lives in each activity via
 * enableEdgeToEdge(), not in a theme SideEffect — no deprecated systemUiVisibility casts here.
 */
@Composable
fun ScrambleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ScrambleDarkColors else ScrambleLightColors
    CompositionLocalProvider(
        LocalScrambleGlass provides if (darkTheme) GlassDark else GlassLight
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScrambleTypography,
            shapes = ScrambleShapes,
            content = content
        )
    }
}
