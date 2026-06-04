package com.zjxx.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjxx.app.game.GameMode

/**
 * 主菜单界面
 *
 * @param currentCharSetName 当前字符集名称
 * @param tribulationLevel 渡劫模式当前关卡
 * @param trialHighScore 试炼模式最高分
 * @param onModeSelected 选择游戏模式回调
 * @param onCharSetChanged 切换字符集回调（direction: -1前一个, 1后一个）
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
    onCharSetChanged: (Int) -> Unit,
    onThemeClick: () -> Unit,
    onStatsClick: () -> Unit,
    onAchieveClick: () -> Unit,
    onImportCharSet: () -> Unit = {}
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
                        backgroundColor.copy(alpha = 0.85f),
                        surfaceColor.copy(alpha = 0.3f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 标题：字 界 修 仙
            TitleWithGlow()

            Spacer(modifier = Modifier.height(32.dp))

            // 字符集选择器
            CharSetSelector(
                charSetName = currentCharSetName,
                onCharSetChanged = onCharSetChanged,
                onImportCharSet = onImportCharSet,
                accentColor = accentColor,
                textColor = textColor,
                surfaceColor = surfaceColor
            )

            Spacer(modifier = Modifier.height(28.dp))

            // 三个模式卡片
            ModeCard(
                icon = "⚡",
                title = GameMode.TRIBULATION.displayName,
                description = "速度随关卡递增，挑战极限",
                extraInfo = "当前境界：${getLevelName(tribulationLevel)}",
                accentColor = Color(0xFFFFD700),
                surfaceColor = surfaceColor,
                textColor = textColor,
                onClick = { onModeSelected(GameMode.TRIBULATION) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ModeCard(
                icon = "🧘",
                title = GameMode.CULTIVATE.displayName,
                description = "自定义速度，轻松练习",
                extraInfo = "自由设定节奏",
                accentColor = Color(0xFF7EC8E3),
                surfaceColor = surfaceColor,
                textColor = textColor,
                onClick = { onModeSelected(GameMode.CULTIVATE) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ModeCard(
                icon = "🔥",
                title = GameMode.TRIAL.displayName,
                description = "速度持续递增，看能撑多久",
                extraInfo = "最高分：$trialHighScore",
                accentColor = Color(0xFFFF6B35),
                surfaceColor = surfaceColor,
                textColor = textColor,
                onClick = { onModeSelected(GameMode.TRIAL) }
            )

            Spacer(modifier = Modifier.weight(1f))

            // 底部按钮行
            BottomButtonRow(
                onThemeClick = onThemeClick,
                onStatsClick = onStatsClick,
                onAchieveClick = onAchieveClick,
                accentColor = accentColor,
                surfaceColor = surfaceColor,
                textColor = textColor
            )
        }
    }
}

@Composable
private fun TitleWithGlow() {
    val accentColor = MaterialTheme.colorScheme.primary

    // 外层发光效果
    Text(
        text = "字 界 修 仙",
        style = TextStyle(
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor.copy(alpha = 0.3f),
            textAlign = TextAlign.Center
        ),
        modifier = Modifier.shadow(elevation = 20.dp, shape = RoundedCornerShape(4.dp))
    )

    // 主标题
    Text(
        text = "字 界 修 仙",
        style = TextStyle(
            fontSize = 42.sp,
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

@Composable
private fun CharSetSelector(
    charSetName: String,
    onCharSetChanged: (Int) -> Unit,
    onImportCharSet: () -> Unit,
    accentColor: Color,
    textColor: Color,
    surfaceColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        // 上一个
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(surfaceColor, RoundedCornerShape(8.dp))
                .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .clickable { onCharSetChanged(-1) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "◀",
                color = accentColor,
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // 字符集名称
        Text(
            text = charSetName.ifEmpty { "未选择" },
            style = TextStyle(
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
        )

        Spacer(modifier = Modifier.width(16.dp))

        // 下一个
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(surfaceColor, RoundedCornerShape(8.dp))
                .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .clickable { onCharSetChanged(1) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▶",
                color = accentColor,
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // 导入按钮
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(surfaceColor, RoundedCornerShape(8.dp))
                .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .clickable { onImportCharSet() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "📥",
                fontSize = 18.sp
            )
        }
    }
}

@Composable
private fun ModeCard(
    icon: String,
    title: String,
    description: String,
    extraInfo: String,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = surfaceColor.copy(alpha = 0.6f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 图标
            Text(
                text = icon,
                fontSize = 36.sp,
                modifier = Modifier.size(56.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.width(16.dp))

            // 文字信息
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = TextStyle(
                        fontSize = 13.sp,
                        color = textColor.copy(alpha = 0.7f)
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = extraInfo,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = accentColor.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
private fun BottomButtonRow(
    onThemeClick: () -> Unit,
    onStatsClick: () -> Unit,
    onAchieveClick: () -> Unit,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        BottomIconButton(
            icon = "🎨",
            label = "主题",
            onClick = onThemeClick,
            surfaceColor = surfaceColor,
            textColor = textColor
        )
        BottomIconButton(
            icon = "📊",
            label = "统计",
            onClick = onStatsClick,
            surfaceColor = surfaceColor,
            textColor = textColor
        )
        BottomIconButton(
            icon = "🏆",
            label = "成就",
            onClick = onAchieveClick,
            surfaceColor = surfaceColor,
            textColor = textColor
        )
    }
}

@Composable
private fun BottomIconButton(
    icon: String,
    label: String,
    onClick: () -> Unit,
    surfaceColor: Color,
    textColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(surfaceColor, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 24.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = TextStyle(
                fontSize = 12.sp,
                color = textColor.copy(alpha = 0.7f)
            )
        )
    }
}

/** 获取修仙境界名称 */
private fun getLevelName(level: Int): String {
    val names = listOf("练气期", "筑基期", "金丹期", "元婴期", "化神期", "合体期", "大乘期", "渡劫期")
    return names.getOrElse(level) { "飞升" }
}
