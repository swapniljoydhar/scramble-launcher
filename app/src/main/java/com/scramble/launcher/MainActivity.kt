package com.scramble.launcher

import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Bundle
import android.os.Process
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.ui.gate.GateViewModel
import com.scramble.launcher.ui.home.HomeScreen
import com.scramble.launcher.ui.onboarding.OnboardingActivity
import com.scramble.launcher.ui.theme.ScrambleTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val gateViewModel: GateViewModel by viewModels()
    private val prefs by lazy { (application as ScrambleApplication).getPreferencesRepository() }
    private val launcherApps by lazy { getSystemService(LauncherApps::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Check for crash loop FIRST - synchronous check before any coroutines.
        val app = application as ScrambleApplication
        val recentCrashes = app.getCrashTimestamps().count { System.currentTimeMillis() - it < 60_000 }
        if (recentCrashes >= 2) {
            startActivity(Intent(this, SafeModeActivity::class.java))
            finish()
            return
        }

        // Handle shortcut launches - route through the gate.
        handleShortcutIntent(intent)

        // Onboarding gate. The prefs StateFlow is already in memory, so this resumes
        // immediately on the main dispatcher — no orphan scope, no runOnUiThread hop.
        lifecycleScope.launch {
            val hasCompletedOnboarding = prefs.hasCompletedOnboarding.first()
            if (isFinishing || isDestroyed) return@launch

            if (!hasCompletedOnboarding) {
                startActivity(Intent(this@MainActivity, OnboardingActivity::class.java))
                finish()
                return@launch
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent) {
        // Legacy launcher-shortcut contract: package + id extras, optionally the shortcut
        // intent itself. EXTRA_SHORTCUT_INTENT is deprecated platform-side, but it is still
        // the key other launchers send with the CREATE_SHORTCUT intent this activity
        // declares, so the read stays.
        @Suppress("DEPRECATION")
        val shortcutIntent = IntentCompat.getParcelableExtra(
            intent,
            Intent.EXTRA_SHORTCUT_INTENT,
            Intent::class.java
        )
        val packageName = intent.getStringExtra("android.intent.extra.shortcut.PACKAGE_NAME")
            ?: shortcutIntent?.`package`
            ?: shortcutIntent?.component?.packageName

        val shortcutId = intent.getStringExtra("android.intent.extra.shortcut.ID")

        if (packageName.isNullOrBlank() || packageName.length > 255 ||
            shortcutId.isNullOrBlank() || shortcutId.length > 255
        ) {
            return
        }

        lifecycleScope.launch {
            val appInfo = (application as ScrambleApplication)
                .getAppRepository()
                .getApp(packageName)

            val isGated = appInfo != null &&
                (appInfo.frictionDial == AppDial.ASK || appInfo.frictionDial == AppDial.MAZE)

            if (isGated) {
                // The old code opened the gate and immediately finished — the sheet died
                // with the activity and the shortcut silently did nothing. Keep home alive
                // so the gate actually shows.
                gateViewModel.openGate(packageName)
            } else {
                launchShortcut(packageName, shortcutId)
                finish()
            }
        }
    }

    private fun launchShortcut(packageName: String, shortcutId: String) {
        // The old code stuffed FLAG_ACTIVITY_NEW_TASK into the options Bundle as an int
        // extra — flags do not travel that way and startShortcut never read it.
        runCatching {
            launcherApps.startShortcut(
                packageName,
                shortcutId,
                Rect(),
                Bundle(),
                Process.myUserHandle()
            )
        }.onFailure {
            // Fallback: launch the app's main activity.
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { startActivity(launchIntent) }
        }
    }
}
