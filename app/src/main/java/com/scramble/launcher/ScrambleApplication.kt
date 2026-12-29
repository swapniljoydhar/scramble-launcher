package com.scramble.launcher

import android.app.Application
import android.content.SharedPreferences
import com.scramble.launcher.data.database.ScrambleDatabase
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.data.repo.AppRepositoryImpl
import com.scramble.launcher.domain.geometry.GeometryEngine
import com.scramble.launcher.domain.geometry.SessionManager
import com.scramble.launcher.domain.repo.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ScrambleApplication : Application() {

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var database: ScrambleDatabase
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var appRepository: AppRepository
    private lateinit var geometryEngine: GeometryEngine
    private lateinit var sessionManager: SessionManager

    override fun onCreate() {
        super.onCreate()

        // Install crash handler BEFORE initializing other components
        installCrashHandler()

        database = ScrambleDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository.getInstance(this)
        geometryEngine = GeometryEngine
        sessionManager = SessionManager(this, database, preferencesRepository)
        sessionManager.startObserving()
        appRepository = AppRepositoryImpl(this, database, preferencesRepository)

        // Populate the apps table so home/drawer/onboarding have data.
        ioScope.launch { appRepository.refreshApps() }

        // Retention: nothing reads gate logs older than 90 days or session seeds older than
        // 7 days; pruning here keeps both tables bounded without changing behavior.
        ioScope.launch {
            val now = System.currentTimeMillis()
            database.gateLogDao().deleteOldLogs(now - GATE_LOG_RETENTION_MS)
            database.sessionSeedDao().deleteOldSeeds(now - SESSION_SEED_RETENTION_MS)
        }

        // Register lifecycle observer so LauncherApps callbacks track activity starts.
        // ActivityLifecycleCallbacks is a plain Java interface: every method must be implemented.
        registerActivityLifecycleCallbacks(object : android.app.Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: android.app.Activity, savedInstanceState: android.os.Bundle?) {}
            override fun onActivityStarted(activity: android.app.Activity) {
                if (activity is androidx.lifecycle.LifecycleOwner) {
                    activity.lifecycle.addObserver(appRepository as androidx.lifecycle.LifecycleObserver)
                }
            }
            override fun onActivityResumed(activity: android.app.Activity) {}
            override fun onActivityPaused(activity: android.app.Activity) {}
            override fun onActivityStopped(activity: android.app.Activity) {}
            override fun onActivitySaveInstanceState(activity: android.app.Activity, outState: android.os.Bundle) {}
            override fun onActivityDestroyed(activity: android.app.Activity) {}
        })
    }

    private companion object {
        const val GATE_LOG_RETENTION_MS = 90L * 24 * 60 * 60 * 1000
        const val SESSION_SEED_RETENTION_MS = 7L * 24 * 60 * 60 * 1000
    }

    private fun installCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            // Write crash timestamp synchronously
            val prefs = getSharedPreferences("crash_log", MODE_PRIVATE)
            val timestamps = prefs.getString("crash_timestamps", "")?.split(",")?.filter { it.isNotBlank() }?.map { it.toLong() }?.toMutableList() ?: mutableListOf()
            timestamps.add(System.currentTimeMillis())
            // Keep only last 10 crashes
            if (timestamps.size > 10) timestamps.removeAt(0)
            prefs.edit().putString("crash_timestamps", timestamps.joinToString(",")).commit()

            // Delegate to default handler
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    fun getDatabase(): ScrambleDatabase = database
    fun getPreferencesRepository(): PreferencesRepository = preferencesRepository
    fun getAppRepository(): AppRepository = appRepository
    fun getGeometryEngine(): GeometryEngine = geometryEngine
    fun getSessionManager(): SessionManager = sessionManager
    fun getIoScope(): CoroutineScope = ioScope

    fun getCrashTimestamps(): List<Long> {
        val prefs = getSharedPreferences("crash_log", MODE_PRIVATE)
        return prefs.getString("crash_timestamps", "")?.split(",")?.filter { it.isNotBlank() }?.map { it.toLong() } ?: emptyList()
    }

    fun clearCrashTimestamps() {
        getSharedPreferences("crash_log", MODE_PRIVATE).edit().clear().commit()
    }
}
