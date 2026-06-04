package com.zjxx.app.ui.screens

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjxx.app.audio.SoundManager
import com.zjxx.app.data.repository.GameRepository
import com.zjxx.app.data.repository.StatsRepository
import com.zjxx.app.game.DEFAULT_LEVELS
import com.zjxx.app.game.FallingChar
import com.zjxx.app.game.GameEngine
import com.zjxx.app.game.GameMode
import com.zjxx.app.game.GameState
import com.zjxx.app.game.TribulationResult
import com.zjxx.app.ui.components.HpBar
import com.zjxx.app.util.HapticManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 游戏主界面
 *
 * @param mode 游戏模式
 * @param charProvider 提供可用字符的函数
 * @param onBack 返回主菜单回调
 * @param onGameOver 游戏结束回调（传入最终分数）
 * @param gameRepository 游戏数据仓库
 * @param statsRepository 统计数据仓库
 */
@Composable
fun GameScreen(
    mode: GameMode,
    charProvider: () -> List<String>,
    onBack: () -> Unit,
    onGameOver: (Int) -> Unit,
    gameRepository: GameRepository? = null,
    statsRepository: StatsRepository? = null
) {
    val context = LocalContext.current
    val engine = remember { GameEngine(charProvider) }
    var gameState by remember { mutableStateOf<GameState>(engine.getState()) }
    var inputText by remember { mutableStateOf("") }
    var showDamageFlash by remember { mutableStateOf(false) }
    var showSpeedSelector by remember { mutableStateOf(false) }
    var showPauseOverlay by remember { mutableStateOf(false) }
    var showGameOverOverlay by remember { mutableStateOf(false) }
    var showTribulationResult by remember { mutableStateOf<TribulationResult?>(null) }
    var isFocusMode by remember { mutableStateOf(false) }
    var previousHp by remember { mutableStateOf<Int>(gameState.hp) }
    var isGameStarted by remember { mutableStateOf(mode != GameMode.CULTIVATE) }
    var speedSelectorPausedGame by remember { mutableStateOf(false) }

    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val backgroundColor = MaterialTheme.colorScheme.background

    // 音效和触觉管理器
    val soundManager = remember { SoundManager(context) }

    DisposableEffect(Unit) {
        onDispose {
            soundManager.release()
        }
    }

    // 游戏主循环：约60fps
    LaunchedEffect(Unit) {
        engine.reset(mode)
        gameState = engine.getState()
        previousHp = gameState.hp

        // 修炼模式进入时先暂停并弹出速度设置，游戏未开始
        if (mode == GameMode.CULTIVATE) {
            engine.togglePause()
            gameState = engine.getState()
            showSpeedSelector = true
            isGameStarted = false
        }

        while (true) {
            delay(16) // ~60fps

            val currentState = engine.getState()
            if (currentState.isGameOver) {
                gameState = currentState
                // 播放游戏结束音效
                soundManager.playGameOver()
                HapticManager.wrongHaptic(context)

                // 处理渡劫结果
                if (mode == GameMode.TRIBULATION) {
                    val result = engine.getTribulationResult()
                    if (result != null) {
                        showTribulationResult = result
                        // 保存成绩
                        gameRepository?.let { repo ->
                            launch {
                                val charSetName = charProvider().takeIf { it.isNotEmpty() }?.let { "active" } ?: ""
                                if (result.isSuccess) {
                                    repo.saveGameRecord(charSetName, result.level + 1, 0)
                                    soundManager.playLevelUp()
                                    HapticManager.levelUpHaptic(context)
                                }
                            }
                        }
                    }
                } else {
                    showGameOverOverlay = true
                }

                // 保存统计数据
                statsRepository?.let { repo ->
                    launch {
                        val duration = (System.currentTimeMillis() - currentState.cultivateStartTime) / 1000
                        val accuracy = if (currentState.totalCorrect + currentState.totalWrong > 0) {
                            currentState.totalCorrect.toFloat() / (currentState.totalCorrect + currentState.totalWrong)
                        } else 0f
                        repo.savePracticeStats(
                            date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()),
                            charsTyped = currentState.totalCorrect + currentState.totalWrong,
                            correctChars = currentState.totalCorrect,
                            wrongChars = currentState.totalWrong,
                            practiceDurationSeconds = duration,
                            mode = mode.name
                        )
                    }
                }

                // 检查成就
                checkAchievements(currentState, gameRepository)

                // 延迟1.5秒后自动返回主界面
                delay(1500)
                onBack()

                break
            }
            if (currentState.isPaused || !isGameStarted) {
                gameState = currentState
                continue
            }

            // 更新游戏状态
            val deltaTime = 0.016f
            gameState = engine.update(deltaTime)

            // 检测扣血（伤害反馈）
            if (gameState.hp < previousHp) {
                showDamageFlash = true
                soundManager.playWrong()
                HapticManager.wrongHaptic(context)
            }
            previousHp = gameState.hp

            // 检测是否需要生成新字符
            val now = System.currentTimeMillis()
            if (engine.shouldSpawn(now)) {
                gameState = engine.spawnChar()
            }
        }
    }

    // 伤害闪光自动消失
    LaunchedEffect(showDamageFlash) {
        if (showDamageFlash) {
            delay(200)
            showDamageFlash = false
        }
    }

    // 处理输入
    fun processInput(text: String) {
        if (text.isEmpty()) return
        val lastChar = text.last().toString()
        val prevCorrect = gameState.totalCorrect
        val (newState, matched) = engine.processInput(lastChar)
        gameState = newState
        inputText = ""

        // 播放音效和触觉反馈
        if (matched) {
            soundManager.playCorrect()
            HapticManager.correctHaptic(context)
            // 匹配成功后立即生成新字补充
            gameState = engine.spawnChar()
        } else {
            soundManager.playWrong()
            HapticManager.wrongHaptic(context)
        }
    }

    val currentGameState = gameState

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            // HUD 顶部栏
            GameHud(
                mode = mode,
                gameState = currentGameState,
                isFocusMode = isFocusMode,
                onBack = onBack,
                onPause = {
                    engine.togglePause()
                    gameState = engine.getState()
                    showPauseOverlay = gameState.isPaused
                },
                onSpeedClick = {
                    if (!gameState.isPaused) {
                        engine.togglePause()
                        speedSelectorPausedGame = true
                    } else {
                        speedSelectorPausedGame = false
                    }
                    gameState = engine.getState()
                    showSpeedSelector = true
                },
                onFocusToggle = { isFocusMode = !isFocusMode },
                accentColor = accentColor,
                textColor = textColor,
                surfaceColor = surfaceColor
            )

            // 专注模式下隐藏 HP 血条和分数
            if (!isFocusMode) {
                // HP血条
                HpBar(
                    currentHp = currentGameState.hp,
                    maxHp = GameEngine.MAX_HP,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )

                // 分数显示
                Text(
                    text = "得分：${currentGameState.score}",
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))
            }

            // 游戏画布区域
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .onGloballyPositioned { coordinates ->
                        engine.setScreenHeight(coordinates.size.height.toFloat())
                    }
            ) {
                GameCanvas(
                    fallingChars = currentGameState.activeChars,
                    accentColor = accentColor,
                    textColor = textColor,
                    surfaceColor = surfaceColor
                )
            }

            // 输入区域
            OutlinedTextField(
                value = inputText,
                onValueChange = { newText ->
                    inputText = newText
                    if (newText.isNotEmpty()) {
                        processInput(newText)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = {
                    Text("输入汉字...", color = textColor.copy(alpha = 0.4f))
                },
                textStyle = TextStyle(
                    fontSize = 20.sp,
                    color = textColor,
                    textAlign = TextAlign.Center
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = accentColor.copy(alpha = 0.5f),
                    cursorColor = accentColor
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // 伤害闪光叠加层
        if (showDamageFlash) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Red.copy(alpha = 0.3f))
            )
        }

        // 暂停叠加层（所有模式）
        if (showPauseOverlay) {
            PauseOverlay(
                onResume = {
                    engine.togglePause()
                    gameState = engine.getState()
                    showPauseOverlay = false
                },
                onQuit = onBack,
                accentColor = accentColor,
                surfaceColor = surfaceColor,
                textColor = textColor
            )
        }

        // 游戏结束叠加层
        if (showGameOverOverlay) {
            GameOverOverlay(
                score = currentGameState.score,
                mode = mode,
                onRestart = {
                    engine.reset(mode)
                    gameState = engine.getState()
                    previousHp = gameState.hp
                    showGameOverOverlay = false
                    inputText = ""
                },
                onQuit = onBack,
                accentColor = accentColor,
                surfaceColor = surfaceColor,
                textColor = textColor
            )
        }

        // 渡劫结果叠加层
        showTribulationResult?.let { result ->
            TribulationResultOverlay(
                result = result,
                onRestart = {
                    engine.reset(mode)
                    gameState = engine.getState()
                    previousHp = gameState.hp
                    showTribulationResult = null
                    inputText = ""
                },
                onQuit = onBack,
                accentColor = accentColor,
                surfaceColor = surfaceColor,
                textColor = textColor
            )
        }

        // 速度选择叠加层（修炼模式）
        if (showSpeedSelector && mode == GameMode.CULTIVATE) {
            SpeedSelectorOverlay(
                currentSpeed = currentGameState.speedMultiplier,
                onSpeedChange = { speed ->
                    engine.setCultivateSpeed(speed)
                    gameState = engine.getState()
                },
                onDismiss = {
                    showSpeedSelector = false
                    // 首次进入：点击确定后正式开始游戏
                    if (!isGameStarted) {
                        engine.resetCultivateStartTime()
                        isGameStarted = true
                    }
                    // 如果速度选择器导致了暂停，则恢复游戏
                    if (speedSelectorPausedGame && gameState.isPaused) {
                        engine.togglePause()
                        speedSelectorPausedGame = false
                    }
                    gameState = engine.getState()
                },
                accentColor = accentColor,
                surfaceColor = surfaceColor,
                textColor = textColor
            )
        }
    }
}

