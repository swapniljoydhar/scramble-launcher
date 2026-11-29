package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SessionSeedDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(seed: SessionSeedEntity)

    @Query("SELECT * FROM session_seeds WHERE sessionId = :sessionId")
    suspend fun getSeed(sessionId: String): SessionSeedEntity?

    @Query("SELECT * FROM session_seeds WHERE sessionId = 'last' LIMIT 1")
    suspend fun getLastSeed(): SessionSeedEntity?

    @Query("DELETE FROM session_seeds WHERE createdAt < :before")
    suspend fun deleteOldSeeds(before: Long)
}
