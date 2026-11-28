package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CooldownDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cooldown: CooldownEntity)

    @Query("SELECT * FROM cooldowns WHERE packageName = :packageName")
    suspend fun getCooldown(packageName: String): CooldownEntity?

    @Query("DELETE FROM cooldowns WHERE packageName = :packageName")
    suspend fun deleteCooldown(packageName: String)

    @Query("DELETE FROM cooldowns WHERE cooldownUntilMs < :now")
    suspend fun cleanExpired(now: Long)
}