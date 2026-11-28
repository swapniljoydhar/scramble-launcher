package com.scramble.launcher.ui.gate

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.scramble.launcher.R
import com.scramble.launcher.ui.gate.GateViewModel
import com.scramble.launcher.ui.gate.GateBottomSheet

class GateActivity : ComponentActivity() {

    private val viewModel: GateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    GateBottomSheet(viewModel = viewModel) {
                        finish()
                    }
                }
            }
        }

        // Handle intent extras for target package
        intent.getStringExtra("target_package")?.let { packageName ->
            viewModel.openGate(packageName)
        }
        intent.getStringExtra("digest_metadata")?.let { metadata ->
            // Handle digest tap - could show multiple packages
            // For now, just log and finish
            android.util.Log.d("GateActivity", "Digest tap with metadata: $metadata")
        }
    }
}