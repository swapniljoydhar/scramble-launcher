package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(apps: List<AppEntity>)

    @Update
    suspend fun updateAll(apps: List<AppEntity>)

    @Query("SELECT * FROM apps ORDER BY label ASC, isWorkProfile ASC")
    fun getAllApps(): Flow<List<AppEntity>>

    @Query("SELECT * FROM apps WHERE packageName = :packageName ORDER BY isWorkProfile ASC LIMIT 1")
    suspend fun getApp(packageName: String): AppEntity?

    @Query("SELECT * FROM apps WHERE packageName = :packageName")
    suspend fun getAppsForPackage(packageName: String): List<AppEntity>

    @Query("SELECT * FROM apps WHERE isWorkProfile = :isWorkProfile ORDER BY label ASC")
    fun getAppsByProfile(isWorkProfile: Boolean): Flow<List<AppEntity>>

    @Query("SELECT * FROM apps WHERE frictionDial = :dial")
    fun getAppsByDial(dial: Int): Flow<List<AppEntity>>

    @Query("DELETE FROM apps WHERE isWorkProfile = :isWorkProfile AND packageName NOT IN (:packageNames)")
    suspend fun deleteMissingApps(isWorkProfile: Boolean, packageNames: List<String>)

    @Query("DELETE FROM apps WHERE isWorkProfile = :isWorkProfile")
    suspend fun deleteProfileApps(isWorkProfile: Boolean)
}
