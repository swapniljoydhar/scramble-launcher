package com.scramble.launcher.domain.repo

import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.Placement
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    val allApps: Flow<List<AppInfo>>
    val personalApps: Flow<List<AppInfo>>
    val workProfileApps: Flow<List<AppInfo>>
    val packagesWithUnreadNotifications: Flow<Set<String>>

    suspend fun refreshApps()
    suspend fun getApp(packageName: String): AppInfo?
    suspend fun getPlacement(packageName: String): Placement?
    suspend fun savePlacements(placements: List<Placement>, sessionSeed: Long)
    suspend fun clearOldPlacements(currentSeed: Long)
    fun getAppsByDial(dial: AppDial): Flow<List<AppInfo>>
    suspend fun setDial(packageName: String, dial: AppDial)
    suspend fun getDial(packageName: String): AppDial
    suspend fun setAnchors(anchors: List<Anchor>)
    val anchors: Flow<List<Anchor>>
    fun placementsForSeed(seed: Long): Flow<List<Placement>>
}
