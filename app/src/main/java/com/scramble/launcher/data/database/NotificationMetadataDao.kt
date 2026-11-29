package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationMetadataDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metadata: NotificationMetadataEntity)

    @Query("SELECT * FROM notification_metadata WHERE packageName = :packageName")
    suspend fun getMetadata(packageName: String): NotificationMetadataEntity?

    @Query("SELECT * FROM notification_metadata")
    fun getAllMetadata(): Flow<List<NotificationMetadataEntity>>

    @Query("SELECT * FROM notification_metadata WHERE count > 0")
    fun getPackagesWithUnreadNotifications(): Flow<List<NotificationMetadataEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM notification_metadata WHERE count > 0)")
    suspend fun hasUnreadNotifications(): Boolean

    @Query("DELETE FROM notification_metadata WHERE packageName = :packageName")
    suspend fun deleteMetadata(packageName: String)

    @Query("UPDATE notification_metadata SET count = 0, firstTimestamp = 0, lastTimestamp = 0 WHERE packageName = :packageName")
    suspend fun clearMetadata(packageName: String)
}
