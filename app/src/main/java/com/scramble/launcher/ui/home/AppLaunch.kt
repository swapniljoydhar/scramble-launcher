package com.scramble.launcher.ui.home

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserManager
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.domain.model.AppInfo
import kotlinx.coroutines.launch

/**
 * Launches an app through LauncherApps when possible (work-profile aware), with a
 * plain-launch-intent fallback. Opening an app clears its held-notification metadata so
 * the unread dot and the digest stay truthful.
 */
fun launchApp(context: Context, app: AppInfo) {
    val component = app.componentName?.let { runCatching { ComponentName.unflattenFromString(it) }.getOrNull() }
    val launcherApps = context.getSystemService(LauncherApps::class.java)
    if (component != null && launcherApps != null) {
        val userManager = context.getSystemService(UserManager::class.java)
        val currentUser = Process.myUserHandle()
        val targetUser = if (app.isWorkProfile) {
            userManager?.userProfiles?.firstOrNull { it != currentUser }
        } else currentUser
        if (targetUser != null) {
            val started = runCatching {
                launcherApps.startMainActivity(component, targetUser, null, null)
            }.isSuccess
            if (started) {
                clearNotificationMetadata(context, app.packageName)
                return
            }
        }
    }
    val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
        ?: component?.let {
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setComponent(it)
            }
        }
    val started = launch?.let {
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(it) }.isSuccess
    } ?: false
    if (started) clearNotificationMetadata(context, app.packageName)
}

private fun clearNotificationMetadata(context: Context, packageName: String) {
    val app = context.applicationContext as? ScrambleApplication ?: return
    app.getIoScope().launch {
        app.getDatabase().notificationMetadataDao().clearMetadata(packageName)
    }
}
