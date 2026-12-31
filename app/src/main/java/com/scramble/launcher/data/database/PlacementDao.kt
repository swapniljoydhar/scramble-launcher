package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlacementDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(placements: List<PlacementEntity>)

    @Query("SELECT * FROM placements WHERE sessionSeed = :sessionSeed")
    fun getPlacementsForSession(sessionSeed: Long): Flow<List<PlacementEntity>>

    @Query("SELECT * FROM placements WHERE packageName IN (:packageNames)")
    suspend fun getPlacementsForPackages(packageNames: List<String>): List<PlacementEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM placements)")
    suspend fun hasAnyPlacements(): Boolean

    @Query("DELETE FROM placements WHERE sessionSeed != :currentSeed")
    suspend fun clearOldSessions(currentSeed: Long)
}
