package com.scramble.launcher.data.repo

import android.content.Context
import android.content.pm.LauncherApps
import android.os.UserHandle
import android.os.UserManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import com.scramble.launcher.data.database.AppDao
import com.scramble.launcher.data.database.AppEntity
import com.scramble.launcher.data.database.CooldownDao
import com.scramble.launcher.data.database.GateLogDao
import com.scramble.launcher.data.database.LastReasonDao
import com.scramble.launcher.data.database.NotificationMetadataDao
import com.scramble.launcher.data.database.PlacementDao
import com.scramble.launcher.data.database.ScrambleDatabase
import com.scramble.launcher.data.icons.LauncherActivityCatalog
import com.scramble.launcher.data.database.SessionSeedDao
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
import com.scramble.launcher.domain.repo.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.Executors

class AppRepositoryImpl(
    private val context: Context,
    private val db: ScrambleDatabase,
    private val prefs: PreferencesRepository
) : AppRepository, LifecycleObserver {

    private val appDao = db.appDao()
    private val placementDao = db.placementDao()
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val refreshMutex = Mutex()
    private var launcherAppsCallback: LauncherApps.Callback? = null

    override val allApps: Flow<List<AppInfo>> = combine(
        appDao.getAllApps(),
        prefs.dials
    ) { apps, dials ->
        apps.map { entity ->
            val dial = dials[entity.packageName] ?: AppDial.MOVE
            entity.toAppInfo(dial)
        }
    }.distinctUntilChanged()

    override val personalApps: Flow<List<AppInfo>> = combine(
        appDao.getAppsByProfile(false),
        prefs.dials
    ) { apps, dials ->
        apps.map { entity -> entity.toAppInfo(dials[entity.packageName] ?: AppDial.MOVE) }
    }.distinctUntilChanged()

    override val workProfileApps: Flow<List<AppInfo>> = combine(
        appDao.getAppsByProfile(true),
        prefs.dials
    ) { apps, dials ->
        apps.map { entity ->
            val dial = dials[entity.packageName] ?: AppDial.MOVE
            entity.toAppInfo(dial)
        }
    }.distinctUntilChanged()

    override val packagesWithUnreadNotifications: Flow<Set<String>> =
        db.notificationMetadataDao().getPackagesWithUnreadNotifications()
            .map { it.map { it.packageName }.toSet() }
            .distinctUntilChanged()

    override val anchors: Flow<List<Anchor>> = prefs.anchors

    override suspend fun refreshApps() = refreshMutex.withLock {
        LauncherActivityCatalog.invalidateAll()
        val profiles = userManager.userProfiles
        val currentUser = android.os.Process.myUserHandle()

        for (profile in profiles) {
            val isWorkProfile = profile != currentUser
            val activities = LauncherActivityCatalog.getActivities(context, profile)
            if (activities.isEmpty()) {
                // A locked work profile can temporarily hide launchable activities.
                // For an unlocked profile, an empty list is authoritative: remove
                // stale entries for uninstalled or no-longer-launchable apps.
                if (!retainCachedAppsForUnavailableProfile(
                        isWorkProfile = isWorkProfile,
                        isUnlocked = userManager.isUserUnlocked(profile),
                        isQuietMode = userManager.isQuietModeEnabled(profile)
                    )
                ) {
                    appDao.deleteProfileApps(isWorkProfile)
                }
                continue
            }

            // The drawer presents one app entry per package and profile. Pick a
            // stable launcher activity when a package exposes multiple aliases.
            val profileApps = activities
                .groupBy { it.applicationInfo.packageName }
                .mapNotNull { (packageName, packageActivities) ->
                    val activity = packageActivities.minWithOrNull(
                        compareBy({ it.label.toString().trim().lowercase() }, { it.componentName.flattenToString() })
                    ) ?: return@mapNotNull null
                    val iconResource = activity.applicationInfo.icon
                    AppEntity(
                        packageName = packageName,
                        label = activity.label.toString(),
                        iconResource = iconResource.takeIf { it != 0 }?.let { "$packageName:$it" },
                        componentName = activity.componentName.flattenToString(),
                        isWorkProfile = isWorkProfile
                    )
                }

            val packageNames = profileApps.map { it.packageName }.distinct()
            if (packageNames.isEmpty()) appDao.deleteProfileApps(isWorkProfile)
            else appDao.deleteMissingApps(isWorkProfile, packageNames)
            appDao.insertAll(profileApps)
        }

        if (profiles.none { it != currentUser }) appDao.deleteProfileApps(true)
    }

    override suspend fun getApp(packageName: String): AppInfo? {
        val entity = appDao.getApp(packageName)
        if (entity == null) return null
        val dials = prefs.dials.first()
        val dial = dials[packageName] ?: AppDial.MOVE
        return entity.toAppInfo(dial)
    }

    override suspend fun getPlacement(packageName: String): Placement? {
        val entity = placementDao.getPlacement(packageName)
        return entity?.let {
            Placement(
                packageName = it.packageName,
                page = it.page,
                row = it.row,
                col = it.col,
                zone = Zone.values()[it.zone],
                sessionSeed = it.sessionSeed
            )
        }
    }

    override suspend fun savePlacements(placements: List<Placement>, sessionSeed: Long) {
        val entities = placements.map { p ->
            com.scramble.launcher.data.database.PlacementEntity(
                packageName = p.packageName,
                page = p.page,
                row = p.row,
                col = p.col,
                zone = p.zone.ordinal,
                sessionSeed = sessionSeed
            )
        }
        placementDao.insertAll(entities)
    }

    override suspend fun clearOldPlacements(currentSeed: Long) {
        placementDao.clearOldSessions(currentSeed)
    }

    override fun placementsForSeed(seed: Long): Flow<List<Placement>> =
        placementDao.getPlacementsForSession(seed)
            .map { entities ->
                entities.map { entity ->
                    Placement(
                        packageName = entity.packageName,
                        page = entity.page,
                        row = entity.row,
                        col = entity.col,
                        zone = Zone.values()[entity.zone],
                        sessionSeed = entity.sessionSeed
                    )
                }
            }

    override fun getAppsByDial(dial: AppDial): Flow<List<AppInfo>> = combine(
        appDao.getAllApps(),
        prefs.dials
    ) { apps, dials ->
        apps.filter { (dials[it.packageName] ?: AppDial.MOVE) == dial }
            .map { entity -> entity.toAppInfo(dial) }
    }.distinctUntilChanged()

    override suspend fun setDial(packageName: String, dial: AppDial) {
        prefs.setDial(packageName, dial)
        appDao.updateAll(appDao.getAppsForPackage(packageName).map { it.copy(frictionDial = dial.ordinal) })
    }

    override suspend fun getDial(packageName: String): AppDial {
        val dials = prefs.dials.first()
        return dials[packageName] ?: AppDial.MOVE
    }

    override suspend fun setAnchors(anchors: List<Anchor>) {
        prefs.setAnchors(anchors)
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_START)
    fun onStart() {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) {
                ioScope.launch { refreshApps() }
            }

            override fun onPackageRemoved(packageName: String, user: UserHandle) {
                ioScope.launch { refreshApps() }
            }

            override fun onPackageChanged(packageName: String, user: UserHandle) {
                ioScope.launch { refreshApps() }
            }

            override fun onPackagesAvailable(packageNames: Array<String>, user: UserHandle, replacing: Boolean) {
                ioScope.launch { refreshApps() }
            }

            override fun onPackagesUnavailable(packageNames: Array<String>, user: UserHandle, replacing: Boolean) {
                ioScope.launch { refreshApps() }
            }
        }
        launcherAppsCallback = callback
        launcherApps.registerCallback(callback)
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
    fun onStop() {
        launcherAppsCallback?.let { launcherApps.unregisterCallback(it) }
        launcherAppsCallback = null
    }

    private fun AppEntity.toAppInfo(dial: AppDial): AppInfo {
        return AppInfo(
            packageName = this.packageName,
            label = this.label,
            icon = null, // Loaded via PackageManager in UI
            componentName = this.componentName,
            frictionDial = dial,
            isWorkProfile = this.isWorkProfile
        )
    }
}
