package com.scramble.launcher.ui.gate

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scramble.launcher.R
import com.scramble.launcher.ui.gate.GateViewModel.GateStatus
import com.scramble.launcher.ui.theme.ScrambleMotion
import com.scramble.launcher.ui.theme.ScrambleShapes
import kotlinx.coroutines.delay

/**
 * The gate — Scramble's signature moment. The question is the hero copy and the app is
 * named by its label, never its package identifier. Every escape hatch works exactly as
 * before: swipe down aborts, back aborts, triple-tapping the handle bypasses, chips route
 * to the reason prompt. The dead talkBackEnabled read and the raw package line are gone.
 */
@Composable
fun GateBottomSheet(
    viewModel: GateViewModel,
    onDismiss: () -> Unit = {}
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val animatorScale = ScrambleMotion.animatorScale()
    val finisherProgress = remember { Animatable(0f) }
    LaunchedEffect(state.status) {
        if (state.status == GateStatus.MazeUnlock) {
            finisherProgress.snapTo(0f)
            finisherProgress.animateTo(
                1f,
                tween(
                    ScrambleMotion.duration(ScrambleMotion.FINISHER_MS, animatorScale),
                    easing = ScrambleMotion.FINISHER_EASING
                )
            )
        } else {
            finisherProgress.snapTo(0f)
        }
    }

    var reasonValue by remember { mutableStateOf(TextFieldValue(text = state.reasonInput)) }
    var headerTapCount by remember { mutableStateOf(0) }
    var lastHeaderTapTime by remember { mutableStateOf(0L) }

    // 6. SCREEN SHAKE — wrong maze turns jiggle the sheet ±4dp, decaying over 150ms.
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(state.shakeCounter) {
        if (state.shakeCounter > 0) {
            val stepMs = ScrambleMotion.duration(
                ScrambleMotion.SHAKE_MS / ScrambleMotion.SHAKE_SAMPLES.size,
                animatorScale
            )
            for (sample in ScrambleMotion.SHAKE_SAMPLES) {
                shakeX.animateTo(sample, tween(stepMs, easing = ScrambleMotion.Easing))
            }
            shakeX.snapTo(0f)
        }
    }

    // 4. IMPACT FLASH — the wrongly-tapped maze tile flashes for ~30ms.
    var flashedTile by remember { mutableStateOf(-1) }
    LaunchedEffect(state.flashTile) {
        val tile = state.flashTile
        if (tile >= 0) {
            flashedTile = tile
            delay(ScrambleMotion.duration(ScrambleMotion.FLASH_MS, animatorScale).toLong())
            flashedTile = -1
        }
    }

    // Abort celebration: a quiet checkmark scales in when the user chooses "Don't open".
    val aborted = state.status == GateStatus.Aborted
    val checkScale by animateFloatAsState(
        targetValue = if (aborted) 1f else 0.4f,
        animationSpec = if (animatorScale == 0f) tween(0) else ScrambleMotion.releaseSpring(animatorScale),
        label = "abortCheck"
    )

    BackHandler(enabled = state.status in listOf(GateStatus.Active, GateStatus.MazeUnlock)) {
        state.packageName?.let { viewModel.onBackPressed(it) }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeX.value * ScrambleMotion.SHAKE_AMPLITUDE_DP.toPx() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .pointerInput(Unit) {
                    var totalDy = 0f
                    detectDragGestures(
                        onDragStart = { totalDy = 0f },
                        onDrag = { change, dragAmount ->
                            totalDy += dragAmount.y
                            change.consume()
                        },
                        onDragEnd = {
                            if (totalDy > 200f) { // swipe down to abort — same threshold as before
                                state.packageName?.let { pkg -> viewModel.onSwipeDown(pkg) }
                            }
                        }
                    )
                },
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Handle zone: visual grip + quiet status. Triple-tap bypass preserved (300ms window).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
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
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, ScrambleShapes.medium),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(width = 32.dp, height = 4.dp)
                            .background(
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                                RoundedCornerShape(2.dp)
                            )
                    )
                    Text(
                        text = when (state.status) {
                            GateStatus.Idle -> "Ready"
                            GateStatus.Active -> "Paused"
                            GateStatus.Cooldown -> "Cooling down"
                            GateStatus.LoopDetected -> "Loop detected"
                            GateStatus.MazeUnlock -> "Unlocking…"
                            GateStatus.Aborted -> "Aborted"
                            GateStatus.Bypassed -> "Bypassed"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }

            Text(
                text = stringResource(
                    R.string.gate_question,
                    state.appLabel.ifBlank { state.packageName.orEmpty() }
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            if (state.timerRemainingMs > 0) {
                Text(
                    text = "${(state.timerRemainingMs + 999) / 1000}s remaining",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (state.loopTriggered) {
                Text(
                    text = state.lastReason ?: "Loop detected. Too many gated opens.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            state.lastReason?.let { lastReason ->
                if (state.status != GateStatus.LoopDetected) {
                    Text(
                        text = stringResource(R.string.gate_last_time, lastReason),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.dialDownSuggestion.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            ScrambleShapes.medium
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            ScrambleShapes.medium
                        )
                        .padding(14.dp)
                ) {
                    Text(
                        text = state.dialDownSuggestion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (state.status == GateStatus.MazeUnlock) {
                CircularProgressIndicator(
                    progress = { finisherProgress.value },
                    modifier = Modifier.size(42.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeWidth = 4.dp
                )
                Text(
                    text = "One last moment",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (state.status == GateStatus.Active && state.mazeStepsTotal > 0) {
                // --- MAZE: trace the rings. The lit tile is the next ring; wrong taps
                // shake the sheet and restart the sequence. No timer, no chips — the
                // sequence IS the pause.
                Text(
                    text = "Trace ${state.mazeStepsTotal} rings · ${state.mazeStepsDone} done",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    repeat(GateViewModel.MAZE_TILES) { tile ->
                        val isTarget = tile == state.mazeTargetTile
                        val isFlashed = tile == flashedTile
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(ScrambleShapes.medium)
                                .background(
                                    when {
                                        isFlashed -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                                        isTarget -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                )
                                .border(
                                    if (isTarget) 2.dp else 1.dp,
                                    if (isTarget) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                    ScrambleShapes.medium
                                )
                                .clickable {
                                    state.packageName?.let { viewModel.onMazeTileTap(it, tile) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isTarget) {
                                Box(
                                    Modifier
                                        .size(14.dp)
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Tap the lit tile. Miss one and the sequence restarts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else if (state.status == GateStatus.Active || state.status == GateStatus.MazeUnlock) {
                if (state.showReasonInput) {
                    OutlinedTextField(
                        value = reasonValue,
                        onValueChange = { newValue ->
                            reasonValue = newValue
                            state.packageName?.let { pkg -> viewModel.setReason(pkg, newValue.text) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Reason") },
                        singleLine = true,
                        shape = RoundedCornerShape(percent = 50)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Button(
                            onClick = { state.packageName?.let { viewModel.onReasonSubmitted(it) } },
                            shape = ScrambleShapes.small
                        ) {
                            Text(stringResource(R.string.gate_open_anyway))
                        }
                        TextButton(onClick = {
                            state.packageName?.let { viewModel.onBackPressed(it) }
                        }) {
                            Text("Cancel")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.chips.forEach { chip ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(ScrambleShapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable {
                                        state.packageName?.let {
                                            viewModel.handleChipSelection(it, chip.type)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = chip.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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

            // 8. HIT SPARKS (checkmark variant): choosing "Don't open" pays a quiet
            // checkmark that springs in — confirmation without a toast.
            if (aborted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Kept it shut",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(28.dp)
                        .scale(checkScale)
                )
            }

            if (state.status == GateStatus.Idle ||
                state.status == GateStatus.Aborted ||
                state.status == GateStatus.Bypassed ||
                state.status == GateStatus.MazeUnlock
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    }
}
