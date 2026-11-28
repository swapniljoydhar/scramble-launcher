package com.scramble.launcher.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "gate_logs",
    indices = [
        Index(value = ["appPackage", "timestamp"]),
        Index(value = ["timestamp"])
    ]
)
data class GateLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appPackage: String,
    val outcome: Int, // 0=opened, 1=aborted, 2=bypassed
    val timestamp: Long = System.currentTimeMillis()
)