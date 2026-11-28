package com.scramble.launcher.domain.model

import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable

@Serializable
enum class AppDial {
    ANCHOR, MOVE, ASK, MAZE
}

@Serializable
data class AppInfo(
    val packageName: String,
    val label: String,
    @Contextual
    val icon: android.graphics.drawable.Drawable?,
    val componentName: String?,
    val frictionDial: AppDial = AppDial.MOVE,
    val isWorkProfile: Boolean = false
) {
    companion object {
        fun fromEntity(entity: com.scramble.launcher.data.database.AppEntity, dial: AppDial): AppInfo {
            return AppInfo(
                packageName = entity.packageName,
                label = entity.label,
                icon = null, // Will be loaded separately
                componentName = entity.componentName,
                frictionDial = dial,
                isWorkProfile = entity.isWorkProfile
            )
        }
    }
}