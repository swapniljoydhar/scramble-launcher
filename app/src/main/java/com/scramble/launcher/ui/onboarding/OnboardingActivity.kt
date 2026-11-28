package com.scramble.launcher.ui.onboarding

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.lifecycleScope
import com.scramble.launcher.MainActivity
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.ui.onboarding.OnboardingScreen
import com.scramble.launcher.ui.onboarding.OnboardingViewModel
import kotlinx.coroutines.launch

class OnboardingActivity : ComponentActivity() {
    private val prefs: PreferencesRepository by lazy { (application as ScrambleApplication).getPreferencesRepository() }
    private val viewModel: OnboardingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    OnboardingScreen(
                        viewModel = viewModel,
                        onComplete = {
                            lifecycleScope.launch {
                                prefs.setOnboardingCompleted(true)
                            }
                            val intent = Intent(this, MainActivity::class.java)
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(intent)
                            finish()
                        }
                    )
                }
            }
        }
    }
}