package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationMetadataDao {

    /**
     * Single-statement increment: one round-trip per held notification instead of a
     * read-modify-write, and race-free by construction (SQLite applies the upsert atomically).
     */
    @Query(
        """INSERT INTO notification_metadata (packageName, count, firstTimestamp, lastTimestamp)
           VALUES (:packageName, 1, :now, :now)
           ON CONFLICT(packageName) DO UPDATE SET
             count = count + 1,
             lastTimestamp = :now,
             firstTimestamp = CASE WHEN firstTimestamp = 0 THEN :now ELSE firstTimestamp END"""
    )
    suspend fun incrementMetadata(packageName: String, now: Long)

    @Query("SELECT * FROM notification_metadata WHERE count > 0")
    fun getPackagesWithUnreadNotifications(): Flow<List<NotificationMetadataEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM notification_metadata WHERE count > 0)")
    suspend fun hasUnreadNotifications(): Boolean

    @Query("UPDATE notification_metadata SET count = 0, firstTimestamp = 0, lastTimestamp = 0 WHERE packageName = :packageName")
    suspend fun clearMetadata(packageName: String)

    @Query("DELETE FROM notification_metadata WHERE packageName IN (:packageNames)")
    suspend fun clearMetadataForPackages(packageNames: List<String>)
}
