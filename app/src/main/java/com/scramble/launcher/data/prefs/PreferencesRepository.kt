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
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

private const val PREFS_NAME = "scramble_prefs"

/**
 * Preferences are the launcher's single source of truth for user settings. Two hard rules:
 *
 * 1. Every read survives corrupt data. A hand-edited or half-written prefs file must never
 *    crash the home screen, so every decode falls back to a sane default instead of throwing.
 * 2. The friction dials and the anchors list obey one invariant:
 *
 *        dials[pkg] == ANCHOR   <=>   pkg is in the anchors list
 *
 *    [setDial] and [setAnchors] reconcile both sides in one call, so the friction picker,
 *    the Anchors section and the placement engine can never disagree about what "anchored"
 *    means. Anchoring is capped at [MAX_ANCHORS] apps; when the slots are full, setting
 *    ANCHOR on another app is a no-op (the friction picker disables that option too).
 */
class PreferencesRepository(private val sharedPrefs: SharedPreferences) {

    companion object {
        /** Product rule: at most five apps stay pinned in the hot zone. */
        const val MAX_ANCHORS = 5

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

    private object Defaults {
        const val HANDEDNESS = "RIGHT"
        const val SESSION_MODE = "SCREEN_ON"
        const val DRAWER_GESTURE = "SWIPE_UP"
    }

    private inline fun <reified T> decodeJsonOr(raw: String?, default: T): T =
        runCatching { raw?.let { json.decodeFromString<T>(it) } ?: default }.getOrDefault(default)

    private inline fun <reified E : Enum<E>> enumOr(key: String, fallback: String, default: E): E {
        val raw = sharedPrefs.getString(key, fallback) ?: fallback
        return runCatching { enumValueOf<E>(raw) }.getOrDefault(default)
    }

    private fun writeJson(key: String, value: Any) {
        sharedPrefs.edit().putString(key, json.encodeToString(value)).apply()
    }

    private val _handedness = MutableStateFlow(enumOr(HANDEDNESS_KEY, Defaults.HANDEDNESS, Handedness.RIGHT))
    val handedness: Flow<Handedness> = _handedness

    private val _anchors = MutableStateFlow(
        decodeJsonOr<List<Anchor>>(sharedPrefs.getString(ANCHORS_KEY, null), emptyList())
            .mapIndexed { index, anchor -> anchor.copy(position = index) }
    )
    val anchors: Flow<List<Anchor>> = _anchors

    private val _dockApps = MutableStateFlow(
        decodeJsonOr<List<String>>(sharedPrefs.getString(DOCK_APPS_KEY, null), emptyList())
    )
    val dockApps: Flow<List<String>> = _dockApps

    fun hasDockAppsConfiguration(): Boolean = sharedPrefs.contains(DOCK_APPS_KEY)

    private val _dials = MutableStateFlow(
        decodeJsonOr<Map<String, AppDial>>(sharedPrefs.getString(DIALS_KEY, null), emptyMap())
    )
    val dials: Flow<Map<String, AppDial>> = _dials

    private val _sessionMode = MutableStateFlow(enumOr(SESSION_MODE_KEY, Defaults.SESSION_MODE, SessionMode.SCREEN_ON))
    val sessionMode: Flow<SessionMode> = _sessionMode

    private val _drawerGesture = MutableStateFlow(enumOr(DRAWER_GESTURE_KEY, Defaults.DRAWER_GESTURE, DrawerGesture.SWIPE_UP))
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
        decodeJsonOr<List<String>>(sharedPrefs.getString(QUIET_OPT_IN_PACKAGES_KEY, null), emptyList()).toSet()
    )
    val quietOptInPackages: Flow<Set<String>> = _quietOptInPackages

    private val _hasCompletedOnboarding = MutableStateFlow(sharedPrefs.getBoolean(ONBOARDING_COMPLETED_KEY, false))
    val hasCompletedOnboarding: Flow<Boolean> = _hasCompletedOnboarding

    suspend fun setHandedness(handedness: Handedness) {
        sharedPrefs.edit().putString(HANDEDNESS_KEY, handedness.name).apply()
        _handedness.value = handedness
    }

    suspend fun setAnchors(anchors: List<Anchor>) {
        val reindexed = anchors.mapIndexed { index, anchor -> anchor.copy(position = index) }
        writeAnchors(reindexed)
        reconcileDialsWithAnchors(reindexed)
    }

    suspend fun setDockApps(packageNames: List<String>) {
        val safePackages = packageNames.distinct().take(5)
        writeJson(DOCK_APPS_KEY, safePackages)
        _dockApps.value = safePackages
    }

    suspend fun initializeDockAppsIfMissing(defaultPackages: List<String>) {
        if (!hasDockAppsConfiguration()) setDockApps(defaultPackages)
    }

    /**
     * Set an app's friction dial. ANCHOR is vetoed (dial unchanged) when every anchor slot
     * is full and the app is not already anchored — the friction picker disables that
     * choice, and the veto keeps the anchor invariant airtight for any other caller.
     */
    suspend fun setDial(packageName: String, dial: AppDial) {
        val currentAnchors = _anchors.value
        if (dial == AppDial.ANCHOR &&
            currentAnchors.none { it.packageName == packageName } &&
            currentAnchors.size >= MAX_ANCHORS
        ) {
            return
        }
        val dials = _dials.value.toMutableMap().apply { put(packageName, dial) }
        writeJson(DIALS_KEY, dials)
        _dials.value = dials
        val synced = when {
            dial == AppDial.ANCHOR && currentAnchors.none { it.packageName == packageName } ->
                currentAnchors + Anchor(packageName, currentAnchors.size)
            dial != AppDial.ANCHOR && currentAnchors.any { it.packageName == packageName } ->
                currentAnchors.filterNot { it.packageName == packageName }
                    .mapIndexed { index, anchor -> anchor.copy(position = index) }
            else -> currentAnchors
        }
        if (synced !== currentAnchors) writeAnchors(synced)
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
        writeJson(QUIET_OPT_IN_PACKAGES_KEY, packages.toList())
        _quietOptInPackages.value = packages
    }

    suspend fun addQuietOptInPackage(packageName: String) =
        setQuietOptInPackages(_quietOptInPackages.value + packageName)

    suspend fun removeQuietOptInPackage(packageName: String) =
        setQuietOptInPackages(_quietOptInPackages.value - packageName)

    suspend fun setOnboardingCompleted(completed: Boolean) {
        sharedPrefs.edit().putBoolean(ONBOARDING_COMPLETED_KEY, completed).apply()
        _hasCompletedOnboarding.value = completed
    }

    private fun writeAnchors(anchors: List<Anchor>) {
        writeJson(ANCHORS_KEY, anchors)
        _anchors.value = anchors
    }

    /** Keep the dial map in lockstep with the anchors list (see class KDoc). */
    private fun reconcileDialsWithAnchors(anchors: List<Anchor>) {
        val anchorSet = anchors.mapTo(HashSet(anchors.size)) { it.packageName }
        val dials = _dials.value.toMutableMap()
        var changed = false
        for ((packageName, dial) in dials) {
            if (dial == AppDial.ANCHOR && packageName !in anchorSet) {
                dials[packageName] = AppDial.MOVE
                changed = true
            }
        }
        for (anchor in anchors) {
            if (dials[anchor.packageName] != AppDial.ANCHOR) {
                dials[anchor.packageName] = AppDial.ANCHOR
                changed = true
            }
        }
        if (changed) {
            writeJson(DIALS_KEY, dials)
            _dials.value = dials
        }
    }
}
