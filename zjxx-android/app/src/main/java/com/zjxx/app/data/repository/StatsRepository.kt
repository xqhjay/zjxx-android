package com.zjxx.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zjxx.app.data.model.PracticeStats
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.statsDataStore: DataStore<Preferences> by preferencesDataStore(name = "stats_prefs")

class StatsRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private fun statsKey(date: String) = stringPreferencesKey("stats_$date")

    // ---- Save / Load Daily Stats ----

    suspend fun savePracticeStats(
        date: String,
        charsTyped: Int,
        correctChars: Int,
        wrongChars: Int,
        practiceDurationSeconds: Long,
        mode: String
    ) {
        val stats = PracticeStats(
            date = date,
            charsTyped = charsTyped,
            correctChars = correctChars,
            wrongChars = wrongChars,
            practiceDurationSeconds = practiceDurationSeconds,
            mode = mode
        )
        saveDailyStats(stats)
    }

    suspend fun saveDailyStats(stats: PracticeStats) {
        context.statsDataStore.edit { prefs ->
            val existing = loadDailyStats(stats.date)
            val merged = if (existing != null) {
                existing.copy(
                    charsTyped = existing.charsTyped + stats.charsTyped,
                    correctChars = existing.correctChars + stats.correctChars,
                    wrongChars = existing.wrongChars + stats.wrongChars,
                    practiceDurationSeconds = existing.practiceDurationSeconds + stats.practiceDurationSeconds
                )
            } else {
                stats
            }
            prefs[statsKey(stats.date)] = json.encodeToString(merged)
        }
    }

    suspend fun loadDailyStats(date: String): PracticeStats? {
        val prefs = context.statsDataStore.data.first()
        val jsonStr = prefs[statsKey(date)] ?: return null
        return try {
            json.decodeFromString<PracticeStats>(jsonStr)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadStatsForDateRange(startDate: String, endDate: String): List<PracticeStats> {
        val prefs = context.statsDataStore.data.first()
        val results = mutableListOf<PracticeStats>()
        // Date format is yyyy-MM-dd, lexicographic comparison works
        prefs.asMap().forEach { (_, value) ->
            val jsonStr = value as? String ?: return@forEach
            try {
                val stats = json.decodeFromString<PracticeStats>(jsonStr)
                if (stats.date in startDate..endDate) {
                    results.add(stats)
                }
            } catch (_: Exception) {
                // Skip malformed entries
            }
        }
        return results.sortedBy { it.date }
    }

    // ---- Aggregate Stats ----

    data class AggregateStats(
        val totalPracticeSeconds: Long = 0,
        val totalCharsTyped: Int = 0,
        val totalCorrectChars: Int = 0,
        val totalWrongChars: Int = 0,
        val averageAccuracy: Float = 0f,
        val totalDaysPracticed: Int = 0
    )

    suspend fun calculateAggregateStats(startDate: String, endDate: String): AggregateStats {
        val statsList = loadStatsForDateRange(startDate, endDate)
        if (statsList.isEmpty()) return AggregateStats()

        val totalSeconds = statsList.sumOf { it.practiceDurationSeconds }
        val totalChars = statsList.sumOf { it.charsTyped }
        val totalCorrect = statsList.sumOf { it.correctChars }
        val totalWrong = statsList.sumOf { it.wrongChars }
        val accuracy = if (totalChars > 0) {
            totalCorrect.toFloat() / totalChars.toFloat()
        } else {
            0f
        }

        return AggregateStats(
            totalPracticeSeconds = totalSeconds,
            totalCharsTyped = totalChars,
            totalCorrectChars = totalCorrect,
            totalWrongChars = totalWrong,
            averageAccuracy = accuracy,
            totalDaysPracticed = statsList.size
        )
    }

    suspend fun calculateAllTimeAggregateStats(): AggregateStats {
        // Use a very wide date range to capture all stats
        return calculateAggregateStats("2000-01-01", "2099-12-31")
    }
}
