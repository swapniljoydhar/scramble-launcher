package com.scramble.launcher

import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.graphics.Rect
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import com.scramble.launcher.ui.gate.GateViewModel
import com.scramble.launcher.ui.home.HomeScreen
import com.scramble.launcher.ui.home.HomeViewModel
import com.scramble.launcher.ui.theme.ScrambleTheme
import com.scramble.launcher.ui.onboarding.OnboardingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class MainActivity : AppCompatActivity() {

    private val homeViewModel: HomeViewModel by viewModels()
    private val gateViewModel: GateViewModel by viewModels()
    private val prefs by lazy { (application as ScrambleApplication).getPreferencesRepository() }
    private val launcherApps by lazy { getSystemService(LauncherApps::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Check for crash loop FIRST - synchronous check before any coroutines
        val app = application as ScrambleApplication
        val recentCrashes = app.getCrashTimestamps().count { System.currentTimeMillis() - it < 60_000 }
        if (recentCrashes >= 2) {
            startActivity(Intent(this, SafeModeActivity::class.java))
            finish()
            return
        }

        // Handle shortcut launches - route through gate
        handleShortcutIntent(intent)

        // Check onboarding status synchronously using runBlocking equivalent
        // We use a coroutine here but ensure it completes before setting content
        CoroutineScope(Dispatchers.IO).launch {
            val hasCompletedOnboarding = prefs.hasCompletedOnboarding.first()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread

                if (!hasCompletedOnboarding) {
                    startActivity(Intent(this@MainActivity, OnboardingActivity::class.java))
                    finish()
                    return@runOnUiThread
                }

                setContent {
                    ScrambleTheme {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            HomeScreen()
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent) {
        // Check if this is a shortcut launch via LauncherApps.startShortcut
        // The intent will have the package name and shortcut ID as extras
        val shortcutIntent = IntentCompat.getParcelableExtra(
            intent,
            Intent.EXTRA_SHORTCUT_INTENT,
            Intent::class.java
        )
        val packageName = intent.getStringExtra("android.intent.extra.shortcut.PACKAGE_NAME")
            ?: shortcutIntent?.`package`
            ?: shortcutIntent?.component?.packageName
        
        val shortcutId = intent.getStringExtra("android.intent.extra.shortcut.ID")
        
        if (!packageName.isNullOrBlank() && packageName.length <= 255 &&
            !shortcutId.isNullOrBlank() && shortcutId.length <= 255
        ) {
            // This is a shortcut launch - check if we need to gate it
            CoroutineScope(Dispatchers.IO).launch {
                val appRepository = (application as ScrambleApplication).getAppRepository()
                val appInfo = appRepository.getApp(packageName)
                
                runOnUiThread {
                    if (appInfo != null && (appInfo.frictionDial == com.scramble.launcher.domain.model.AppDial.ASK || appInfo.frictionDial == com.scramble.launcher.domain.model.AppDial.MAZE)) {
                        gateViewModel.openGate(packageName)
                    } else {
                        // Launch directly
                        try {
val opts = Bundle().apply {
                            putInt("android.intent.extra.FLAG_ACTIVITY_NEW_TASK", Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val userHandle = android.os.Process.myUserHandle()
                        launcherApps.startShortcut(
                            packageName,
                            shortcutId,
                            Rect(),
                            opts,
                            userHandle
                        )
                        } catch (e: Exception) {
                            // Fallback: try to launch the main activity
                            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                            launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            launchIntent?.let { startActivity(it) }
                        }
                    }
                    finish()
                }
            }
        }
    }
}
