package com.scramble.launcher.data.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.UserHandle

/** Shares each profile's launcher activity query between app discovery and icon rendering. */
object LauncherActivityCatalog {
    private val activitiesByProfile = mutableMapOf<UserHandle, List<LauncherActivityInfo>>()

    @Synchronized
    fun getActivities(context: Context, profile: UserHandle): List<LauncherActivityInfo> {
        activitiesByProfile[profile]?.let { return it }
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        return launcherApps.getActivityList(null, profile).also { activitiesByProfile[profile] = it }
    }

    fun findActivity(
        context: Context,
        profile: UserHandle,
        packageName: String,
        componentName: ComponentName?
    ): LauncherActivityInfo? {
        val activities = getActivities(context, profile)
        return activities.firstOrNull {
            it.applicationInfo.packageName == packageName &&
                (componentName == null || it.componentName == componentName)
        } ?: activities.firstOrNull { it.applicationInfo.packageName == packageName }
    }

    @Synchronized
    fun invalidateAll() {
        activitiesByProfile.clear()
    }
}
