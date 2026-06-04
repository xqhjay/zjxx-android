package com.zjxx.app.game

import kotlin.random.Random

/**
 * 核心游戏引擎
 *
 * 管理游戏状态更新、字符生成、输入处理和练习系统。
 * 游戏循环由 Compose LaunchedEffect + delay(16) 驱动（约 60fps）。
 *
 * @param charProvider 提供可用字符的函数，由 CharSetManager 注入
 */
class GameEngine(
    private val charProvider: () -> List<String> = { emptyList() }
) {

    companion object {
        const val MAX_ACTIVE_CHARS = 5
        const val SPAWN_INTERVAL_MS = 2500L
        const val PRACTICE_DELAY_MS = 10_000L
        const val PRACTICE_REAPPEAR_PROBABILITY = 0.5f
        const val CONSECUTIVE_CORRECT_TO_CLEAR = 2
        const val DEDUP_RETRIES = 10
        const val MAX_HP = 50
        const val TRIBULATION_DURATION_SECONDS = 240 // 4分钟

        // 速度基准：以 1080p 60Hz 为基准，转为 px/s
        private const val REFERENCE_HEIGHT = 1080f
        private const val REFERENCE_FPS = 60f
        private const val BASE_SPEED_MIN_PX = 0.5f * REFERENCE_FPS * 2 // 60 px/s @ 1080p
        private const val BASE_SPEED_MAX_PX = 1.2f * REFERENCE_FPS * 2 // 144 px/s @ 1080p
    }

    private var nextId: Long = 0L
    private var lastSpawnTime: Long = 0L
    private var lastSpeedUpdateTime: Long = 0L
    private var tribulationStartTime: Long = 0L
    private var state: GameState = createInitialState(GameMode.CULTIVATE)

    // 字库索引（循环使用）
    private var charBankIndex = 0
    private var shuffledBank: List<String> = emptyList()

    // 屏幕高度（用于速度缩放）
    private var screenHeight: Float = 1920f

    /** 设置屏幕高度，用于速度等比缩放 */
    fun setScreenHeight(height: Float) {
        screenHeight = height.coerceAtLeast(480f)
    }

    /** 获取当前游戏状态（只读） */
    fun getState(): GameState = state

    /** 重置游戏状态 */
    fun reset(mode: GameMode) {
        val availableChars = charProvider()
        shuffledBank = availableChars.shuffled()
        charBankIndex = 0
        state = createInitialState(mode)
        nextId = 0L
        lastSpawnTime = 0L
        lastSpeedUpdateTime = System.currentTimeMillis()
        tribulationStartTime = if (mode == GameMode.TRIBULATION) System.currentTimeMillis() else 0L
    }

    /** 暂停/恢复 */
    fun togglePause() {
        state = state.copy(isPaused = !state.isPaused)
    }

    /**
     * 获取下一个字（打乱后循环取用，修炼模式优先未练字、练习字有更高概率）
     */
    private fun nextChar(): String {
        val availableChars = charProvider()
        if (availableChars.isEmpty()) return "一"

        // 修炼模式：练习列表中的字有 50% 概率被选中
        if (state.mode == GameMode.CULTIVATE && state.practiceList.isNotEmpty() && Random.nextFloat() < PRACTICE_REAPPEAR_PROBABILITY) {
            return state.practiceList.random()
        }

        // 修炼模式：80% 概率优先出未练过的字
        if (state.mode == GameMode.CULTIVATE) {
            val unpracticed = availableChars.filter { it !in state.practicedChars }
            if (unpracticed.isEmpty()) {
                state = state.copy(practicedChars = emptySet())
            }
            if (unpracticed.isNotEmpty() && Random.nextFloat() < 0.8f) {
                return unpracticed.random()
            }
        }

        val ch = shuffledBank.getOrNull(charBankIndex) ?: availableChars.random()
        charBankIndex = (charBankIndex + 1) % shuffledBank.size.coerceAtLeast(1)
        return ch
    }

    /**
     * 生成一个新的下落字符
     */
    fun spawnChar(): GameState {
        if (state.activeChars.size >= MAX_ACTIVE_CHARS) return state
        if (state.isPaused || state.isGameOver) return state

        val availableChars = charProvider()
        if (availableChars.isEmpty()) return state

        val activeCharSet = state.activeChars.map { it.char }.toSet()

        var char = nextChar()
        // 同屏不能出现一样的字，最多重试 10 次
        for (retry in 0 until DEDUP_RETRIES) {
            if (char in activeCharSet) {
                char = nextChar()
            } else {
                break
            }
        }

        val speedMult = getSpeedMultiplier()
        val baseSpeedPx = Random.nextFloat() * (BASE_SPEED_MAX_PX - BASE_SPEED_MIN_PX) + BASE_SPEED_MIN_PX
        val heightScale = screenHeight / REFERENCE_HEIGHT
        val speed = baseSpeedPx * speedMult * heightScale

        // X轴：0.1 ~ 0.9 归一化，避免边缘
        val x = Random.nextFloat() * 0.8f + 0.1f
        // Y轴：从屏幕上方外开始 (-30 ~ -120 像素)
        val y = -(30f + Random.nextFloat() * 90f)

        val newChar = FallingChar(
            char = char,
            x = x,
            y = y,
            speed = speed,
            id = nextId++
        )

        state = state.copy(activeChars = state.activeChars + newChar)
        return state
    }

    /**
     * 每帧更新
     *
     * @param deltaTime 帧间隔（秒）
     * @return 更新后的状态
     */
    fun update(deltaTime: Float): GameState {
        if (state.isPaused || state.isGameOver) return state

        // 移动所有字符
        val movedChars = state.activeChars.map { char ->
            char.copy(y = char.y + char.speed * deltaTime)
        }

        // 检测超出屏幕底部的字符（y >= screenHeight）
        val offScreenChars = movedChars.filter { it.y >= screenHeight }
        val onScreenChars = movedChars.filter { it.y < screenHeight }

        val hpLoss = offScreenChars.size * 2 // 掉出屏幕扣 2 点血
        val newHp = (state.hp - hpLoss).coerceAtLeast(0)

        // 修炼模式：掉落的字加入练习列表
        val newPracticeList = if (state.mode == GameMode.CULTIVATE) {
            state.practiceList + offScreenChars.map { it.char }.filter { it !in state.practiceList }
        } else {
            state.practiceList
        }

        // 处理 pendingPractice：检查是否到了可以重新出现的时间
        val now = System.currentTimeMillis()
        val newlyActivatedPractice = mutableListOf<String>()
        val remainingPending = state.pendingPractice.filter { pending ->
            if (pending.activateAt <= now) {
                newlyActivatedPractice.add(pending.char)
                false
            } else {
                true
            }
        }

        val finalPracticeList = if (state.mode == GameMode.CULTIVATE) {
            newPracticeList + newlyActivatedPractice.filter { it !in newPracticeList }
        } else {
            newPracticeList
        }

        // 试炼模式：每15秒加速
        var newSpeedMultiplier = state.speedMultiplier
        if (state.mode == GameMode.TRIAL) {
            val elapsedSinceLastUpdate = (now - lastSpeedUpdateTime) / 1000f
            if (elapsedSinceLastUpdate >= 15f) {
                newSpeedMultiplier = state.speedMultiplier + 0.1f
                lastSpeedUpdateTime = now
            }
        }

        // 渡劫模式：4分钟倒计时（基于真实时间）
        var newTimerSeconds = state.timerSeconds
        if (state.mode == GameMode.TRIBULATION) {
            val elapsedMs = now - tribulationStartTime
            newTimerSeconds = (elapsedMs / 1000).toInt()
        }

        val isGameOver = newHp <= 0 ||
            (state.mode == GameMode.TRIBULATION && newTimerSeconds >= TRIBULATION_DURATION_SECONDS)

        state = state.copy(
            activeChars = onScreenChars,
            hp = newHp,
            isGameOver = isGameOver,
            practiceList = finalPracticeList,
            pendingPractice = remainingPending,
            timerSeconds = newTimerSeconds,
            speedMultiplier = newSpeedMultiplier
        )

        return state
    }

    /**
     * 处理用户输入
     *
     * @param inputChar 用户输入的汉字
     * @return 更新后的状态，以及是否匹配成功
     */
    fun processInput(inputChar: String): Pair<GameState, Boolean> {
        if (state.isPaused || state.isGameOver) return state to false

        // 查找匹配的字符（取 y 最大的，即最靠近底部的）
        val matchedChar = state.activeChars
            .filter { it.char == inputChar }
            .maxByOrNull { it.y }

        if (matchedChar != null) {
            // 正确输入：消除该字
            val newActiveChars = state.activeChars.filter { it.id != matchedChar.id }
            val newScore = state.score + 10 // 原始游戏加 10 分
            val newTotalCorrect = state.totalCorrect + 1
            val newConsecutiveCorrect = state.consecutiveCorrect + 1
            val newMaxStreak = maxOf(state.maxStreak, newConsecutiveCorrect)

            // 修炼模式：记录已练字
            val newPracticedChars = if (state.mode == GameMode.CULTIVATE) {
                state.practicedChars + inputChar
            } else {
                state.practicedChars
            }

            // 修炼模式练习系统逻辑
            var newPracticeList = state.practiceList
            var newPendingPractice = state.pendingPractice
            var newPendingWrong = state.pendingWrong
            var finalConsecutiveCorrect = newConsecutiveCorrect

            if (state.mode == GameMode.CULTIVATE) {
                val pendingWrongChar = state.pendingWrong
                if (pendingWrongChar != null) {
                    // 如果之前有 pendingWrong，当前匹配到的字就是用户本想打的字
                    // 将 pendingWrong 加入练习列表
                    newPendingPractice = newPendingPractice + PendingPractice(
                        char = pendingWrongChar,
                        activateAt = System.currentTimeMillis() + PRACTICE_DELAY_MS
                    )
                    newPendingWrong = null
                    finalConsecutiveCorrect = 0
                } else {
                    // 连续正确 2 次后清除练习状态
                    if (finalConsecutiveCorrect >= CONSECUTIVE_CORRECT_TO_CLEAR) {
                        newPracticeList = emptyList()
                        newPendingPractice = emptyList()
                        finalConsecutiveCorrect = 0
                    }
                }
            }

            state = state.copy(
                activeChars = newActiveChars,
                score = newScore,
                totalCorrect = newTotalCorrect,
                consecutiveCorrect = finalConsecutiveCorrect,
                maxStreak = newMaxStreak,
                practiceList = newPracticeList,
                pendingPractice = newPendingPractice,
                pendingWrong = newPendingWrong,
                practicedChars = newPracticedChars
            )

            return state to true
        } else {
            // 错误输入：扣 1 点血
            val newHp = (state.hp - 1).coerceAtLeast(0)
            val newTotalWrong = state.totalWrong + 1

            var newPendingWrong = state.pendingWrong
            var newConsecutiveCorrect = state.consecutiveCorrect

            if (state.mode == GameMode.CULTIVATE) {
                newPendingWrong = inputChar
                newConsecutiveCorrect = 0
            }

            state = state.copy(
                hp = newHp,
                totalWrong = newTotalWrong,
                pendingWrong = newPendingWrong,
                consecutiveCorrect = newConsecutiveCorrect,
                isGameOver = newHp <= 0
            )

            return state to false
        }
    }

    /**
     * 计算当前速度倍率
     */
    fun getSpeedMultiplier(): Float {
        return when (state.mode) {
            GameMode.TRIBULATION -> {
                val levelIndex = state.level.coerceIn(0, DEFAULT_LEVELS.lastIndex)
                DEFAULT_LEVELS[levelIndex].speedMult
            }
            GameMode.CULTIVATE -> state.speedMultiplier
            GameMode.TRIAL -> state.speedMultiplier
        }
    }

    /**
     * 设置修炼模式的速度倍率
     */
    fun setCultivateSpeed(multiplier: Float) {
        if (state.mode == GameMode.CULTIVATE) {
            state = state.copy(speedMultiplier = multiplier.coerceIn(0.1f, 5.0f))
        }
    }

    /**
     * 重置修炼模式开始时间（用于速度设置后正式开始计时）
     */
    fun resetCultivateStartTime() {
        state = state.copy(cultivateStartTime = System.currentTimeMillis())
    }

    /**
     * 升级（渡劫模式）
     */
    fun levelUp() {
        if (state.mode == GameMode.TRIBULATION && state.level < DEFAULT_LEVELS.lastIndex) {
            state = state.copy(level = state.level + 1)
        }
    }

    /**
     * 检查是否应该生成新字符
     */
    fun shouldSpawn(currentTimeMs: Long): Boolean {
        if (lastSpawnTime == 0L) {
            lastSpawnTime = currentTimeMs
            return true
        }
        if (currentTimeMs - lastSpawnTime >= SPAWN_INTERVAL_MS) {
            lastSpawnTime = currentTimeMs
            return true
        }
        return false
    }

    /**
     * 获取渡劫结果
     */
    fun getTribulationResult(): TribulationResult? {
        if (state.mode != GameMode.TRIBULATION || !state.isGameOver) return null
        val isSuccess = state.hp > 0
        return TribulationResult(
            level = state.level,
            score = state.score,
            isSuccess = isSuccess
        )
    }
}

/**
 * 渡劫结果数据
 */
data class TribulationResult(
    val level: Int,
    val score: Int,
    val isSuccess: Boolean
)
