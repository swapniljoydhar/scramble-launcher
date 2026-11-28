package com.scramble.launcher.domain.geometry

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import android.graphics.Insets
import android.view.WindowManager
import android.view.WindowInsets
import android.view.WindowInsets.Type

@Composable
fun rememberScreenMetrics(handedness: GeometryEngine.Handedness): GeometryEngine.ScreenMetrics {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    
    // Get system window insets via WindowManager (API 30+)
    val windowManager = context.getSystemService(WindowManager::class.java)
    val currentWindowMetrics = windowManager.currentWindowMetrics
    val bounds = currentWindowMetrics.bounds
    val windowInsets = currentWindowMetrics.windowInsets
    val systemBarsInsets: Insets = windowInsets.getInsets(Type.systemBars())
    
    return GeometryEngine.ScreenMetrics(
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