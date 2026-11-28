package com.scramble.launcher.data.database

import androidx.room.Entity

@Entity(tableName = "apps", primaryKeys = ["packageName", "isWorkProfile"])
data class AppEntity(
    val packageName: String,
    val label: String,
    val iconResource: String? = null,
    val componentName: String? = null,
    val frictionDial: Int = 1, // MOVE = 1 default
    val isWorkProfile: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
)
