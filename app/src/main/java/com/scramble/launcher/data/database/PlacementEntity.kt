package com.scramble.launcher.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "placements", indices = [Index(value = ["sessionSeed"], name = "index_placements_sessionSeed")])
data class PlacementEntity(
    @PrimaryKey val packageName: String,
    val page: Int = 0,
    val row: Int = 0,
    val col: Int = 0,
    val zone: Int = 2, // 0=HOT, 1=WARM, 2=COLD
    val sessionSeed: Long = 0
)