package com.zjxx.app.game

/**
 * 待练习记录：记录某个字需要重新出现的时间
 *
 * @param char      需要练习的汉字
 * @param activateAt 该字可以重新出现的最早时间（毫秒）
 */
data class PendingPractice(
    val char: String,
    val activateAt: Long
)

/**
 * 游戏状态数据类
 */
data class GameState(
    val mode: GameMode = GameMode.CULTIVATE,
    val hp: Int = 50,
    val score: Int = 0,
    val level: Int = 0,
    val activeChars: List<FallingChar> = emptyList(),
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val timerSeconds: Int = 0,
    val speedMultiplier: Float = 1.0f,
    val cultivateStartTime: Long = 0L,
    val trialSpeedAccumulator: Float = 0f,
    val pendingWrong: String? = null,
    val pendingPractice: List<PendingPractice> = emptyList(),
    val practiceList: List<String> = emptyList(),
    val consecutiveCorrect: Int = 0,
    val totalCorrect: Int = 0,
    val totalWrong: Int = 0,
    val maxStreak: Int = 0,
    val practicedChars: Set<String> = emptySet()
)

/**
 * 创建初始游戏状态
 *
 * @param mode 游戏模式
 * @return 初始状态
 */
fun createInitialState(mode: GameMode): GameState {
    return GameState(
        mode = mode,
        hp = 50,
        score = 0,
        level = 0,
        activeChars = emptyList(),
        isPaused = false,
        isGameOver = false,
        timerSeconds = 0,
        speedMultiplier = when (mode) {
            GameMode.TRIBULATION -> DEFAULT_LEVELS[0].speedMult
            GameMode.CULTIVATE -> 1.0f
            GameMode.TRIAL -> 1.0f
        },
        cultivateStartTime = System.currentTimeMillis(),
        trialSpeedAccumulator = 0f,
        pendingWrong = null,
        pendingPractice = emptyList(),
        practiceList = emptyList(),
        consecutiveCorrect = 0,
        totalCorrect = 0,
        totalWrong = 0,
        maxStreak = 0,
        practicedChars = emptySet()
    )
}
