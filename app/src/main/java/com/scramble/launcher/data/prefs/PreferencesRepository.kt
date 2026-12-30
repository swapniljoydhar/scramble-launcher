package com.scramble.launcher.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.scramble.launcher.domain.geometry.GeometryEngine.Handedness
import com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture
import com.scramble.launcher.domain.geometry.SessionManager.SessionMode
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

private const val PREFS_NAME = "scramble_prefs"

class PreferencesRepository(private val sharedPrefs: SharedPreferences) {

    companion object {
        @Volatile private var INSTANCE: PreferencesRepository? = null

        fun getInstance(context: Context): PreferencesRepository {
            return INSTANCE ?: synchronized(this) {
                val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val instance = PreferencesRepository(sharedPrefs)
                INSTANCE = instance
                instance
            }
        }

        fun createForTest(context: Context): PreferencesRepository {
            val sharedPrefs = context.getSharedPreferences(PREFS_NAME + "_test", Context.MODE_PRIVATE)
            return PreferencesRepository(sharedPrefs)
        }
    }

    // Keys
    private val HANDEDNESS_KEY = "handedness"
    private val ANCHORS_KEY = "anchors"
    private val DOCK_APPS_KEY = "dock_apps"
    private val DIALS_KEY = "dials"
    private val SESSION_MODE_KEY = "session_mode"
    private val DRAWER_GESTURE_KEY = "drawer_gesture"
    private val GRAYSCALE_ENABLED_KEY = "grayscale_enabled"
    private val QUIET_ENABLED_KEY = "quiet_enabled"
    private val ICON_PACK_KEY = "icon_pack"
    private val ICON_PACK_PACKAGE_KEY = "icon_pack_package"
    private val ICON_SIZE_KEY = "icon_size_dp"
    private val TIME_24H_KEY = "time_use_24h"
    private val QUIET_OPT_IN_PACKAGES_KEY = "quiet_opt_in_packages"
    private val ONBOARDING_COMPLETED_KEY = "onboarding_completed"

    private val json = Json { ignoreUnknownKeys = true }

    private val _handedness = MutableStateFlow(
        Handedness.valueOf(sharedPrefs.getString(HANDEDNESS_KEY, "RIGHT") ?: "RIGHT")
    )
    val handedness: Flow<Handedness> = _handedness

    private val _anchors = MutableStateFlow(
        json.decodeFromString<List<Anchor>>(sharedPrefs.getString(ANCHORS_KEY, "[]") ?: "[]")
    )
    val anchors: Flow<List<Anchor>> = _anchors

    private val _dockApps = MutableStateFlow(
        json.decodeFromString<List<String>>(sharedPrefs.getString(DOCK_APPS_KEY, "[]") ?: "[]")
    )
    val dockApps: Flow<List<String>> = _dockApps

    fun hasDockAppsConfiguration(): Boolean = sharedPrefs.contains(DOCK_APPS_KEY)

    private val _dials = MutableStateFlow(
        json.decodeFromString<Map<String, AppDial>>(sharedPrefs.getString(DIALS_KEY, "{}") ?: "{}")
    )
    val dials: Flow<Map<String, AppDial>> = _dials

    private val _sessionMode = MutableStateFlow(
        SessionMode.valueOf(sharedPrefs.getString(SESSION_MODE_KEY, "SCREEN_ON") ?: "SCREEN_ON")
    )
    val sessionMode: Flow<SessionMode> = _sessionMode

    private val _drawerGesture = MutableStateFlow(
        DrawerGesture.valueOf(sharedPrefs.getString(DRAWER_GESTURE_KEY, "SWIPE_UP") ?: "SWIPE_UP")
    )
    val drawerGesture: Flow<DrawerGesture> = _drawerGesture

    private val _grayscaleEnabled = MutableStateFlow(sharedPrefs.getBoolean(GRAYSCALE_ENABLED_KEY, false))
    val grayscaleEnabled: Flow<Boolean> = _grayscaleEnabled

    private val _quietEnabled = MutableStateFlow(sharedPrefs.getBoolean(QUIET_ENABLED_KEY, false))
    val quietEnabled: Flow<Boolean> = _quietEnabled

    private val _iconPack = MutableStateFlow(sharedPrefs.getString(ICON_PACK_KEY, "") ?: "")
    val iconPack: Flow<String> = _iconPack
    private val _iconPackPackage = MutableStateFlow(sharedPrefs.getString(ICON_PACK_PACKAGE_KEY, "") ?: "")
    val iconPackPackage: Flow<String> = _iconPackPackage
    private val _iconSizeDp = MutableStateFlow(sharedPrefs.getInt(ICON_SIZE_KEY, 48).coerceIn(40, 72))
    val iconSizeDp: Flow<Int> = _iconSizeDp

    private val _timeUse24h = MutableStateFlow(sharedPrefs.getBoolean(TIME_24H_KEY, true))
    val timeUse24h: Flow<Boolean> = _timeUse24h

