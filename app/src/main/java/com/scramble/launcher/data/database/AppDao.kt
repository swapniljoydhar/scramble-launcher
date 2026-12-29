package com.scramble.launcher.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(apps: List<AppEntity>)

    @Query("SELECT * FROM apps ORDER BY label ASC, isWorkProfile ASC")
    fun getAllApps(): Flow<List<AppEntity>>

    @Query("SELECT * FROM apps WHERE packageName = :packageName ORDER BY isWorkProfile ASC LIMIT 1")
    suspend fun getApp(packageName: String): AppEntity?

    @Query("SELECT * FROM apps WHERE isWorkProfile = :isWorkProfile ORDER BY label ASC")
    fun getAppsByProfile(isWorkProfile: Boolean): Flow<List<AppEntity>>

    @Query("SELECT packageName, label FROM apps WHERE packageName IN (:packageNames)")
    suspend fun getLabelsForPackages(packageNames: List<String>): List<AppLabelResult>

    @Query("DELETE FROM apps WHERE isWorkProfile = :isWorkProfile AND packageName NOT IN (:packageNames)")
    suspend fun deleteMissingApps(isWorkProfile: Boolean, packageNames: List<String>)

    @Query("DELETE FROM apps WHERE isWorkProfile = :isWorkProfile")
    suspend fun deleteProfileApps(isWorkProfile: Boolean)
}

data class AppLabelResult(val packageName: String, val label: String)
