package com.zjxx.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class CharSet(
    val title: String,
    val words: List<String>,
    val wordsPerGroup: Int = 10
)
