package com.zjxx.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zjxx.app.data.model.ACHIEVEMENTS
import com.zjxx.app.data.model.PRESET_THEMES
import com.zjxx.app.data.model.ThemeConfig
import com.zjxx.app.data.repository.GameRepository
import com.zjxx.app.data.repository.StatsRepository
import com.zjxx.app.game.CharSetManager
import com.zjxx.app.game.GameMode
import com.zjxx.app.ui.screens.GameScreen
import com.zjxx.app.ui.screens.MenuScreen
import com.zjxx.app.ui.theme.ZjxxTheme
import kotlinx.coroutines.launch

/** 通过 CompositionLocal 提供 GameRepository */
val LocalGameRepository = compositionLocalOf<GameRepository?> { null }

/** 通过 CompositionLocal 提供 StatsRepository */
val LocalStatsRepository = compositionLocalOf<StatsRepository?> { null }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val gameRepo = GameRepository(this)
        val statsRepo = StatsRepository(this)
        val charSetManager = CharSetManager(this)

        setContent {
            ZjxxApp(
                gameRepository = gameRepo,
                statsRepository = statsRepo,
                charSetManager = charSetManager
            )
        }
    }
}

@Composable
fun ZjxxApp(
    gameRepository: GameRepository,
    statsRepository: StatsRepository,
    charSetManager: CharSetManager
) {
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    // 加载当前主题
    var currentThemeConfig by remember { mutableStateOf(PRESET_THEMES[0]) }
    val themeName by gameRepository.currentThemeNameFlow().collectAsState(initial = null)
    val customThemesList by gameRepository.customThemesFlow().collectAsState(initial = emptyList())

    // 根据保存的主题名更新主题（搜索预设和自定义主题）
    LaunchedEffect(themeName, customThemesList) {
        val saved = PRESET_THEMES.find { it.name == themeName }
            ?: customThemesList.find { it.name == themeName }
        if (saved != null) {
            currentThemeConfig = saved
        }
    }

    // 加载字符集
    LaunchedEffect(Unit) {
        charSetManager.loadCharSets()
    }

    ZjxxTheme(themeConfig = currentThemeConfig) {
        CompositionLocalProvider(
            LocalGameRepository provides gameRepository,
            LocalStatsRepository provides statsRepository
        ) {
            NavHost(
                navController = navController,
                startDestination = "menu"
            ) {
                composable("menu") {
                    MenuRoute(
                        gameRepository = gameRepository,
                        charSetManager = charSetManager,
                        onModeSelected = { mode ->
                            navController.navigate("game/${mode.name}")
                        },
                        onThemeClick = { navController.navigate("theme") },
                        onStatsClick = { navController.navigate("stats") },
                        onAchieveClick = { navController.navigate("achievements") }
                    )
                }

                composable(
                    route = "game/{mode}",
                    arguments = listOf(navArgument("mode") { type = NavType.StringType })
                ) { backStackEntry ->
                    val modeName = backStackEntry.arguments?.getString("mode") ?: "CULTIVATE"
                    val mode = try { GameMode.valueOf(modeName) } catch (_: Exception) { GameMode.CULTIVATE }

                    GameScreen(
                        mode = mode,
                        charProvider = { charSetManager.getActiveChars() },
                        onBack = { navController.popBackStack() },
                        onGameOver = { /* 可在此记录成绩 */ },
                        gameRepository = gameRepository,
                        statsRepository = statsRepository
                    )
                }

                composable("theme") {
                    ThemeRoute(
                        currentTheme = currentThemeConfig,
                        gameRepository = gameRepository,
                        onThemeSelected = { theme ->
                            currentThemeConfig = theme
                            scope.launch {
                                gameRepository.saveCurrentThemeName(theme.name)
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("stats") {
                    StatsRoute(
                        statsRepository = statsRepository,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("achievements") {
                    AchievementsRoute(
                        gameRepository = gameRepository,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

/**
 * 主菜单路由：管理字符集切换和游戏记录数据
 */
@Composable
private fun MenuRoute(
    gameRepository: GameRepository,
    charSetManager: CharSetManager,
    onModeSelected: (GameMode) -> Unit,
    onThemeClick: () -> Unit,
    onStatsClick: () -> Unit,
    onAchieveClick: () -> Unit
) {
    val scope = rememberCoroutineScope()

    // 当前字符集名称
    val savedCharSetName by gameRepository.currentCharSetNameFlow().collectAsState(initial = null)
    var currentCharSetName by remember { mutableStateOf("") }

    // 初始化加载字符集
    LaunchedEffect(Unit) {
        charSetManager.loadCharSets()
        charSetManager.loadCustomCharSets()
        val activeName = charSetManager.getActiveCharSet()?.name ?: ""
        currentCharSetName = savedCharSetName ?: activeName
        if (savedCharSetName != null) {
            val charSets = charSetManager.getAllCharSets()
            val target = charSets.find { it.name == savedCharSetName }
            if (target != null) {
                charSetManager.switchCharSet(target.id)
                currentCharSetName = target.name
            }
        }
    }

    // 渡劫关卡
    var tribulationLevel by remember { mutableIntStateOf(0) }
    // 试炼最高分
    var trialHighScore by remember { mutableIntStateOf(0) }

    // 加载游戏记录
    LaunchedEffect(currentCharSetName) {
        val charSetId = charSetManager.getActiveCharSet()?.id ?: return@LaunchedEffect
        val record = gameRepository.loadGameRecord(charSetManager.getActiveCharSet()?.name ?: "")
        tribulationLevel = record?.level ?: 0
        trialHighScore = record?.trialHighScore ?: 0
    }

    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }

    MenuScreen(
        currentCharSetName = currentCharSetName,
        tribulationLevel = tribulationLevel,
        trialHighScore = trialHighScore,
        onModeSelected = onModeSelected,
        onCharSetChanged = { direction ->
            val charSets = charSetManager.getAllCharSets()
            if (charSets.isEmpty()) return@MenuScreen

            val currentIndex = charSets.indexOfFirst { it.name == currentCharSetName }
            val newIndex = ((currentIndex + direction) + charSets.size) % charSets.size
            val newCharSet = charSets[newIndex]

            charSetManager.switchCharSet(newCharSet.id)
            currentCharSetName = newCharSet.name

            scope.launch {
                gameRepository.saveCurrentCharSetName(newCharSet.name)
            }
        },
        onThemeClick = onThemeClick,
        onStatsClick = onStatsClick,
        onAchieveClick = onAchieveClick,
        onImportCharSet = { showImportDialog = true }
    )

    if (showImportDialog) {
        ImportCharSetDialog(
            onDismiss = { showImportDialog = false },
            onImport = { name, words ->
                scope.launch {
                    val newId = charSetManager.importCustomCharSet(context, name, words)
                    if (newId != null) {
                        charSetManager.loadCustomCharSets()
                        charSetManager.switchCharSet(newId)
                        currentCharSetName = name
                        gameRepository.saveCurrentCharSetName(name)
                    }
                }
                showImportDialog = false
            },
            accentColor = MaterialTheme.colorScheme.primary,
            surfaceColor = MaterialTheme.colorScheme.surface,
            textColor = MaterialTheme.colorScheme.onBackground
        )
    }
}

/**
 * 主题选择界面
 */
@Composable
private fun ThemeRoute(
    currentTheme: ThemeConfig,
    gameRepository: GameRepository,
    onThemeSelected: (ThemeConfig) -> Unit,
    onBack: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val backgroundColor = MaterialTheme.colorScheme.background
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val customThemes by gameRepository.customThemesFlow().collectAsState(initial = emptyList())
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<ThemeConfig?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "← 返回",
                style = TextStyle(fontSize = 16.sp, color = accentColor, fontWeight = FontWeight.Medium),
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 16.dp)
                    .clickable { onBack() }
            )

            Text(
                text = "选择主题",
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(PRESET_THEMES + customThemes) { theme ->
                    val isSelected = theme.name == currentTheme.name
                    val isCustom = customThemes.any { it.name == theme.name }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(
                                if (isSelected) accentColor.copy(alpha = 0.2f) else surfaceColor,
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) accentColor else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onThemeSelected(theme) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = theme.name,
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) accentColor else textColor
                                )
                            )
                            Text(
                                text = if (theme.isDark) "深色模式" else "浅色模式",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    color = if (isSelected) accentColor.copy(alpha = 0.7f) else textColor.copy(alpha = 0.5f)
                                )
                            )
                        }
                        if (isCustom) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "✏️",
                                    style = TextStyle(fontSize = 18.sp),
                                    modifier = Modifier.clickable {
                                        editingTheme = theme
                                    }
                                )
                                Text(
                                    text = "🗑",
                                    style = TextStyle(fontSize = 18.sp),
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            gameRepository.deleteCustomTheme(theme.name)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("+ 新建主题", color = Color.White)
            }
        }
    }

    if (showCreateDialog) {
        CreateThemeDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { theme ->
                scope.launch {
                    gameRepository.saveCustomTheme(theme)
                }
                showCreateDialog = false
            },
            accentColor = accentColor,
            surfaceColor = surfaceColor,
            textColor = textColor
        )
    }

    editingTheme?.let { theme ->
        CreateThemeDialog(
            initialTheme = theme,
            onDismiss = { editingTheme = null },
            onCreate = { updatedTheme ->
                scope.launch {
                    gameRepository.deleteCustomTheme(theme.name)
                    gameRepository.saveCustomTheme(updatedTheme)
                    if (currentTheme.name == theme.name) {
                        onThemeSelected(updatedTheme)
                    }
                }
                editingTheme = null
            },
            accentColor = accentColor,
            surfaceColor = surfaceColor,
            textColor = textColor
        )
    }
}

@Composable
private fun CreateThemeDialog(
    initialTheme: ThemeConfig? = null,
    onDismiss: () -> Unit,
    onCreate: (ThemeConfig) -> Unit,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    var name by remember { mutableStateOf(initialTheme?.name ?: "") }
    var isDark by remember { mutableStateOf(initialTheme?.isDark ?: true) }
    var bgColor by remember { mutableStateOf(initialTheme?.backgroundColor ?: 0xFF0D0D1AL) }
    var sfColor by remember { mutableStateOf(initialTheme?.surfaceColor ?: 0xFF1A1A3EL) }
    var txtColor by remember { mutableStateOf(initialTheme?.textColor ?: 0xFFD4A574L) }
    var acColor by remember { mutableStateOf(initialTheme?.accentColor ?: 0xFFFFD700L) }
    var hpColor by remember { mutableStateOf(initialTheme?.hpBarColor ?: 0xFFFF4444L) }
    var bgImageUri by remember { mutableStateOf(initialTheme?.backgroundImageUri) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        bgImageUri = uri?.toString()
    }

    val isEditing = initialTheme != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(surfaceColor, RoundedCornerShape(16.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isEditing) "编辑主题" else "新建主题",
                style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = accentColor)
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("主题名称", color = textColor) },
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = textColor),
                enabled = !isEditing
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("深色模式", color = textColor)
                Switch(checked = isDark, onCheckedChange = { isDark = it })
            }
            Spacer(modifier = Modifier.height(8.dp))

            Text("背景颜色", color = textColor, fontSize = 14.sp)
            ColorPickerRow(color = bgColor, onColorSelected = { bgColor = it })
            Spacer(modifier = Modifier.height(4.dp))

            Text("表面颜色", color = textColor, fontSize = 14.sp)
            ColorPickerRow(color = sfColor, onColorSelected = { sfColor = it })
            Spacer(modifier = Modifier.height(4.dp))

            Text("文字颜色", color = textColor, fontSize = 14.sp)
            ColorPickerRow(color = txtColor, onColorSelected = { txtColor = it })
            Spacer(modifier = Modifier.height(4.dp))

            Text("强调颜色", color = textColor, fontSize = 14.sp)
            ColorPickerRow(color = acColor, onColorSelected = { acColor = it })
            Spacer(modifier = Modifier.height(4.dp))

            Text("血条颜色", color = textColor, fontSize = 14.sp)
            ColorPickerRow(color = hpColor, onColorSelected = { hpColor = it })
            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { imagePicker.launch("image/*") },
                colors = ButtonDefaults.buttonColors(containerColor = surfaceColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (bgImageUri != null) "已选择背景图片 ✓" else "选择背景图片",
                    color = textColor
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = surfaceColor)) {
                    Text("取消", color = textColor)
                }
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreate(
                                ThemeConfig(
                                    name = name,
                                    isDark = isDark,
                                    backgroundColor = bgColor,
                                    surfaceColor = sfColor,
                                    textColor = txtColor,
                                    accentColor = acColor,
                                    hpBarColor = hpColor,
                                    backgroundImageUri = bgImageUri
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) {
                    Text(if (isEditing) "保存" else "创建", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ImportCharSetDialog(
    onDismiss: () -> Unit,
    onImport: (String, List<String>) -> Unit,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    var name by remember { mutableStateOf("") }
    var wordsText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(surfaceColor, RoundedCornerShape(16.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "导入自定义字集",
                style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = accentColor)
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("字集名称", color = textColor) },
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = textColor)
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = wordsText,
                onValueChange = { wordsText = it },
                label = { Text("汉字列表（每行一个或逗号分隔）", color = textColor) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                textStyle = TextStyle(color = textColor),
                maxLines = 6
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = surfaceColor)) {
                    Text("取消", color = textColor)
                }
                Button(
                    onClick = {
                        if (name.isNotBlank() && wordsText.isNotBlank()) {
                            val words = wordsText
                                .replace(",", "\n")
                                .replace("，", "\n")
                                .split("\n", " ", "\t")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                            if (words.isNotEmpty()) {
                                onImport(name, words)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) {
                    Text("导入", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ColorPickerRow(color: Long, onColorSelected: (Long) -> Unit) {
    val presetColors = listOf(
        0xFF0D0D1AL, 0xFF1A1A3EL, 0xFF0A1628L, 0xFF1A0A2EL,
        0xFFF5F0E8L, 0xFFE8E0D0L, 0xFF2C2C2CL, 0xFF1A1A1AL,
        0xFFFFD700L, 0xFFD4A574L, 0xFF7EC8E3L, 0xFFE1BEE7L,
        0xFFFF4444L, 0xFF4CAF50L, 0xFF8B4513L, 0xFF00BCD4L
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        presetColors.forEach { c ->
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(c))
                    .border(
                        width = if (c == color) 2.dp else 0.dp,
                        color = Color.White,
                        shape = RoundedCornerShape(4.dp)
                    )
                    .clickable { onColorSelected(c) }
            )
        }
    }
}

/**
 * 统计数据界面
 */
@Composable
private fun StatsRoute(
    statsRepository: StatsRepository,
    onBack: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val backgroundColor = MaterialTheme.colorScheme.background

    var aggregateStats by remember { mutableStateOf<StatsRepository.AggregateStats?>(null) }

    LaunchedEffect(Unit) {
        aggregateStats = statsRepository.calculateAllTimeAggregateStats()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "← 返回",
                style = TextStyle(fontSize = 16.sp, color = accentColor, fontWeight = FontWeight.Medium),
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 16.dp)
            )

            Text(
                text = "修炼统计",
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            aggregateStats?.let { stats ->
                StatItem("累计修炼时长", "${stats.totalPracticeSeconds / 60} 分钟", accentColor, textColor)
                StatItem("总输入字数", "${stats.totalCharsTyped} 字", accentColor, textColor)
                StatItem("正确字数", "${stats.totalCorrectChars} 字", accentColor, textColor)
                StatItem("错误字数", "${stats.totalWrongChars} 字", accentColor, textColor)
                StatItem("平均准确率", "${(stats.averageAccuracy * 100).toInt()}%", accentColor, textColor)
                StatItem("练习天数", "${stats.totalDaysPracticed} 天", accentColor, textColor)
            } ?: run {
                Text(
                    text = "暂无统计数据",
                    style = TextStyle(fontSize = 16.sp, color = textColor.copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String, accentColor: Color, textColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = TextStyle(fontSize = 16.sp, color = textColor))
        Text(text = value, style = TextStyle(fontSize = 16.sp, color = accentColor, fontWeight = FontWeight.Bold))
    }
}

/**
 * 成就界面
 */
@Composable
private fun AchievementsRoute(
    gameRepository: GameRepository,
    onBack: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val backgroundColor = MaterialTheme.colorScheme.background

    val unlockedIds by gameRepository.unlockedAchievementsFlow().collectAsState(initial = emptySet())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "← 返回",
                style = TextStyle(fontSize = 16.sp, color = accentColor, fontWeight = FontWeight.Medium),
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 16.dp)
            )

            Text(
                text = "修仙成就",
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(ACHIEVEMENTS) { achievement ->
                    val isUnlocked = achievement.id in unlockedIds
                    AchievementItem(
                        achievement = achievement,
                        isUnlocked = isUnlocked,
                        accentColor = accentColor,
                        surfaceColor = surfaceColor,
                        textColor = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementItem(
    achievement: com.zjxx.app.data.model.Achievement,
    isUnlocked: Boolean,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(
                if (isUnlocked) surfaceColor else surfaceColor.copy(alpha = 0.5f),
                RoundedCornerShape(8.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = achievement.icon,
            fontSize = 28.sp,
            modifier = Modifier.padding(end = 12.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = achievement.title,
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isUnlocked) accentColor else textColor.copy(alpha = 0.4f)
                )
            )
            Text(
                text = achievement.description,
                style = TextStyle(
                    fontSize = 13.sp,
                    color = if (isUnlocked) textColor.copy(alpha = 0.7f) else textColor.copy(alpha = 0.3f)
                )
            )
        }
        if (isUnlocked) {
            Text(text = "✅", fontSize = 18.sp)
        }
    }
}
