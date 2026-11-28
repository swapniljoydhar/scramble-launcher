package com.scramble.launcher.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asFlow
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.repo.AppRepository
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
import com.scramble.launcher.domain.geometry.GeometryEngine
import com.scramble.launcher.domain.geometry.SessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow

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
    private val geometryEngine: GeometryEngine by lazy {
        (application as com.scramble.launcher.ScrambleApplication).getGeometryEngine()
    }
    private val sessionManager: SessionManager by lazy {
        (application as com.scramble.launcher.ScrambleApplication).getSessionManager()
    }

    val apps = appRepository.personalApps.distinctUntilChanged()

    // Placements are generated in Compose using GeometryEngine and observed via database
    val placements = sessionManager.sessionSeedLiveData
        .asFlow()
        .flatMapLatest { seed ->
            appRepository.placementsForSeed(seed).distinctUntilChanged()
        }
        .distinctUntilChanged()

    val anchors = prefs.anchors.distinctUntilChanged()

    val grayscaleEnabled = prefs.grayscaleEnabled.distinctUntilChanged()

    val packagesWithUnreadNotifications = appRepository.packagesWithUnreadNotifications.distinctUntilChanged()

    // New seed each session => friction apps get re-scattered, breaking muscle memory.
    private val _sessionSeed = MutableStateFlow(System.currentTimeMillis())
    val sessionSeed = _sessionSeed

    fun reshuffle() {
        _sessionSeed.value = System.currentTimeMillis()
    }
}
