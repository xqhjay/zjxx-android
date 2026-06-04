package com.zjxx.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * HP 血条组件
 *
 * @param currentHp 当前生命值
 * @param maxHp 最大生命值
 * @param modifier 修饰符
 */
@Composable
fun HpBar(
    currentHp: Int,
    maxHp: Int,
    modifier: Modifier = Modifier
) {
    val hpRatio = if (maxHp > 0) currentHp.toFloat() / maxHp.toFloat() else 0f
    val animatedRatio by animateFloatAsState(
        targetValue = hpRatio,
        animationSpec = tween(durationMillis = 300),
        label = "hp_ratio"
    )

    // 根据HP百分比选择渐变颜色
    val barColor = when {
        hpRatio > 0.6f -> Color(0xFF4CAF50)   // 绿色
        hpRatio > 0.3f -> Color(0xFFFFC107)   // 黄色
        else -> Color(0xFFFF4444)              // 红色
    }

    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(
            barColor,
            barColor.copy(alpha = 0.7f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x33FFFFFF)),
        contentAlignment = Alignment.Center
    ) {
        // 填充条
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedRatio)
                .height(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(gradientBrush)
        )

        // HP文字
        Text(
            text = "$currentHp / $maxHp",
            style = TextStyle(
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
