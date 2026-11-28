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

    @Query("SELECT * FROM gate_logs WHERE appPackage = :packageName ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getLogsForApp(packageName: String, limit: Int): List<GateLogEntity>

    @Query("SELECT * FROM gate_logs WHERE timestamp > :since ORDER BY timestamp DESC")
    suspend fun getLogsSince(since: Long): List<GateLogEntity>

    @Query("SELECT appPackage, COUNT(*) as count FROM gate_logs WHERE timestamp > :since AND outcome = 0 GROUP BY appPackage")
    suspend fun getOpenedCountsSince(since: Long): List<OpenedCountResult>

    @Query("SELECT COUNT(*) FROM gate_logs WHERE timestamp > :since AND outcome = 0")
    suspend fun getTotalOpenedSince(since: Long): Int

    @Query("DELETE FROM gate_logs WHERE timestamp < :before")
    suspend fun deleteOldLogs(before: Long)
}

data class OpenedCountResult(
    val appPackage: String,
    val count: Int
)