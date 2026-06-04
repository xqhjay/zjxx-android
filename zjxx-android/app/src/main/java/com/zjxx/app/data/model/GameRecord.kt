package com.zjxx.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class GameRecord(
    val charSetName: String,
    val level: Int = 0,
    val trialHighScore: Int = 0
)
