package com.scramble.launcher.domain.model

enum class Zone {
    HOT, WARM, COLD
}

data class Placement(
    val packageName: String,
    val page: Int,
    val row: Int,
    val col: Int,
    val zone: Zone,
    val sessionSeed: Long
)