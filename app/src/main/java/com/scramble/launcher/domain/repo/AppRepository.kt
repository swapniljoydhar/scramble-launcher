package com.scramble.launcher.domain.repo

import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.Placement
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    val allApps: Flow<List<AppInfo>>
    val personalApps: Flow<List<AppInfo>>
    val workProfileApps: Flow<List<AppInfo>>
    val packagesWithUnreadNotifications: Flow<Set<String>>
    val anchors: Flow<List<Anchor>>

    suspend fun refreshApps()
    suspend fun getApp(packageName: String): AppInfo?

    /** Batch placement lookup: one query for many packages instead of one per caller. */
    suspend fun getPlacementsForPackages(packageNames: List<String>): Map<String, Placement>
    suspend fun hasAnyPlacements(): Boolean
    suspend fun savePlacements(placements: List<Placement>, sessionSeed: Long)
    fun placementsForSeed(seed: Long): Flow<List<Placement>>

    suspend fun setDial(packageName: String, dial: AppDial)
    suspend fun setAnchors(anchors: List<Anchor>)
}
