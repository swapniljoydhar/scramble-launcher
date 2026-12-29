package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GateLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: GateLogEntity)

    @Query("SELECT * FROM gate_logs WHERE timestamp > :since ORDER BY timestamp DESC")
    fun getLogsSince(since: Long): Flow<List<GateLogEntity>>

    @Query("SELECT COUNT(*) FROM gate_logs WHERE appPackage = :packageName AND timestamp > :since AND outcome = 0")
    suspend fun getOpenedCountSince(packageName: String, since: Long): Int

    @Query("SELECT COUNT(*) FROM gate_logs WHERE timestamp > :since AND outcome = 0")
    suspend fun getTotalOpenedSince(since: Long): Int

    /**
     * Outcome counts within the app's most recent [limit] logs — identical semantics to the old
     * "fetch 100 rows and count in Kotlin", but aggregated in SQL and returning at most 3 rows.
     */
    @Query(
        """SELECT outcome, COUNT(*) AS count
           FROM (SELECT outcome FROM gate_logs WHERE appPackage = :packageName ORDER BY timestamp DESC LIMIT :limit)
           GROUP BY outcome"""
    )
    suspend fun getOutcomeCountsLast(packageName: String, limit: Int): List<OutcomeCountResult>

    @Query("DELETE FROM gate_logs WHERE timestamp < :before")
    suspend fun deleteOldLogs(before: Long)
}

data class OutcomeCountResult(val outcome: Int, val count: Int)
