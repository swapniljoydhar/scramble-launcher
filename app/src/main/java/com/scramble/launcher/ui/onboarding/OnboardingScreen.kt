package com.scramble.launcher.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scramble.launcher.R
import com.scramble.launcher.domain.geometry.GeometryEngine.Handedness
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.ui.components.AppIconChip
import com.scramble.launcher.ui.components.GlyphSwipe
import com.scramble.launcher.ui.theme.ScrambleShapes

/**
 * Four quiet steps: hand, anchors, drawer, friction preset. One opaque surface (this is a
 * form, not a showcase), a dot progress row, and honest copy that explains what each choice
 * does — including the ROLE_HOME request and the safe-mode escape hatch — before it happens.
 * The dead GestureOption composable and the never-set drawerGesture state are gone; the
 * gesture stays configurable in Settings, where it always was in practice.
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = viewModel(),
    onComplete: () -> Unit
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StepProgress(step = state.currentStep, totalSteps = 4)
            Box(modifier = Modifier
                .weight(1f)
                .fillMaxWidth()) {
                when (state.currentStep) {
                    0 -> Step1Handedness(viewModel)
                    1 -> Step2Anchors(viewModel)
                    2 -> Step3Gesture(viewModel)
                    3 -> Step4Preset(viewModel, onComplete)
                }
            }
        }
    }
}

@Composable
private fun StepProgress(step: Int, totalSteps: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalSteps) { index ->
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (index == step) 8.dp else 6.dp)
                    .background(
                        if (index == step) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                        CircleShape
                    )
            )
        }
    }
}

@Composable
private fun Step1Handedness(viewModel: OnboardingViewModel) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.onboarding_welcome),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = stringResource(R.string.onboarding_handedness_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Text(
            text = stringResource(R.string.onboarding_intro_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 32.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HandednessOption(
                handedness = Handedness.LEFT,
                selected = state.handedness == Handedness.LEFT,
                onClick = { viewModel.setHandedness(Handedness.LEFT) },
                modifier = Modifier.weight(1f)
            )
            HandednessOption(
                handedness = Handedness.RIGHT,
                selected = state.handedness == Handedness.RIGHT,
                onClick = { viewModel.setHandedness(Handedness.RIGHT) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(32.dp))
        StepNav(
            onBack = { viewModel.previousStep() },
            backEnabled = false,
            onNext = { viewModel.nextStep() }
        )
    }
}

@Composable
private fun HandednessOption(
    handedness: Handedness,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = ScrambleShapes.large
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,
                shape
            )
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlyphSwipe(
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(40.dp)
                .graphicsLayer { if (handedness == Handedness.LEFT) scaleX = -1f }
        )
        Text(
            text = if (handedness == Handedness.LEFT) "Left-handed" else "Right-handed",
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun Step2Anchors(viewModel: OnboardingViewModel) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val availableApps = state.availableApps

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.onboarding_anchors_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = stringResource(R.string.onboarding_anchors_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (state.selectedAnchors.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.selectedAnchors.forEachIndexed { index, anchor ->
                    val app = availableApps.find { it.packageName == anchor.packageName }
                    AnchorChip(
                        anchor = anchor,
                        position = index,
                        app = app,
                        onRemove = { viewModel.removeAnchor(anchor.packageName) }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Text(
            text = stringResource(R.string.onboarding_anchors_suggested),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(availableApps) { app ->
                val isSelected = state.selectedAnchors.any { it.packageName == app.packageName }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ScrambleShapes.small)
                        .clickable { if (!isSelected) viewModel.addAnchor(app) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppIconChip(app, 40.dp, "")
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        StepNav(
            onBack = { viewModel.previousStep() },
            backEnabled = true,
            onNextEnabled = state.selectedAnchors.isNotEmpty(),
            onNext = { viewModel.nextStep() }
        )
    }
}

/** Selected anchor: the app's icon (the old chip showed only a number), position, remove. */
@Composable
private fun AnchorChip(
    anchor: Anchor,
    position: Int,
    app: AppInfo?,
    onRemove: () -> Unit
) {
    val shape = ScrambleShapes.medium
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer, shape),
        contentAlignment = Alignment.Center
    ) {
        if (app != null) {
            AppIconChip(app, 40.dp, "")
        } else {
            Text(
                text = "${position + 1}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Text(
            text = "${position + 1}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove anchor",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun Step3Gesture(viewModel: OnboardingViewModel) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.onboarding_gesture_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow, ScrambleShapes.large)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    ScrambleShapes.large
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_gesture_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.onboarding_gesture_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(32.dp))
        StepNav(
            onBack = { viewModel.previousStep() },
            backEnabled = true,
            onNext = { viewModel.nextStep() }
        )
    }
}

@Composable
private fun Step4Preset(viewModel: OnboardingViewModel, onComplete: () -> Unit) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.onboarding_preset_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = stringResource(R.string.onboarding_preset_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PresetOption(
                label = stringResource(R.string.preset_nudge),
                description = "Balanced friction",
                selected = state.preset == "Nudge",
                onClick = { viewModel.setPreset("Nudge") }
            )
            PresetOption(
                label = stringResource(R.string.preset_gym),
                description = "High friction for social apps",
                selected = state.preset == "Gym",
                onClick = { viewModel.setPreset("Gym") }
            )
            PresetOption(
                label = stringResource(R.string.preset_focus),
                description = "Maximum friction everywhere",
                selected = state.preset == "Focus",
                onClick = { viewModel.setPreset("Focus") }
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.onboarding_home_role_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow, ScrambleShapes.medium)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Recovery",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.onboarding_safemode_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.weight(1f))
        StepNav(
            onBack = { viewModel.previousStep() },
            backEnabled = true,
            onNextLabel = "Finish",
            onNextEnabled = state.preset.isNotBlank(),
            onNext = { onComplete() }
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PresetOption(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = ScrambleShapes.medium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,
                shape
            )
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun StepNav(
    onBack: () -> Unit,
    backEnabled: Boolean,
    onNext: () -> Unit,
    onNextLabel: String = "Next",
    onNextEnabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(
            onClick = onBack,
            enabled = backEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Text("Back")
        }
        Button(
            onClick = onNext,
            enabled = onNextEnabled,
            shape = ScrambleShapes.small,
            modifier = Modifier.weight(1f)
        ) {
            Text(onNextLabel)
        }
    }
}
