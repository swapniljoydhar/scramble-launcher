package com.scramble.launcher.ui.gate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.Surface
import com.scramble.launcher.ui.theme.ScrambleTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.ui.gate.LoopBreakerScreen
import com.scramble.launcher.ui.home.launchApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class GateActivity : ComponentActivity() {

    private val viewModel: GateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE)
        setContent {
            val gateState by viewModel.state.collectAsStateWithLifecycle()
            var gateStarted by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

            LaunchedEffect(targetPackage) {
                targetPackage?.let(viewModel::openGate)
            }

            LaunchedEffect(gateState.status, gateState.packageName) {
                when (gateState.status) {
                    GateViewModel.GateStatus.Active,
                    GateViewModel.GateStatus.LoopDetected -> gateStarted = true

                    GateViewModel.GateStatus.Cooldown -> {
                        gateStarted = true
                        delay(2_500)
                        finish()
                    }

                    GateViewModel.GateStatus.MazeUnlock -> {
                        // Maze unlock: decelerate over 150ms before launching (Finisher Slow Motion)
                        delay(150)
                        val packageName = targetPackage ?: gateState.packageName
                        if (packageName != null) {
                            val app = withContext(Dispatchers.IO) {
                                (application as ScrambleApplication).getAppRepository().getApp(packageName)
                            }
                            if (app != null) launchApp(this@GateActivity, app)
                        }
                        finish()
                    }

                    GateViewModel.GateStatus.Idle -> if (gateStarted) {
                        val packageName = targetPackage ?: gateState.packageName
                        if (packageName != null) {
                            val app = withContext(Dispatchers.IO) {
                                (application as ScrambleApplication).getAppRepository().getApp(packageName)
                            }
                            if (app != null) launchApp(this@GateActivity, app)
                        }
                        finish()
                    }

                    GateViewModel.GateStatus.Aborted,
                    GateViewModel.GateStatus.Bypassed -> {
                        delay(700)
                        finish()
                    }
                }
            }

            // The gate is the product's signature moment; it renders on the app palette,
            // not stock Material defaults.
            ScrambleTheme {
                Surface {
                    if (gateState.status == GateViewModel.GateStatus.LoopDetected) {
                        LoopBreakerScreen(viewModel = viewModel) { finish() }
                    } else {
                        GateBottomSheet(viewModel = viewModel) { finish() }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "target_package"
    }
}
