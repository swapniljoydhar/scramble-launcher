package com.scramble.launcher

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView

class SafeModeActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as ScrambleApplication
        val crashTimestamps = app.getCrashTimestamps()
        val recentCrashes = crashTimestamps.count { System.currentTimeMillis() - it < 60_000 }

        // Only show safe mode dialog if crash loop threshold is met (2 crashes in 60s)
        if (recentCrashes < 2) {
            // Threshold not met, clear timestamps and launch main activity
            app.clearCrashTimestamps()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_safe_mode)

        val title = findViewById<TextView>(R.id.safe_mode_title)
        val message = findViewById<TextView>(R.id.safe_mode_message)
        val revertButton = findViewById<Button>(R.id.safe_mode_revert)
        val retryButton = findViewById<Button>(R.id.safe_mode_retry)

        title.text = getString(R.string.safe_mode_title)
        message.text = getString(R.string.safe_mode_message)

        revertButton.setOnClickListener {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        retryButton.setOnClickListener {
            app.clearCrashTimestamps()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}