package com.scramble.launcher.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.content.Context
import android.content.ComponentName
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.scramble.launcher.data.icons.IconPackManager
import com.scramble.launcher.data.icons.LauncherActivityCatalog
import com.scramble.launcher.domain.model.AppInfo

private object AppIconCache {
    private val bitmaps = object : LruCache<String, Bitmap>(8 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun getOrLoad(key: String, load: () -> Bitmap?): Bitmap? =
        bitmaps.get(key) ?: load()?.also { bitmap ->
            if (!bitmap.isRecycled) bitmaps.put(key, bitmap)
        }
}

@Composable
fun AppIcon(
    app: AppInfo,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    label: String = "",
    showLabel: Boolean = false,
    grayscale: Boolean = false,
    labelColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    iconPack: String = "",
    iconPackPackage: String = "",
    hasNotificationDot: Boolean = false,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    val context = LocalContext.current
    val iconPackManager = remember(context) { IconPackManager.getInstance(context) }
    val iconShape: Shape? = when (iconPack) {
        "round" -> CircleShape
        "square" -> RectangleShape
        "squircle" -> RoundedCornerShape(28.dp)
        else -> null
    }
    val colorFilter: ColorFilter? = if (grayscale) {
        ColorMatrixColorFilter(ColorMatrix(floatArrayOf(
            0.3f, 0.59f, 0.11f, 0f, 0f,
            0.3f, 0.59f, 0.11f, 0f, 0f,
            0.3f, 0.59f, 0.11f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )))
    } else null

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        app.packageName,
        app.componentName,
        app.isWorkProfile,
        iconPackPackage
    ) {
        val bitmap = withContext(Dispatchers.IO) {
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
        value = bitmap?.asImageBitmap()
    }
    val renderedIcon = iconBitmap

    Column(
        modifier = modifier.width(size),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .padding(2.dp)
        ) {
            if (renderedIcon != null) {
                Image(
                    bitmap = renderedIcon,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize().then(
                        if (iconShape == null) Modifier else Modifier.clip(iconShape)
                    )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(size * 0.6f).align(Alignment.Center)
                    )
                }
            }
            
            // Notification dot
            if (hasNotificationDot) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(MaterialTheme.colorScheme.error, RoundedCornerShape(5.dp))
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                )
            }
        }

        if (showLabel && label.isNotBlank()) {
            Text(
                text = label,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                color = labelColor,
                fontWeight = FontWeight.Normal,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(
                        color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.65f),
                        blurRadius = 8f
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


private fun loadSystemAppIcon(context: Context, app: AppInfo): Bitmap? = runCatching {
    val userManager = context.getSystemService(android.os.UserManager::class.java)
    val currentUser = android.os.Process.myUserHandle()
    val targetUser = if (app.isWorkProfile) {
        userManager.userProfiles.firstOrNull { it != currentUser }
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
