package com.scramble.launcher.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "last_reasons")
data class LastReasonEntity(
    @PrimaryKey val packageName: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)