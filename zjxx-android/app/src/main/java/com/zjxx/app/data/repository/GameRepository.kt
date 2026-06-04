package com.zjxx.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zjxx.app.data.model.GameRecord
import com.zjxx.app.data.model.ThemeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "game_prefs")

class GameRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val KEY_CURRENT_CHARSET = stringPreferencesKey("current_charset_name")
        private val KEY_CULTIVATE_SPEED = intPreferencesKey("cultivate_speed")
        private val KEY_CURRENT_THEME = stringPreferencesKey("current_theme_name")
        private val KEY_UNLOCKED_ACHIEVEMENTS = stringSetPreferencesKey("unlocked_achievements")
        private val KEY_ACHIEVEMENT_UNLOCK_TIMES = stringPreferencesKey("achievement_unlock_times")
        private val KEY_CUSTOM_THEMES = stringPreferencesKey("custom_themes")
    }

    // ---- Game Records ----

    private fun gameRecordKey(charSetName: String) = stringPreferencesKey("record_$charSetName")

    suspend fun saveGameRecord(record: GameRecord) {
        context.gameDataStore.edit { prefs ->
            prefs[gameRecordKey(record.charSetName)] = json.encodeToString(record)
        }
    }

    suspend fun saveGameRecord(charSetName: String, level: Int, trialHighScore: Int) {
        val record = GameRecord(charSetName = charSetName, level = level, trialHighScore = trialHighScore)
        saveGameRecord(record)
    }

    suspend fun loadGameRecord(charSetName: String): GameRecord? {
        val prefs = context.gameDataStore.data.first()
        val jsonStr = prefs[gameRecordKey(charSetName)] ?: return null
        return try {
            json.decodeFromString<GameRecord>(jsonStr)
        } catch (_: Exception) {
            null
        }
    }

    fun gameRecordFlow(charSetName: String): Flow<GameRecord?> {
        return context.gameDataStore.data.map { prefs ->
            val jsonStr = prefs[gameRecordKey(charSetName)] ?: return@map null
            try {
                json.decodeFromString<GameRecord>(jsonStr)
            } catch (_: Exception) {
                null
            }
        }
    }

    // ---- Current Charset ----

    suspend fun saveCurrentCharSetName(name: String) {
        context.gameDataStore.edit { prefs ->
            prefs[KEY_CURRENT_CHARSET] = name
        }
    }

    fun currentCharSetNameFlow(): Flow<String?> {
        return context.gameDataStore.data.map { prefs ->
            prefs[KEY_CURRENT_CHARSET]
        }
    }

    suspend fun loadCurrentCharSetName(): String? {
        return context.gameDataStore.data.first()[KEY_CURRENT_CHARSET]
    }

    // ---- Cultivate Speed ----

    suspend fun saveCultivateSpeed(speed: Int) {
        context.gameDataStore.edit { prefs ->
            prefs[KEY_CULTIVATE_SPEED] = speed
        }
    }

    fun cultivateSpeedFlow(): Flow<Int> {
        return context.gameDataStore.data.map { prefs ->
            prefs[KEY_CULTIVATE_SPEED] ?: 1
        }
    }

    suspend fun loadCultivateSpeed(): Int {
        return context.gameDataStore.data.first()[KEY_CULTIVATE_SPEED] ?: 1
    }

    // ---- Current Theme ----

    suspend fun saveCurrentThemeName(name: String) {
        context.gameDataStore.edit { prefs ->
            prefs[KEY_CURRENT_THEME] = name
        }
    }

    fun currentThemeNameFlow(): Flow<String?> {
        return context.gameDataStore.data.map { prefs ->
            prefs[KEY_CURRENT_THEME]
        }
    }

    suspend fun loadCurrentThemeName(): String? {
        return context.gameDataStore.data.first()[KEY_CURRENT_THEME]
    }

    // ---- Custom Themes ----

    suspend fun saveCustomTheme(theme: ThemeConfig) {
        context.gameDataStore.edit { prefs ->
            val current = prefs[KEY_CUSTOM_THEMES]?.let {
                try { json.decodeFromString<List<ThemeConfig>>(it) } catch (_: Exception) { emptyList() }
            } ?: emptyList()
            val filtered = current.filter { it.name != theme.name }
            prefs[KEY_CUSTOM_THEMES] = json.encodeToString(filtered + theme)
        }
    }

    suspend fun deleteCustomTheme(themeName: String) {
        context.gameDataStore.edit { prefs ->
            val current = prefs[KEY_CUSTOM_THEMES]?.let {
                try { json.decodeFromString<List<ThemeConfig>>(it) } catch (_: Exception) { emptyList() }
            } ?: emptyList()
            prefs[KEY_CUSTOM_THEMES] = json.encodeToString(current.filter { it.name != themeName })
        }
    }

    fun customThemesFlow(): Flow<List<ThemeConfig>> {
        return context.gameDataStore.data.map { prefs ->
            prefs[KEY_CUSTOM_THEMES]?.let {
                try { json.decodeFromString<List<ThemeConfig>>(it) } catch (_: Exception) { emptyList() }
            } ?: emptyList()
        }
    }

    suspend fun loadCustomThemes(): List<ThemeConfig> {
        return context.gameDataStore.data.first()[KEY_CUSTOM_THEMES]?.let {
            try { json.decodeFromString<List<ThemeConfig>>(it) } catch (_: Exception) { emptyList() }
        } ?: emptyList()
    }

    // ---- Achievements ----

    suspend fun unlockAchievement(achievementId: String, unlockedAt: Long = System.currentTimeMillis()) {
        context.gameDataStore.edit { prefs ->
            val current = prefs[KEY_UNLOCKED_ACHIEVEMENTS] ?: emptySet()
            prefs[KEY_UNLOCKED_ACHIEVEMENTS] = current + achievementId
            // Store unlock timestamp as JSON map string
            val timesMap = prefs[KEY_ACHIEVEMENT_UNLOCK_TIMES]?.let {
                try { json.decodeFromString<Map<String, Long>>(it) } catch (_: Exception) { emptyMap() }
            } ?: emptyMap()
            prefs[KEY_ACHIEVEMENT_UNLOCK_TIMES] = json.encodeToString(timesMap + (achievementId to unlockedAt))
        }
    }

    fun unlockedAchievementsFlow(): Flow<Set<String>> {
        return context.gameDataStore.data.map { prefs ->
            prefs[KEY_UNLOCKED_ACHIEVEMENTS] ?: emptySet()
        }
    }

    suspend fun loadUnlockedAchievements(): Set<String> {
        return context.gameDataStore.data.first()[KEY_UNLOCKED_ACHIEVEMENTS] ?: emptySet()
    }

    suspend fun loadAchievementUnlockTime(achievementId: String): Long? {
        val prefs = context.gameDataStore.data.first()
        val timesJson = prefs[KEY_ACHIEVEMENT_UNLOCK_TIMES] ?: return null
        return try {
            val map = json.decodeFromString<Map<String, Long>>(timesJson)
            map[achievementId]
        } catch (_: Exception) {
            null
        }
    }
}
