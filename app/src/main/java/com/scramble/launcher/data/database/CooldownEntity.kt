package com.scramble.launcher.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cooldowns")
data class CooldownEntity(
    @PrimaryKey val packageName: String,
    val cooldownUntilMs: Long = 0
)