package com.scramble.launcher.ui.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class WidgetHostController(private val context: Context) {
    private val appWidgetManager = AppWidgetManager.getInstance(context)
    private val appWidgetHost = AppWidgetHost(context, WIDGET_HOST_ID)
    private val preferences = context.getSharedPreferences("scramble_widgets", Context.MODE_PRIVATE)
    private val allocatedIds = preferences.getStringSet("allocated_ids", emptySet())
        .orEmpty().mapNotNullTo(mutableSetOf()) { it.toIntOrNull() }

    companion object {
        const val WIDGET_HOST_ID = 1024
    }

    fun startListening() = appWidgetHost.startListening()

    fun stopListening() = appWidgetHost.stopListening()

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId().also {
        allocatedIds.add(it)
        persistIds()
    }

    fun deleteWidgetId(appWidgetId: Int) {
        appWidgetHost.deleteAppWidgetId(appWidgetId)
        allocatedIds.remove(appWidgetId)
        preferences.edit().remove("page_$appWidgetId").apply()
        persistIds()
    }

    fun getWidgetHostView(appWidgetId: Int, providerInfo: AppWidgetProviderInfo): AppWidgetHostView =
        appWidgetHost.createView(context, appWidgetId, providerInfo)

    fun bindWidget(appWidgetId: Int, providerInfo: AppWidgetProviderInfo): Boolean =
        appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, providerInfo.provider)

    fun getInstalledProviders(): List<AppWidgetProviderInfo> = appWidgetManager.getInstalledProviders()

    fun requestBindPermission(widgetAppWidgetId: Int, provider: ComponentName): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetAppWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }

    fun requestConfigure(widgetAppWidgetId: Int, providerInfo: AppWidgetProviderInfo): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = providerInfo.configure
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetAppWidgetId)
        }

    fun getAllocatedIds(): Set<Int> = allocatedIds.toSet()

    fun getWidgetPage(appWidgetId: Int): Int = preferences.getInt("page_$appWidgetId", 0)

    fun setWidgetPage(appWidgetId: Int, page: Int) {
        preferences.edit().putInt("page_$appWidgetId", page.coerceAtLeast(0)).apply()
    }

    private fun persistIds() {
        preferences.edit().putStringSet("allocated_ids", allocatedIds.map(Int::toString).toSet()).apply()
    }
}

@Composable
fun WidgetHost(
    widgetId: Int,
    controller: WidgetHostController,
    page: Int,
    modifier: Modifier = Modifier,
    onRemove: () -> Unit = {},
    onMoveToPage: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    var hostView by remember(widgetId) { mutableStateOf<AppWidgetHostView?>(null) }

    LaunchedEffect(widgetId) {
        val provider = AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId)
        if (provider != null) {
            hostView = controller.getWidgetHostView(widgetId, provider)
        }
    }

    val view = hostView
    if (view != null) {
        Box(modifier = modifier.fillMaxWidth()) {
            AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
            // Quiet removal affordance: a small glass circle, theme-aware — not a floating
            // stock button shouting over the widget.
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetAction(
                    description = "Move widget to previous page",
                    enabled = page > 0,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    onClick = { onMoveToPage(page - 1) }
                )
                androidx.compose.material3.Text(
                    text = "${page + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f), CircleShape)
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                )
                WidgetAction(
                    description = "Move widget to next page",
                    enabled = true,
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = { onMoveToPage(page + 1) }
                )
                WidgetAction(
                    description = "Remove widget",
                    enabled = true,
                    icon = Icons.Filled.Close,
                    onClick = onRemove
                )
            }
        }
    }
}

@Composable
private fun WidgetAction(
    description: String,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(2.dp)
            .size(30.dp)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.84f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.45f),
                    modifier = Modifier.size(18.dp)
                )
    }
}
