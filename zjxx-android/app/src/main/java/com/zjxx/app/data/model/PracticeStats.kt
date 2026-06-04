package com.zjxx.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class PracticeStats(
    val date: String,
    val charsTyped: Int = 0,
    val correctChars: Int = 0,
    val wrongChars: Int = 0,
    val practiceDurationSeconds: Long = 0,
    val mode: String
)
