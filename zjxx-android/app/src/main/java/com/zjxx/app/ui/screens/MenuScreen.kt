package com.zjxx.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjxx.app.game.GameMode

/**
 * 主菜单界面 - 商业级UI设计
 *
 * @param currentCharSetName 当前字符集名称
 * @param tribulationLevel 渡劫模式当前关卡
 * @param trialHighScore 试炼模式最高分
 * @param onModeSelected 选择游戏模式回调
 * @param onCharSetClick 字集管理点击回调
 * @param onThemeClick 主题设置回调
 * @param onStatsClick 统计数据回调
 * @param onAchieveClick 成就回调
 */
@Composable
fun MenuScreen(
    currentCharSetName: String,
    tribulationLevel: Int,
    trialHighScore: Int,
    onModeSelected: (GameMode) -> Unit,
    onCharSetClick: () -> Unit,
    onThemeClick: () -> Unit,
    onStatsClick: () -> Unit,
    onAchieveClick: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val backgroundColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        backgroundColor,
                        backgroundColor.copy(alpha = 0.9f),
                        surfaceColor.copy(alpha = 0.4f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部间距
            Spacer(modifier = Modifier.height(32.dp))

            // 标题：字 界 修 仙
            TitleWithGlow()

            Spacer(modifier = Modifier.height(32.dp))

            // 字集选择卡片
            CharSetCard(
                charSetName = currentCharSetName,
                onClick = onCharSetClick,
                accentColor = accentColor,
                surfaceColor = surfaceColor,
                textColor = textColor
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 模式选择标题
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "选择修炼方式",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor.copy(alpha = 0.6f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 三个模式卡片
            ModeCard(
                icon = "⚡",
                title = GameMode.TRIBULATION.displayName,
                description = "速度随关卡递增，挑战极限",
                extraInfo = "当前境界：${getLevelName(tribulationLevel)}",
                gradientColors = listOf(Color(0xFFFFD700), Color(0xFFFF8C00)),
                onClick = { onModeSelected(GameMode.TRIBULATION) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ModeCard(
                icon = "🧘",
                title = GameMode.CULTIVATE.displayName,
                description = "自定义速度，轻松练习",
                extraInfo = "自由设定节奏",
                gradientColors = listOf(Color(0xFF7EC8E3), Color(0xFF03A9F4)),
                onClick = { onModeSelected(GameMode.CULTIVATE) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ModeCard(
                icon = "🔥",
                title = GameMode.TRIAL.displayName,
                description = "速度持续递增，看能撑多久",
                extraInfo = "最高分：$trialHighScore",
                gradientColors = listOf(Color(0xFFFF6B35), Color(0xFFFF4444)),
                onClick = { onModeSelected(GameMode.TRIAL) }
            )

            Spacer(modifier = Modifier.weight(1f))

            // 底部功能按钮行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FunctionButton(
                    icon = "🎨",
                    label = "主题",
                    onClick = onThemeClick,
                    textColor = textColor
                )
                FunctionButton(
                    icon = "📊",
                    label = "统计",
                    onClick = onStatsClick,
                    textColor = textColor
                )
                FunctionButton(
                    icon = "🏆",
                    label = "成就",
                    onClick = onAchieveClick,
                    textColor = textColor
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TitleWithGlow() {
    val accentColor = MaterialTheme.colorScheme.primary

    // 外层发光效果
    Box {
        Text(
            text = "字 界 修 仙",
            style = TextStyle(
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor.copy(alpha = 0.2f),
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.offset(x = 2.dp, y = 2.dp)
        )
        Text(
            text = "字 界 修 仙",
            style = TextStyle(
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFD700),
                        Color(0xFFFFA500),
                        Color(0xFFFFD700)
                    )
                ),
                textAlign = TextAlign.Center
            )
        )
    }
}

@Composable
private fun CharSetCard(
    charSetName: String,
    onClick: () -> Unit,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.TextFields,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "当前字集",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = textColor.copy(alpha = 0.6f)
                        )
                    )
                    Text(
                        text = charSetName.ifEmpty { "未选择" },
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    )
                }
            }
            Row {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "管理字集",
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = textColor.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun ModeCard(
    icon: String,
    title: String,
    description: String,
    extraInfo: String,
    gradientColors: List<Color>,
    onClick: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(gradientColors),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 图标背景
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = icon,
                        fontSize = 32.sp
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        style = TextStyle(
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = extraInfo,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    )
                }

                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "开始",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
private fun FunctionButton(
    icon: String,
    label: String,
    onClick: () -> Unit,
    textColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 28.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
        )
    }
}

/** 获取修仙境界名称 */
private fun getLevelName(level: Int): String {
    val names = listOf("练气期", "筑基期", "金丹期", "元婴期", "化神期", "合体期", "大乘期", "渡劫期")
    return names.getOrElse(level) { "飞升" }
}
