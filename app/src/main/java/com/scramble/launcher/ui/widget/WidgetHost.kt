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
    modifier: Modifier = Modifier,
    onRemove: () -> Unit = {}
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
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f), CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove widget",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
