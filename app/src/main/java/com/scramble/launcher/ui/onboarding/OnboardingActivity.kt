package com.scramble.launcher.ui.onboarding

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.scramble.launcher.MainActivity
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.ui.onboarding.OnboardingScreen
import com.scramble.launcher.ui.onboarding.OnboardingViewModel
import com.scramble.launcher.ui.theme.ScrambleTheme
import android.os.Build
import android.app.role.RoleManager

class OnboardingActivity : ComponentActivity() {
    private val viewModel: OnboardingViewModel by viewModels()
    private val homeRoleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        openLauncher()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScrambleTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    OnboardingScreen(
                        viewModel = viewModel,
                        onComplete = { viewModel.completeOnboarding(::requestHomeRole) }
                    )
                }
            }
        }
    }

    private fun requestHomeRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) == true &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                homeRoleRequest.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        openLauncher()
    }

    private fun openLauncher() {
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            )
        )
        finish()
    }
}
