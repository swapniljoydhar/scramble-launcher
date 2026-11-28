package com.scramble.launcher.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notification_metadata")
data class NotificationMetadataEntity(
    @PrimaryKey val packageName: String,
    val count: Int = 0,
    val firstTimestamp: Long = 0,
    val lastTimestamp: Long = 0
)