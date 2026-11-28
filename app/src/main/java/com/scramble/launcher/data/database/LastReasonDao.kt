package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface LastReasonDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reason: LastReasonEntity)

    @Query("SELECT * FROM last_reasons WHERE packageName = :packageName")
    suspend fun getReason(packageName: String): LastReasonEntity?

    @Query("DELETE FROM last_reasons WHERE packageName = :packageName")
    suspend fun deleteReason(packageName: String)

    @Query("DELETE FROM last_reasons WHERE timestamp < :before")
    suspend fun deleteOldReasons(before: Long)
}