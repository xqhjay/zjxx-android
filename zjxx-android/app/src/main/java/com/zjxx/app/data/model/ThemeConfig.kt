package com.zjxx.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ThemeConfig(
    val name: String,
    val isDark: Boolean = true,
    val backgroundColor: Long,
    val surfaceColor: Long,
    val textColor: Long,
    val accentColor: Long,
    val hpBarColor: Long,
    val backgroundImageUri: String? = null
)

val PRESET_THEMES: List<ThemeConfig> = listOf(
    ThemeConfig(
        name = "修仙暗色",
        isDark = true,
        backgroundColor = 0xFF0D0D1A,
        surfaceColor = 0xFF1A1A3E,
        textColor = 0xFFD4A574,
        accentColor = 0xFFFFD700,
        hpBarColor = 0xFFFF4444
    ),
    ThemeConfig(
        name = "水墨丹青",
        isDark = false,
        backgroundColor = 0xFFF5F0E8,
        surfaceColor = 0xFFE8E0D0,
        textColor = 0xFF2C2C2C,
        accentColor = 0xFF8B4513,
        hpBarColor = 0xFFC0392B
    ),
    ThemeConfig(
        name = "碧海青天",
        isDark = true,
        backgroundColor = 0xFF0A1628,
        surfaceColor = 0xFF162D50,
        textColor = 0xFF7EC8E3,
        accentColor = 0xFF00BCD4,
        hpBarColor = 0xFF4CAF50
    ),
    ThemeConfig(
        name = "紫气东来",
        isDark = true,
        backgroundColor = 0xFF1A0A2E,
        surfaceColor = 0xFF2D1B4E,
        textColor = 0xFFE1BEE7,
        accentColor = 0xFFCE93D8,
        hpBarColor = 0xFFEF5350
    )
)
