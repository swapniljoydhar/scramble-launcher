package com.scramble.launcher.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Anchor(
    val packageName: String,
    val position: Int
)