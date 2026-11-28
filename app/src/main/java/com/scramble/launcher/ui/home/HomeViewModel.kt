package com.scramble.launcher.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.repo.AppRepository
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.geometry.SessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    application: Application,
) : AndroidViewModel(application) {

    val prefs: PreferencesRepository by lazy {
        (application as com.scramble.launcher.ScrambleApplication).getPreferencesRepository()
    }
    val appRepository: AppRepository by lazy {
        (application as com.scramble.launcher.ScrambleApplication).getAppRepository()
    }
    private val sessionManager: SessionManager by lazy {
        (application as com.scramble.launcher.ScrambleApplication).getSessionManager()
    }

    val apps = appRepository.personalApps.distinctUntilChanged()

    // Placements are generated in Compose using GeometryEngine and observed via database
    val sessionSeed: StateFlow<Long> = sessionManager.sessionSeedLiveData
        .asFlow()
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, sessionManager.getCurrentSeed())

    val placements = sessionSeed
        .flatMapLatest { seed ->
            appRepository.placementsForSeed(seed).distinctUntilChanged()
        }
        .distinctUntilChanged()

    val anchors = prefs.anchors.distinctUntilChanged()

    val grayscaleEnabled = prefs.grayscaleEnabled.distinctUntilChanged()

    val packagesWithUnreadNotifications = appRepository.packagesWithUnreadNotifications.distinctUntilChanged()

    // SessionManager is the single source for the visible layout and saved placements.
    fun reshuffle() {
        sessionManager.startNewSession()
    }
}