    private val _quietOptInPackages = MutableStateFlow(
        json.decodeFromString<List<String>>(sharedPrefs.getString(QUIET_OPT_IN_PACKAGES_KEY, "[]") ?: "[]").toSet()
    )
    val quietOptInPackages: Flow<Set<String>> = _quietOptInPackages

    private val _hasCompletedOnboarding = MutableStateFlow(sharedPrefs.getBoolean(ONBOARDING_COMPLETED_KEY, false))
    val hasCompletedOnboarding: Flow<Boolean> = _hasCompletedOnboarding

    suspend fun setHandedness(handedness: Handedness) {
        sharedPrefs.edit().putString(HANDEDNESS_KEY, handedness.name).apply()
        _handedness.value = handedness
    }

    suspend fun setAnchors(anchors: List<Anchor>) {
        sharedPrefs.edit().putString(ANCHORS_KEY, json.encodeToString(anchors)).apply()
        _anchors.value = anchors
    }

    suspend fun setDockApps(packageNames: List<String>) {
        val safePackages = packageNames.distinct().take(5)
        sharedPrefs.edit().putString(DOCK_APPS_KEY, json.encodeToString(safePackages)).apply()
        _dockApps.value = safePackages
    }

    suspend fun initializeDockAppsIfMissing(defaultPackages: List<String>) {
        if (!hasDockAppsConfiguration()) setDockApps(defaultPackages)
    }

    suspend fun setDial(packageName: String, dial: AppDial) {
        sharedPrefs.edit().putString(DIALS_KEY, json.encodeToString(
            json.decodeFromString<Map<String, AppDial>>(sharedPrefs.getString(DIALS_KEY, "{}") ?: "{}").toMutableMap().apply { put(packageName, dial) }
        )).apply()
        _dials.value = json.decodeFromString<Map<String, AppDial>>(sharedPrefs.getString(DIALS_KEY, "{}") ?: "{}")
    }

    suspend fun setSessionMode(mode: SessionMode) {
        sharedPrefs.edit().putString(SESSION_MODE_KEY, mode.name).apply()
        _sessionMode.value = mode
    }

    suspend fun setDrawerGesture(gesture: DrawerGesture) {
        sharedPrefs.edit().putString(DRAWER_GESTURE_KEY, gesture.name).apply()
        _drawerGesture.value = gesture
    }

    suspend fun setGrayscaleEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean(GRAYSCALE_ENABLED_KEY, enabled).apply()
        _grayscaleEnabled.value = enabled
    }

    suspend fun setQuietEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean(QUIET_ENABLED_KEY, enabled).apply()
        _quietEnabled.value = enabled
    }

    suspend fun setIconPack(pack: String) {
        sharedPrefs.edit().putString(ICON_PACK_KEY, pack).apply()
        _iconPack.value = pack
    }

    suspend fun setIconPackPackage(packageName: String) {
        sharedPrefs.edit().putString(ICON_PACK_PACKAGE_KEY, packageName).apply()
        _iconPackPackage.value = packageName
    }

    suspend fun setIconSizeDp(size: Int) {
        val safeSize = size.coerceIn(40, 72)
        sharedPrefs.edit().putInt(ICON_SIZE_KEY, safeSize).apply()
        _iconSizeDp.value = safeSize
    }

    suspend fun setTimeUse24h(use24h: Boolean) {
        sharedPrefs.edit().putBoolean(TIME_24H_KEY, use24h).apply()
        _timeUse24h.value = use24h
    }

    suspend fun setQuietOptInPackages(packages: Set<String>) {
        sharedPrefs.edit().putString(QUIET_OPT_IN_PACKAGES_KEY, json.encodeToString(packages.toList())).apply()
        _quietOptInPackages.value = packages
    }

    suspend fun addQuietOptInPackage(packageName: String) {
        sharedPrefs.edit().putString(QUIET_OPT_IN_PACKAGES_KEY, json.encodeToString(
            json.decodeFromString<List<String>>(sharedPrefs.getString(QUIET_OPT_IN_PACKAGES_KEY, "[]") ?: "[]").toMutableSet().apply { add(packageName) }.toList()
        )).apply()
        _quietOptInPackages.value = json.decodeFromString<List<String>>(sharedPrefs.getString(QUIET_OPT_IN_PACKAGES_KEY, "[]") ?: "[]").toSet()
    }

    suspend fun removeQuietOptInPackage(packageName: String) {
        sharedPrefs.edit().putString(QUIET_OPT_IN_PACKAGES_KEY, json.encodeToString(
            json.decodeFromString<List<String>>(sharedPrefs.getString(QUIET_OPT_IN_PACKAGES_KEY, "[]") ?: "[]").toMutableSet().apply { remove(packageName) }.toList()
        )).apply()
        _quietOptInPackages.value = json.decodeFromString<List<String>>(sharedPrefs.getString(QUIET_OPT_IN_PACKAGES_KEY, "[]") ?: "[]").toSet()
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        sharedPrefs.edit().putBoolean(ONBOARDING_COMPLETED_KEY, completed).apply()
        _hasCompletedOnboarding.value = completed
    }
}
