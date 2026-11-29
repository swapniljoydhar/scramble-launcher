package com.scramble.launcher.domain.model

data class HomeFolder(
    val id: String,
    val name: String,
    val packageNames: List<String>,
    val page: Int,
    val row: Int,
    val col: Int,
    val grayscaleEnabled: Boolean? = null
)
