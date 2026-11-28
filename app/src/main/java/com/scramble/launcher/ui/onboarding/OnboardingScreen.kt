package com.scramble.launcher.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.R
import com.scramble.launcher.ui.onboarding.OnboardingUiState
import com.scramble.launcher.ui.onboarding.OnboardingViewModel
import com.scramble.launcher.domain.geometry.GeometryEngine.Handedness
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.ui.home.AppIcon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onComplete: () -> Unit
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value

    when (state.currentStep) {
        0 -> Step1Handedness(viewModel)
        1 -> Step2Anchors(viewModel)
        2 -> Step3Gesture(viewModel)
        3 -> Step4Preset(viewModel, onComplete)
    }
}

@Composable
fun Step1Handedness(viewModel: OnboardingViewModel) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Welcome to Scramble!",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        Text(
            text = "This launcher adds intentional friction to impulsive app opening.\n\nWe'll set up your preferences before you start.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 32.dp),
            textAlign = TextAlign.Center
        )
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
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
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
        ) {
            Button(onClick = { viewModel.previousStep() }, enabled = false) {
                Text("Back")
            }
            Button(onClick = { viewModel.nextStep() }) {
                Text("Next")
            }
        }
    }
}

@Composable
fun HandednessOption(
    handedness: Handedness,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .padding(8.dp)
            .height(120.dp)
            .clickable { onClick() },
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (handedness == Handedness.LEFT)
                    Icons.Filled.PanTool
                else
                    Icons.Filled.PanTool,
                contentDescription = handedness.name,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = if (handedness == Handedness.LEFT) "Left-handed" else "Right-handed",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
fun Step2Anchors(viewModel: OnboardingViewModel) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val availableApps = state.availableApps

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Pick your anchors",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "These stay pinned on the first home screen page (max 5).",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 24.dp),
            textAlign = TextAlign.Center
        )

        // Selected anchors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.selectedAnchors.forEachIndexed { index, anchor ->
                AnchorChip(
                    anchor = anchor,
                    position = index,
                    onRemove = { viewModel.removeAnchor(anchor.packageName) }
                )
            }
            if (state.selectedAnchors.size < 5) {
                Box(
                    modifier = Modifier
                        .width(60.dp)
                        .height(60.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                        .clickable { /* Show picker */ }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add anchor",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))

        // Available apps (show role-based suggestions)
        Text(
            text = "Suggested anchors",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(availableApps) { app ->
                val isSelected = state.selectedAnchors.any { it.packageName == app.packageName }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (!isSelected) viewModel.addAnchor(app) }
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(
                            app = app,
                            size = 48.dp,
                            label = "",
                            showLabel = false
                        )
                        Text(text = app.label, style = MaterialTheme.typography.bodyLarge)
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
}
    }
}
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
        ) {
            Button(onClick = { viewModel.previousStep() }) {
                Text("Back")
            }
            Button(onClick = { viewModel.nextStep() }, enabled = state.selectedAnchors.isNotEmpty()) {
                Text("Next")
            }
        }
    }
}

@Composable
fun AnchorChip(
    anchor: Anchor,
    position: Int,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.size(60.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "${position + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
fun Step3Gesture(viewModel: OnboardingViewModel) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Drawer Gesture",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        Text(
            text = "Choose your home drawer gesture:\n\nSwipe up to open the app drawer (standard).",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 32.dp),
            textAlign = TextAlign.Center
        )
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            GestureOption(
                label = "Swipe Up",
                description = "Standard gesture from bottom",
                selected = state.drawerGesture == com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture.SWIPE_UP,
                onClick = { viewModel.setDrawerGesture(com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture.SWIPE_UP) },
                modifier = Modifier.weight(1f)
            )
            GestureOption(
                label = "Custom Edge",
                description = "Edge swipe (M3 feature)",
                selected = state.drawerGesture == com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture.CUSTOM_EDGE,
                onClick = { viewModel.setDrawerGesture(com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture.CUSTOM_EDGE) },
                enabled = false, // M3 feature
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
        ) {
            Button(onClick = { viewModel.previousStep() }) {
                Text("Back")
            }
            Button(onClick = { viewModel.nextStep() }) {
                Text("Next")
            }
        }
    }
}

@Composable
fun GestureOption(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .padding(8.dp)
            .height(120.dp)
            .clickable(enabled = enabled) { onClick() },
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = label, style = MaterialTheme.typography.titleMedium)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Step4Preset(viewModel: OnboardingViewModel, onComplete: () -> Unit) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Preset & Default Launcher",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        Text(
            text = "Select a preset configuration:\n\nNudge • Gym • Focus\n\nThis will request ROLE_HOME permission to set Scramble as your default launcher.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 32.dp),
            textAlign = TextAlign.Center
        )
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            PresetOption(
                label = "Nudge",
                description = "Balanced friction",
                selected = state.preset == "Nudge",
                onClick = { viewModel.setPreset("Nudge") },
                modifier = Modifier.weight(1f)
            )
            PresetOption(
                label = "Gym",
                description = "High friction",
                selected = state.preset == "Gym",
                onClick = { viewModel.setPreset("Gym") },
                modifier = Modifier.weight(1f)
            )
            PresetOption(
                label = "Focus",
                description = "Maximum friction",
                selected = state.preset == "Focus",
                onClick = { viewModel.setPreset("Focus") },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
        ) {
            Button(onClick = { viewModel.previousStep() }) {
                Text("Back")
            }
            Button(onClick = {
                viewModel.completeOnboarding()
                onComplete()
            }, enabled = state.preset.isNotBlank()) {
                Text("Finish")
            }
        }

        // Safe mode instructions
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(32.dp))
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Safe Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "If Scramble crashes repeatedly, it will enter Safe Mode.\nYou can revert to your previous launcher from Settings > Apps > Default Apps > Home App.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
fun PresetOption(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .padding(8.dp)
            .height(120.dp)
            .clickable { onClick() },
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = label, style = MaterialTheme.typography.titleMedium)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
