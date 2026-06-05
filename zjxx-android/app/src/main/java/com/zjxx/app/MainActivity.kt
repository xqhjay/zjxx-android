package com.zjxx.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.zjxx.app.ui.components.EnhancedColorPicker
import com.zjxx.app.ui.screens.CharSetManagerScreen
import com.zjxx.app.ui.screens.GameScreen
import com.zjxx.app.ui.screens.MenuScreen
import com.zjxx.app.ui.theme.BackgroundContainer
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
        // 保持屏幕常亮
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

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
        charSetManager.loadCustomCharSets()
        charSetManager.mergeCharSets()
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
                        themeConfig = currentThemeConfig,
                        onModeSelected = { mode ->
                            navController.navigate("game/${mode.name}")
                        },
                        onThemeClick = { navController.navigate("theme") },
                        onStatsClick = { navController.navigate("stats") },
                        onAchieveClick = { navController.navigate("achievements") },
                        onCharSetManagerClick = { navController.navigate("charset_manager") }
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
                        statsRepository = statsRepository,
                        themeConfig = currentThemeConfig
                    )
                }

                composable("theme") {
                    ThemeRoute(
                        currentTheme = currentThemeConfig,
                        customThemes = customThemesList,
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

                composable("charset_manager") {
                    CharSetManagerScreen(
                        charSets = charSetManager.getAllCharSets(),
                        currentCharSetId = charSetManager.getActiveCharSetId(),
                        onCharSetSelected = { id ->
                            charSetManager.switchCharSet(id)
                            scope.launch {
                                gameRepository.saveCurrentCharSetName(charSetManager.getActiveCharSet()?.name ?: "")
                            }
                        },
                        onCreateCharSet = { name, chars ->
                            scope.launch {
                                val id = charSetManager.createCharSet(name, chars)
                                if (id != null) {
                                    gameRepository.saveCurrentCharSetName(name)
                                }
                            }
                        },
                        onEditCharSet = { id, name, chars ->
                            scope.launch {
                                charSetManager.updateCharSet(id, name, chars)
                            }
                        },
                        onDeleteCharSet = { id ->
                            scope.launch {
                                charSetManager.deleteCharSet(id)
                            }
                        },
                        onResetCharSet = { id ->
                            scope.launch {
                                charSetManager.resetBuiltInCharSet(id)
                            }
                        },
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
    themeConfig: ThemeConfig,
    onModeSelected: (GameMode) -> Unit,
    onThemeClick: () -> Unit,
    onStatsClick: () -> Unit,
    onAchieveClick: () -> Unit,
    onCharSetManagerClick: () -> Unit
) {
    val scope = rememberCoroutineScope()

    // 当前字符集
    val activeCharSet = charSetManager.getActiveCharSet()

    // 渡劫关卡
    var tribulationLevel by remember { mutableIntStateOf(0) }
    // 试炼最高分
    var trialHighScore by remember { mutableIntStateOf(0) }

    // 加载游戏记录
    LaunchedEffect(activeCharSet) {
        val record = gameRepository.loadGameRecord(activeCharSet?.name ?: "")
        tribulationLevel = record?.level ?: 0
        trialHighScore = record?.trialHighScore ?: 0
    }

    BackgroundContainer(themeConfig = themeConfig, isGameScreen = false) {
        MenuScreen(
            currentCharSetName = activeCharSet?.name ?: "未选择",
            tribulationLevel = tribulationLevel,
            trialHighScore = trialHighScore,
            onModeSelected = onModeSelected,
            onCharSetClick = onCharSetManagerClick,
            onThemeClick = onThemeClick,
            onStatsClick = onStatsClick,
            onAchieveClick = onAchieveClick
        )
    }
}

/**
 * 主题选择界面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeRoute(
    currentTheme: ThemeConfig,
    customThemes: List<ThemeConfig>,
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

    val allThemes = PRESET_THEMES + customThemes
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<ThemeConfig?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("选择主题", color = accentColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = accentColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = accentColor,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("新建主题")
            }
        },
        containerColor = backgroundColor
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(allThemes) { theme ->
                val isSelected = theme.name == currentTheme.name
                val isCustom = customThemes.any { it.name == theme.name }

                ThemeCard(
                    theme = theme,
                    isSelected = isSelected,
                    isCustom = isCustom,
                    onSelect = { onThemeSelected(theme) },
                    onEdit = if (isCustom) { { editingTheme = theme } } else null,
                    onDelete = if (isCustom) {
                        {
                            scope.launch {
                                gameRepository.deleteCustomTheme(theme.name)
                            }
                        }
                    } else null,
                    accentColor = accentColor,
                    surfaceColor = surfaceColor,
                    textColor = textColor
                )
            }
        }
    }

    if (showCreateDialog) {
        ThemeEditDialog(
            initialTheme = null,
            onDismiss = { showCreateDialog = false },
            onCreate = { theme ->
                scope.launch {
                    gameRepository.saveCustomTheme(theme)
                }
                showCreateDialog = false
            }
        )
    }

    editingTheme?.let { theme ->
        ThemeEditDialog(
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
            }
        )
    }
}

@Composable
private fun ThemeCard(
    theme: ThemeConfig,
    isSelected: Boolean,
    isCustom: Boolean,
    onSelect: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) accentColor.copy(alpha = 0.15f) else surfaceColor
        ),
        border = if (isSelected) BorderStroke(2.dp, accentColor) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 颜色预览
                    Row {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(theme.backgroundColor))
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(theme.surfaceColor))
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(theme.accentColor))
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = theme.name,
                            style = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) accentColor else textColor
                            )
                        )
                        Row {
                            Text(
                                text = if (theme.isDark) "深色" else "浅色",
                                style = TextStyle(fontSize = 12.sp, color = textColor.copy(alpha = 0.6f))
                            )
                            if (isCustom) {
                                Text(
                                    text = " · 自定义",
                                    style = TextStyle(fontSize = 12.sp, color = Color(0xFF4CAF50))
                                )
                            }
                            if (theme.menuBackgroundImageUri != null || theme.gameBackgroundImageUri != null) {
                                Text(
                                    text = " · 含背景图",
                                    style = TextStyle(fontSize = 12.sp, color = Color(0xFF2196F3))
                                )
                            }
                        }
                    }
                }

                Row {
                    if (isSelected) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "已选中",
                            tint = accentColor
                        )
                    }
                    if (onEdit != null) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "编辑",
                                tint = textColor.copy(alpha = 0.7f)
                            )
                        }
                    }
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除",
                                tint = Color.Red.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeEditDialog(
    initialTheme: ThemeConfig?,
    onDismiss: () -> Unit,
    onCreate: (ThemeConfig) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialTheme?.name ?: "") }
    var isDark by remember { mutableStateOf(initialTheme?.isDark ?: true) }
    var bgColor by remember { mutableStateOf(initialTheme?.backgroundColor ?: 0xFF0D0D1AL) }
    var sfColor by remember { mutableStateOf(initialTheme?.surfaceColor ?: 0xFF1A1A3EL) }
    var txtColor by remember { mutableStateOf(initialTheme?.textColor ?: 0xFFD4A574L) }
    var acColor by remember { mutableStateOf(initialTheme?.accentColor ?: 0xFFFFD700L) }
    var hpColor by remember { mutableStateOf(initialTheme?.hpBarColor ?: 0xFFFF4444L) }
    var bgAlpha by remember { mutableStateOf(initialTheme?.backgroundAlpha ?: 100) }
    var sfAlpha by remember { mutableStateOf(initialTheme?.surfaceAlpha ?: 100) }
    var menuBgImageUri by remember { mutableStateOf(initialTheme?.menuBackgroundImageUri) }
    var gameBgImageUri by remember { mutableStateOf(initialTheme?.gameBackgroundImageUri) }
    var selectedColorType by remember { mutableStateOf("bg") } // bg, surface, text, accent, hp
    var showColorPicker by remember { mutableStateOf(false) }

    val menuImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // 需要复制文件到应用私有目录
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val file = java.io.File(context.filesDir, "backgrounds/menu_${System.currentTimeMillis()}.jpg")
                file.parentFile?.mkdirs()
                inputStream?.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                menuBgImageUri = file.absolutePath
            } catch (_: Exception) {}
        }
    }

    val gameImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val file = java.io.File(context.filesDir, "backgrounds/game_${System.currentTimeMillis()}.jpg")
                file.parentFile?.mkdirs()
                inputStream?.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                gameBgImageUri = file.absolutePath
            } catch (_: Exception) {}
        }
    }

    val isEditing = initialTheme != null

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (isEditing) "编辑主题" else "新建主题",
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 名称
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("主题名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !isEditing
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 深色模式切换
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("深色模式")
                    Switch(checked = isDark, onCheckedChange = { isDark = it })
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 透明度设置
                Text("背景透明度: $bgAlpha%", style = TextStyle(fontSize = 14.sp))
                Slider(
                    value = bgAlpha.toFloat(),
                    onValueChange = { bgAlpha = it.toInt() },
                    valueRange = 0f..100f
                )

                Text("卡片透明度: $sfAlpha%", style = TextStyle(fontSize = 14.sp))
                Slider(
                    value = sfAlpha.toFloat(),
                    onValueChange = { sfAlpha = it.toInt() },
                    valueRange = 0f..100f
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 颜色选择
                Text("选择颜色", style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorButton("背景", bgColor, selectedColorType == "bg") {
                        selectedColorType = "bg"; showColorPicker = true
                    }
                    ColorButton("卡片", sfColor, selectedColorType == "surface") {
                        selectedColorType = "surface"; showColorPicker = true
                    }
                    ColorButton("文字", txtColor, selectedColorType == "text") {
                        selectedColorType = "text"; showColorPicker = true
                    }
                    ColorButton("强调", acColor, selectedColorType == "accent") {
                        selectedColorType = "accent"; showColorPicker = true
                    }
                    ColorButton("血条", hpColor, selectedColorType == "hp") {
                        selectedColorType = "hp"; showColorPicker = true
                    }
                }

                if (showColorPicker) {
                    Spacer(modifier = Modifier.height(12.dp))

                    val currentColor = when (selectedColorType) {
                        "bg" -> bgColor
                        "surface" -> sfColor
                        "text" -> txtColor
                        "accent" -> acColor
                        "hp" -> hpColor
                        else -> bgColor
                    }

                    val onColorSelected: (Long) -> Unit = { color ->
                        when (selectedColorType) {
                            "bg" -> bgColor = color
                            "surface" -> sfColor = color
                            "text" -> txtColor = color
                            "accent" -> acColor = color
                            "hp" -> hpColor = color
                        }
                    }

                    EnhancedColorPicker(
                        currentColor = currentColor,
                        onColorSelected = onColorSelected,
                        modifier = Modifier.height(400.dp)
                    )

                    TextButton(
                        onClick = { showColorPicker = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("收起调色板")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 背景图片设置
                Text("背景图片", style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { menuImagePicker.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (menuBgImageUri != null) "已设置" else "主界面",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { gameImagePicker.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (gameBgImageUri != null) "已设置" else "游戏界面",
                            maxLines = 1
                        )
                    }
                }

                if (menuBgImageUri != null || gameBgImageUri != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        if (menuBgImageUri != null) {
                            AssistChip(
                                onClick = { menuBgImageUri = null },
                                label = { Text("主界面 ✕") }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        if (gameBgImageUri != null) {
                            AssistChip(
                                onClick = { gameBgImageUri = null },
                                label = { Text("游戏界面 ✕") }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 按钮行
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("取消")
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
                                        menuBackgroundImageUri = menuBgImageUri,
                                        gameBackgroundImageUri = gameBgImageUri,
                                        backgroundAlpha = bgAlpha,
                                        surfaceAlpha = sfAlpha
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(if (isEditing) "保存" else "创建", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorButton(
    label: String,
    color: Long,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(color))
                .then(
                    if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                    else Modifier
                )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, style = TextStyle(fontSize = 10.sp))
    }
}

@Composable
private fun rememberScrollState() = androidx.compose.foundation.rememberScrollState()

/**
 * 统计数据界面
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("修炼统计", color = accentColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = accentColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
            )
        },
        containerColor = backgroundColor
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            aggregateStats?.let { stats ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        StatRow("累计修炼时长", "${stats.totalPracticeSeconds / 60} 分钟", accentColor, textColor)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        StatRow("总输入字数", "${stats.totalCharsTyped} 字", accentColor, textColor)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        StatRow("正确字数", "${stats.totalCorrectChars} 字", Color(0xFF4CAF50), textColor)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        StatRow("错误字数", "${stats.totalWrongChars} 字", Color(0xFFFF4444), textColor)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        StatRow("平均准确率", "${(stats.averageAccuracy * 100).toInt()}%", accentColor, textColor)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        StatRow("练习天数", "${stats.totalDaysPracticed} 天", accentColor, textColor)
                    }
                }
            } ?: run {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无统计数据",
                        style = TextStyle(fontSize = 16.sp, color = textColor.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color, textColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = TextStyle(fontSize = 16.sp, color = textColor))
        Text(
            text = value,
            style = TextStyle(fontSize = 16.sp, color = valueColor, fontWeight = FontWeight.Bold)
        )
    }
}

/**
 * 成就界面
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("修仙成就", color = accentColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = accentColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
            )
        },
        containerColor = backgroundColor
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ACHIEVEMENTS) { achievement ->
                val isUnlocked = achievement.id in unlockedIds
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUnlocked) surfaceColor else surfaceColor.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = achievement.icon,
                            fontSize = 32.sp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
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
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "已解锁",
                                tint = Color(0xFF4CAF50)
                            )
                        } else {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = "未解锁",
                                tint = textColor.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            }
        }
    }
}