/**
 * 检查并解锁成就
 */
private suspend fun checkAchievements(state: GameState, gameRepository: GameRepository?) {
    gameRepository ?: return
    // 初入修途
    if (state.totalCorrect >= 1) {
        gameRepository.unlockAchievement("first_char")
    }
    // 连击成就
    if (state.maxStreak >= 50) {
        gameRepository.unlockAchievement("streak_50")
    }
    if (state.maxStreak >= 100) {
        gameRepository.unlockAchievement("streak_100")
    }
    // 分数成就
    if (state.score >= 1000) {
        gameRepository.unlockAchievement("score_1000")
    }
    if (state.score >= 5000) {
        gameRepository.unlockAchievement("score_5000")
    }
    // 准确率成就
    val total = state.totalCorrect + state.totalWrong
    if (total > 20 && state.totalCorrect.toFloat() / total > 0.95f) {
        gameRepository.unlockAchievement("accuracy_95")
    }
}

/**
 * 游戏HUD顶部栏
 */
@Composable
private fun GameHud(
    mode: GameMode,
    gameState: GameState,
    isFocusMode: Boolean,
    onBack: () -> Unit,
    onPause: () -> Unit,
    onSpeedClick: () -> Unit,
    onFocusToggle: () -> Unit,
    accentColor: Color,
    textColor: Color,
    surfaceColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // 返回按钮
        Text(
            text = "← 返回",
            style = TextStyle(
                fontSize = 16.sp,
                color = accentColor,
                fontWeight = FontWeight.Medium
            ),
            modifier = Modifier
                .clickable { onBack() }
                .padding(8.dp)
        )

        // 标题（专注模式下隐藏）
        if (!isFocusMode) {
            Text(
                text = mode.displayName,
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            )
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }

        Row {
            // 专注模式切换按钮
            Text(
                text = if (isFocusMode) "👁" else "👁‍🗨",
                style = TextStyle(fontSize = 20.sp, color = accentColor),
                modifier = Modifier
                    .clickable { onFocusToggle() }
                    .padding(8.dp)
            )

            // 暂停按钮（所有模式都显示）
            Text(
                text = "⏸",
                style = TextStyle(fontSize = 22.sp, color = accentColor),
                modifier = Modifier
                    .clickable { onPause() }
                    .padding(8.dp)
            )
        }
    }

    // 专注模式下隐藏详细信息
    if (!isFocusMode) {
        // 模式信息行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 计时器
            val timerText = when (mode) {
                GameMode.TRIBULATION -> {
                    // 渡劫模式：倒计时 4 分钟
                    val remaining = (GameEngine.TRIBULATION_DURATION_SECONDS - gameState.timerSeconds).coerceAtLeast(0)
                    val min = remaining / 60
                    val sec = remaining % 60
                    "剩余：${min}分${sec}秒"
                }
                GameMode.CULTIVATE -> {
                    // 修炼模式：正计时
                    val elapsed = (System.currentTimeMillis() - gameState.cultivateStartTime) / 1000
                    val min = elapsed / 60
                    val sec = elapsed % 60
                    "时间：${min}分${sec}秒"
                }
                GameMode.TRIAL -> {
                    // 试炼模式：正计时
                    val elapsed = (System.currentTimeMillis() - gameState.cultivateStartTime) / 1000
                    val min = elapsed / 60
                    val sec = elapsed % 60
                    "时间：${min}分${sec}秒"
                }
            }
            Text(
                text = timerText,
                style = TextStyle(fontSize = 13.sp, color = textColor.copy(alpha = 0.7f))
            )

            // 关卡/速度
            when (mode) {
                GameMode.TRIBULATION -> {
                    val levelName = DEFAULT_LEVELS.getOrElse(gameState.level) { null }
                    Text(
                        text = "境界：${levelName?.name ?: "飞升"}",
                        style = TextStyle(fontSize = 13.sp, color = textColor.copy(alpha = 0.7f))
                    )
                }
                GameMode.CULTIVATE -> {
                    Text(
                        text = "速度：${String.format("%.1f", gameState.speedMultiplier)}x",
                        style = TextStyle(fontSize = 13.sp, color = accentColor),
                        modifier = Modifier.clickable { onSpeedClick() }
                    )
                }
                GameMode.TRIAL -> {
                    Text(
                        text = "速度：${String.format("%.1f", gameState.speedMultiplier)}x",
                        style = TextStyle(fontSize = 13.sp, color = textColor.copy(alpha = 0.7f))
                    )
                }
            }
        }
    }
}

