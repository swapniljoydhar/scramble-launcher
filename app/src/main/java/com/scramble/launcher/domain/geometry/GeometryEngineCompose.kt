package com.scramble.launcher.domain.geometry

import android.graphics.Insets
import android.view.WindowManager
import android.view.WindowInsets
import android.view.WindowInsets.Type
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * Screen metrics for [GeometryEngine]. Remembered against context, handedness and
 * configuration — the old version re-queried WindowManager on every recomposition.
 */
@Composable
fun rememberScreenMetrics(handedness: GeometryEngine.Handedness): GeometryEngine.ScreenMetrics {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, handedness, configuration) {
        val density = context.resources.displayMetrics.density
        val windowManager = context.getSystemService(WindowManager::class.java)
        val currentWindowMetrics = windowManager.currentWindowMetrics
        val bounds = currentWindowMetrics.bounds
        val systemBarsInsets: Insets = currentWindowMetrics.windowInsets
            .getInsets(Type.systemBars())
        GeometryEngine.ScreenMetrics(
            width = bounds.width(),
            height = bounds.height(),
            density = density,
            handedness = handedness,
            insets = GeometryEngine.Insets(
                top = systemBarsInsets.top,
                bottom = systemBarsInsets.bottom,
                left = systemBarsInsets.left,
                right = systemBarsInsets.right
            )
        )
    }
}
