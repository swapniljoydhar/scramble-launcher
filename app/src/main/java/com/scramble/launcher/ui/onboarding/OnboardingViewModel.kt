package com.scramble.launcher.ui.onboarding

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.geometry.GeometryEngine.Handedness
import com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.DefaultDockApps
import com.scramble.launcher.domain.repo.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val currentStep: Int = 0,
    val handedness: Handedness = Handedness.RIGHT,
    val selectedAnchors: List<Anchor> = emptyList(),
    val availableApps: List<AppInfo> = emptyList(),
    val drawerGesture: DrawerGesture = DrawerGesture.SWIPE_UP,
    val preset: String = ""
)

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState = _uiState.asStateFlow()

    private val prefs: PreferencesRepository by lazy {
        (getApplication() as? ScrambleApplication)?.getPreferencesRepository()
            ?: throw IllegalStateException("PreferencesRepository not available")
    }

    private val appRepository = (getApplication() as? ScrambleApplication)?.getAppRepository()

    init {
        loadAvailableApps()
    }

    private fun loadAvailableApps() {
        viewModelScope.launch {
            appRepository?.refreshApps()
            val apps = appRepository?.personalApps?.first() ?: emptyList()
            
            // Sort apps to show role-based suggestions first (dialer, browser, camera)
            val sortedApps = apps.sortedWith(compareByDescending { app ->
                val score = when {
                    app.packageName.contains("dialer", ignoreCase = true) || 
                    app.packageName.contains("phone", ignoreCase = true) -> 100
                    app.packageName.contains("browser", ignoreCase = true) || 
                    app.packageName.contains("chrome", ignoreCase = true) -> 90
                    app.packageName.contains("camera", ignoreCase = true) -> 80
                    else -> 0
                }
                score
            })
            
            _uiState.value = _uiState.value.copy(availableApps = sortedApps.take(15))
        }
    }

    fun nextStep() {
        _uiState.value = _uiState.value.copy(currentStep = (_uiState.value.currentStep + 1).coerceAtMost(3))
    }

    fun previousStep() {
        _uiState.value = _uiState.value.copy(currentStep = (_uiState.value.currentStep - 1).coerceAtLeast(0))
    }

    fun setHandedness(handedness: Handedness) {
        _uiState.value = _uiState.value.copy(handedness = handedness)
    }

    fun addAnchor(app: AppInfo) {
        val current = _uiState.value.selectedAnchors.toMutableList()
        if (current.size < 5 && current.none { it.packageName == app.packageName }) {
            current.add(Anchor(packageName = app.packageName, position = current.size))
            _uiState.value = _uiState.value.copy(selectedAnchors = current)
        }
    }

    fun removeAnchor(packageName: String) {
        val current = _uiState.value.selectedAnchors.filter { it.packageName != packageName }
            .mapIndexed { index, anchor -> anchor.copy(position = index) }
        _uiState.value = _uiState.value.copy(selectedAnchors = current)
    }

    fun setDrawerGesture(gesture: DrawerGesture) {
        _uiState.value = _uiState.value.copy(drawerGesture = gesture)
    }

    fun setPreset(preset: String) {
        _uiState.value = _uiState.value.copy(preset = preset)
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefs.setHandedness(_uiState.value.handedness)
            prefs.setAnchors(_uiState.value.selectedAnchors)
            prefs.setDrawerGesture(_uiState.value.drawerGesture)
            val installedApps = appRepository?.personalApps?.first() ?: emptyList()
            prefs.initializeDockAppsIfMissing(DefaultDockApps.select(installedApps))

            // Apply preset
            when (_uiState.value.preset) {
                "Nudge" -> {
                    // Balanced friction - default dials for all apps
                    // No changes needed, defaults are already set
                }
                "Gym" -> {
                    // High friction for social media apps
                    val socialApps = listOf(
                        "com.facebook.katana", "com.instagram.android", "com.twitter.android",
                        "com.zhiliaoapp.musically", "com.snapchat.android", "com.reddit.frontpage"
                    )
                    socialApps.forEach { pkg ->
                        prefs.setDial(pkg, com.scramble.launcher.domain.model.AppDial.MAZE)
                    }
                }
                "Focus" -> {
                    // Maximum friction - set all non-anchor apps to MAZE
                    val apps = appRepository?.personalApps?.first() ?: emptyList()
                    val anchorPkgs = _uiState.value.selectedAnchors.map { it.packageName }.toSet()
                    apps.filter { it.packageName !in anchorPkgs }.forEach { app ->
                        prefs.setDial(app.packageName, com.scramble.launcher.domain.model.AppDial.MAZE)
                    }
                }
            }

            // Request ROLE_HOME
            val application = getApplication<Application>()
            val roleManager = application.getSystemService(android.app.role.RoleManager::class.java)
            val intent = roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            application.startActivity(intent)

            prefs.setOnboardingCompleted(true)
        }
    }
}