/**
 * 游戏画布：绘制下落的汉字
 */
@Composable
private fun GameCanvas(
    fallingChars: List<FallingChar>,
    accentColor: Color,
    textColor: Color,
    surfaceColor: Color
) {
    val textMeasurer = rememberTextMeasurer()
    val textStyle = remember(textColor) {
        TextStyle(
            color = textColor,
            fontSize = 48.sp,
            textAlign = TextAlign.Center
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val canvasWidth = size.width
        val canvasHeight = size.height

        for (fallingChar in fallingChars) {
            val x = fallingChar.x * canvasWidth
            // y 现在是像素坐标，直接使用
            val y = fallingChar.y

            // 只绘制在屏幕内或屏幕上方附近的字符
            if (y > canvasHeight + 100f) continue

            // 绘制字符发光效果
            drawCircle(
                color = accentColor.copy(alpha = 0.15f),
                radius = 40f,
                center = Offset(x, y)
            )

            // 绘制字符
            val textLayoutResult = textMeasurer.measure(
                text = fallingChar.char,
                style = textStyle
            )
            drawText(
                textLayoutResult = textLayoutResult,
                topLeft = Offset(
                    x = x - textLayoutResult.size.width / 2,
                    y = y - textLayoutResult.size.height / 2
                )
            )
        }
    }
}

/**
 * 暂停叠加层
 */
@Composable
private fun PauseOverlay(
    onResume: () -> Unit,
    onQuit: () -> Unit,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(surfaceColor, RoundedCornerShape(16.dp))
                .padding(32.dp)
        ) {
            Text(
                text = "暂停",
                style = TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onResume,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text("继续", color = Color.White)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onQuit,
                colors = ButtonDefaults.buttonColors(containerColor = surfaceColor)
            ) {
                Text("返回菜单", color = textColor)
            }
        }
    }
}

