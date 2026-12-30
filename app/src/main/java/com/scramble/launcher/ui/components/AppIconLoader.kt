package com.scramble.launcher.ui.components

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.scramble.launcher.data.icons.AppIconCache
import com.scramble.launcher.data.icons.IconPackManager
import com.scramble.launcher.data.icons.LauncherActivityCatalog
import com.scramble.launcher.domain.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads (and caches) an app's icon bitmap — the single source of icon truth. Every tile,
 * chip and list row in the app consumes this; nothing else loads icons.
 */
@Composable
fun rememberAppIcon(app: AppInfo, iconPackPackage: String): ImageBitmap? {
    val context = LocalContext.current
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        app.packageName,
        app.componentName,
        app.isWorkProfile,
        iconPackPackage
    ) {
        value = loadAppIcon(context, app, iconPackPackage)?.asImageBitmap()
    }
    return iconBitmap
}

/**
 * The single icon-loading path: cache key, icon-pack preference and system fallback live
 * here, so the composable above and [prefetchAppIcons] can never drift apart.
 */
internal suspend fun loadAppIcon(
    context: Context,
    app: AppInfo,
    iconPackPackage: String
): Bitmap? = withContext(Dispatchers.IO) {
    val iconPackManager = IconPackManager.getInstance(context)
    val key = listOf(
        app.packageName,
        app.componentName.orEmpty(),
        app.isWorkProfile.toString(),
        iconPackPackage,
        context.resources.displayMetrics.densityDpi.toString()
    ).joinToString("|")
    AppIconCache.getOrLoad(key) {
        val packIcon = if (iconPackPackage.isNotBlank()) {
            iconPackManager.loadIcon(iconPackPackage, app.packageName, app.componentName)
        } else null
        packIcon ?: loadSystemAppIcon(context, app)
    }
}

/**
 * Warms the cache for a batch of apps off the UI thread. The home screen calls this
 * shortly after its first frame, so swiping across pages never waits on a bitmap load.
 */
internal suspend fun prefetchAppIcons(
    context: Context,
    apps: List<AppInfo>,
    iconPackPackage: String
) {
    apps.forEach { app -> runCatching { loadAppIcon(context, app, iconPackPackage) } }
}

private fun loadSystemAppIcon(context: Context, app: AppInfo): Bitmap? = runCatching {
    val userManager = context.getSystemService(android.os.UserManager::class.java)
    val currentUser = android.os.Process.myUserHandle()
    val targetUser = if (app.isWorkProfile) {
        userManager?.userProfiles?.firstOrNull { it != currentUser }
    } else currentUser
    val component = app.componentName?.let(ComponentName::unflattenFromString)
    val profileIcon = targetUser?.let { user ->
        LauncherActivityCatalog.findActivity(context, user, app.packageName, component)
            ?.getIcon(context.resources.displayMetrics.densityDpi)
    }
    val drawable = profileIcon ?: if (app.isWorkProfile) null
        else context.packageManager.getApplicationIcon(app.packageName)
    drawable?.let {
        val width = it.intrinsicWidth.takeIf { value -> value > 0 } ?: 108
        val height = it.intrinsicHeight.takeIf { value -> value > 0 } ?: 108
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            it.setBounds(0, 0, bitmap.width, bitmap.height)
            it.draw(Canvas(bitmap))
        }
    }
}.getOrNull()
