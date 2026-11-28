package com.scramble.launcher.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session_seeds")
data class SessionSeedEntity(
    @PrimaryKey val sessionId: String,
    val seed: Long,
    val createdAt: Long = System.currentTimeMillis()
)