/**
 * 游戏结束叠加层
 */
@Composable
private fun GameOverOverlay(
    score: Int,
    mode: GameMode,
    onRestart: () -> Unit,
    onQuit: () -> Unit,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(surfaceColor, RoundedCornerShape(16.dp))
                .padding(32.dp)
        ) {
            Text(
                text = "修炼结束",
                style = TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF4444)
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "最终得分：$score",
                style = TextStyle(
                    fontSize = 22.sp,
                    color = accentColor,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRestart,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text("重新开始", color = Color.White)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onQuit,
                colors = ButtonDefaults.buttonColors(containerColor = surfaceColor)
            ) {
                Text("返回菜单", color = textColor)
            }
        }
    }
}

/**
 * 渡劫结果叠加层
 */
@Composable
private fun TribulationResultOverlay(
    result: com.zjxx.app.game.TribulationResult,
    onRestart: () -> Unit,
    onQuit: () -> Unit,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    val levelName = DEFAULT_LEVELS.getOrElse(result.level) { null }
    val title = if (result.isSuccess) "渡劫成功！" else "渡劫失败"
    val titleColor = if (result.isSuccess) Color(0xFFFFD700) else Color(0xFFFF4444)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(surfaceColor, RoundedCornerShape(16.dp))
                .padding(32.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "到达境界：${levelName?.name ?: "飞升"}",
                style = TextStyle(fontSize = 18.sp, color = textColor)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "得分：${result.score}",
                style = TextStyle(fontSize = 18.sp, color = accentColor)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRestart,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text("再次渡劫", color = Color.White)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onQuit,
                colors = ButtonDefaults.buttonColors(containerColor = surfaceColor)
            ) {
                Text("返回菜单", color = textColor)
            }
        }
    }
}

