package com.scramble.launcher.data.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.UserHandle

/** Shares each profile's launcher activity query between app discovery and icon rendering. */
object LauncherActivityCatalog {
    private val activitiesByProfile = mutableMapOf<UserHandle, List<LauncherActivityInfo>>()
    private val firstByPackage = mutableMapOf<UserHandle, Map<String, LauncherActivityInfo>>()
    private val byComponent = mutableMapOf<UserHandle, Map<String, LauncherActivityInfo>>()

    @Synchronized
    fun getActivities(context: Context, profile: UserHandle): List<LauncherActivityInfo> {
        activitiesByProfile[profile]?.let { return it }
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        val activities = launcherApps.getActivityList(null, profile)
        // Index both lookups so icon rendering is O(1) per icon instead of scanning every
        // activity; first-wins keeps the original firstOrNull semantics for package lookups.
        val packageIndex = HashMap<String, LauncherActivityInfo>()
        val componentIndex = HashMap<String, LauncherActivityInfo>()
        activities.forEach { activity ->
            packageIndex.putIfAbsent(activity.applicationInfo.packageName, activity)
            componentIndex.putIfAbsent(activity.componentName.flattenToString(), activity)
        }
        activitiesByProfile[profile] = activities
        firstByPackage[profile] = packageIndex
        byComponent[profile] = componentIndex
        return activities
    }

    fun findActivity(
        context: Context,
        profile: UserHandle,
        packageName: String,
        componentName: ComponentName?
    ): LauncherActivityInfo? {
        val activities = getActivities(context, profile)
        if (componentName != null) {
            byComponent[profile]?.get(componentName.flattenToString())?.let { return it }
        }
        return firstByPackage[profile]?.get(packageName)
            ?: activities.firstOrNull { it.applicationInfo.packageName == packageName }
    }

    @Synchronized
    fun invalidateAll() {
        activitiesByProfile.clear()
        firstByPackage.clear()
        byComponent.clear()
    }
}
