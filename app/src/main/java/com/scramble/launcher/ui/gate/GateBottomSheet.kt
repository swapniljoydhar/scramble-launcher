package com.scramble.launcher.ui.gate

import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.ui.gate.GateViewModel.Chip
import com.scramble.launcher.ui.gate.GateViewModel.GateStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GateBottomSheet(
    viewModel: GateViewModel,
    onDismiss: () -> Unit = {}
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val talkBackEnabled = viewModel.isTalkBackEnabled()

    var reasonValue by remember { mutableStateOf(TextFieldValue(text = state.reasonInput)) }
    var headerTapCount by remember { mutableStateOf(0) }
    var lastHeaderTapTime by remember { mutableStateOf(0L) }

    BackHandler(enabled = state.status == GateStatus.Active) {
        state.packageName?.let { viewModel.onBackPressed(it) }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .pointerInput(Unit) {
                    var totalDy = 0f
                    detectDragGestures(
                        onDragStart = { totalDy = 0f },
                        onDrag = { change, dragAmount ->
                            totalDy += dragAmount.y
                            change.consume()
                        },
                        onDragEnd = {
                            if (totalDy > 200f) { // swipe down to abort
                                state.packageName?.let { pkg -> viewModel.onSwipeDown(pkg) }
                            }
                        }
                    )
                },
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Handle with triple-tap detection
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(bottom = 8.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { _ ->
                                val now = System.currentTimeMillis()
                                if (now - lastHeaderTapTime < 300) {
                                    headerTapCount++
                                } else {
                                    headerTapCount = 1
                                }
                                lastHeaderTapTime = now
                                if (headerTapCount >= 3) {
                                    state.packageName?.let { viewModel.onTripleTapHeader(it) }
                                    headerTapCount = 0
                                }
                            }
                        )
                    }
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = when (state.status) {
                        GateStatus.Idle -> "Ready"
                        GateStatus.Active -> "Proceeding..."
                        GateStatus.Cooldown -> "Cooling down..."
                        GateStatus.LoopDetected -> "Loop detected!"
                        GateStatus.Aborted -> "Aborted"
                        GateStatus.Bypassed -> "Bypassed"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            state.packageName?.let { pkg ->
                Text(
                    text = pkg,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.timerRemainingMs > 0) {
                Text(
                    text = "${(state.timerRemainingMs + 999) / 1000}s remaining",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (state.loopTriggered) {
                Text(
                    text = state.lastReason ?: "Loop detected! Too many gated opens.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }

            state.lastReason?.let { lastReason ->
                if (state.status != GateStatus.LoopDetected) {
                    Text(
                        text = "Last time: $lastReason",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.dialDownSuggestion.isNotEmpty()) {
                Text(
                    text = state.dialDownSuggestion,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp))
                )
            }

            if (state.status == GateStatus.Active) {
                if (state.showReasonInput) {
                    OutlinedTextField(
                        value = reasonValue,
                        onValueChange = { newValue ->
                            reasonValue = newValue
                            state.packageName?.let { pkg ->
                                viewModel.setReason(pkg, newValue.text)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Reason") },
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = {
                            state.packageName?.let { viewModel.onReasonSubmitted(it) }
                        }) {
                            Text("Submit")
                        }
                        TextButton(onClick = {
                            state.packageName?.let { viewModel.onBackPressed(it) }
                        }) {
                            Text("Cancel")
                        }
                    }
                } else {
                    // Use Cards instead of ChipGroup (which requires extra params)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.chips.forEach { chip ->
                                Card(
                                    onClick = {
                                        state.packageName?.let { viewModel.handleChipSelection(it, chip.type) }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    enabled = !talkBackEnabled || chip.type != "habit"
                                ) {
                                Text(
                                    text = chip.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = androidx.compose.ui.Modifier.fillMaxSize().align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                }
            }

            if (state.status == GateStatus.Cooldown) {
                Text(
                    text = "Cooldown: ${state.cooldownRemaining}s",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.status == GateStatus.Idle || state.status == GateStatus.Aborted || state.status == GateStatus.Bypassed) {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    }
}