/**
 * 速度选择叠加层（修炼模式）
 */
@Composable
private fun SpeedSelectorOverlay(
    currentSpeed: Float,
    onSpeedChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    var speedText by remember { mutableStateOf(String.format("%.1f", currentSpeed)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(surfaceColor, RoundedCornerShape(16.dp))
                .padding(32.dp)
        ) {
            Text(
                text = "设定修炼速度",
                style = TextStyle(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "范围：0.1 ~ 5.0",
                style = TextStyle(fontSize = 14.sp, color = textColor.copy(alpha = 0.6f))
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = speedText,
                onValueChange = { newText ->
                    speedText = newText
                    val speed = newText.toFloatOrNull()
                    if (speed != null && speed in 0.1f..5.0f) {
                        onSpeedChange(speed)
                    }
                },
                modifier = Modifier.width(120.dp),
                textStyle = TextStyle(
                    fontSize = 24.sp,
                    color = textColor,
                    textAlign = TextAlign.Center
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = accentColor.copy(alpha = 0.5f),
                    cursorColor = accentColor
                ),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "当前：${speedText}x",
                style = TextStyle(fontSize = 16.sp, color = accentColor)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 快捷速度按钮
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f).forEach { speed ->
                    Button(
                        onClick = {
                            speedText = String.format("%.1f", speed)
                            onSpeedChange(speed)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (speed == currentSpeed) accentColor
                            else surfaceColor
                        ),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "${String.format("%.1f", speed)}x",
                            fontSize = 12.sp,
                            color = if (speed == currentSpeed) Color.White else textColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text("确定", color = Color.White)
            }
        }
    }
}
