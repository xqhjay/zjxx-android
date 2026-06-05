package com.zjxx.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * 预设颜色调色板（包含透明度支持）
 */
val PRESET_COLORS = listOf(
    // 深色系列
    0xFF0D0D1A, 0xFF1A1A3E, 0xFF0A1628, 0xFF1A0A2E,
    0xFF162D50, 0xFF2D1B4E, 0xFF0D1B2A, 0xFF1B1B2E,
    // 浅色系列
    0xFFF5F0E8, 0xFFE8E0D0, 0xFFF0F4F8, 0xFFF8F0E8,
    0xFFFFFFFF, 0xFFF0F0F0, 0xFFE8E8E8, 0xFFFDF6E3,
    // 金色/黄色系列
    0xFFFFD700, 0xFFFFC107, 0xFFFFD700, 0xFFFFAB00,
    0xFFD4A574, 0xFFB8860B, 0xFFDAA520, 0xFFFFE4B5,
    // 蓝色系列
    0xFF7EC8E3, 0xFF00BCD4, 0xFF03A9F4, 0xFF2196F3,
    0xFF4FC3F7, 0xFF29B6F6, 0xFF81D4FA, 0xFFB3E5FC,
    // 紫色系列
    0xFFE1BEE7, 0xFFCE93D8, 0xFFBA68C8, 0xFFAB47BC,
    0xFF9C27B0, 0xFF8E24AA, 0xFF7B1FA2, 0xFF6A1B9A,
    // 红色系列
    0xFFFF4444, 0xFFF44336, 0xFFE53935, 0xFFEF5350,
    0xFFFF6B6B, 0xFFFF5252, 0xFFFF1744, 0xFFD32F2F,
    // 绿色系列
    0xFF4CAF50, 0xFF66BB6A, 0xFF81C784, 0xFF8BC34A,
    0xFF00E676, 0xFF69F0AE, 0xFFB9F6CA, 0xFF2E7D32,
    // 棕色/灰色系列
    0xFF8B4513, 0xFF795548, 0xFF6D4C41, 0xFF5D4037,
    0xFF2C2C2C, 0xFF1A1A1A, 0xFF424242, 0xFF616161
)

/**
 * 增强版颜色选择器组件
 *
 * 支持：
 * - 预设颜色快速选择
 * - 透明度滑块调整
 * - RGB自定义输入
 * - 收藏颜色功能
 * - 实时预览
 */
@Composable
fun EnhancedColorPicker(
    currentColor: Long,
    onColorSelected: (Long) -> Unit,
    onFavoriteClick: ((Long) -> Unit)? = null,
    isFavorite: ((Long) -> Boolean)? = null,
    modifier: Modifier = Modifier
) {
    var red by remember { mutableStateOf(((currentColor shr 16) and 0xFF).toInt()) }
    var green by remember { mutableStateOf(((currentColor shr 8) and 0xFF).toInt()) }
    var blue by remember { mutableStateOf((currentColor and 0xFF).toInt()) }
    var alpha by remember { mutableStateOf(((currentColor shr 24) and 0xFF).toInt()) }
    var showFavorites by remember { mutableStateOf(false) }
    var hexInput by remember { mutableStateOf(String.format("%08X", currentColor)) }

    // 更新颜色时同步滑块
    LaunchedEffect(currentColor) {
        red = ((currentColor shr 16) and 0xFF).toInt()
        green = ((currentColor shr 8) and 0xFF).toInt()
        blue = (currentColor and 0xFF).toInt()
        alpha = ((currentColor shr 24) and 0xFF).toInt()
        hexInput = String.format("%08X", currentColor)
    }

    val composedColor = remember(red, green, blue, alpha) {
        ((alpha shl 24) or (red shl 16) or (green shl 8) or blue).toLong()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // 收藏标签页切换
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                onClick = { showFavorites = false },
                label = { Text("预设") },
                selected = !showFavorites,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFFFD700),
                    selectedLabelColor = Color.Black
                )
            )
            FilterChip(
                onClick = { showFavorites = true },
                label = { Text("收藏") },
                selected = showFavorites,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFFFD700),
                    selectedLabelColor = Color.Black
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!showFavorites) {
            // 预设颜色网格
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.height(200.dp)
            ) {
                items(PRESET_COLORS) { color ->
                    ColorSwatch(
                        color = color,
                        isSelected = color == composedColor,
                        onClick = {
                            onColorSelected(color.toLong())
                        },
                        showFavoriteIcon = onFavoriteClick != null && isFavorite?.invoke(color.toLong()) == true,
                        onFavoriteClick = if (onFavoriteClick != null) {
                            { onFavoriteClick.invoke(color.toLong()) }
                        } else null
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 透明度滑块
        Text(
            text = "透明度: ${alpha}%",
            style = TextStyle(fontSize = 12.sp, color = Color.Gray)
        )
        Slider(
            value = alpha.toFloat(),
            onValueChange = { alpha = it.roundToInt() },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = Color(composedColor),
                activeTrackColor = Color(composedColor)
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 颜色预览
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 棋盘格背景用于显示透明度
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        brush = Brush.checker(
                            ShaderBrush(checkerPattern())
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(composedColor))
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "R: $red  G: $green  B: $blue",
                    style = TextStyle(fontSize = 14.sp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                // 红色滑块
                Slider(
                    value = red.toFloat(),
                    onValueChange = { red = it.roundToInt() },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Red,
                        activeTrackColor = Color.Red
                    ),
                    modifier = Modifier.height(24.dp)
                )

                // 绿色滑块
                Slider(
                    value = green.toFloat(),
                    onValueChange = { green = it.roundToInt() },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Green,
                        activeTrackColor = Color.Green
                    ),
                    modifier = Modifier.height(24.dp)
                )

                // 蓝色滑块
                Slider(
                    value = blue.toFloat(),
                    onValueChange = { blue = it.roundToInt() },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Blue,
                        activeTrackColor = Color.Blue
                    ),
                    modifier = Modifier.height(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // HEX 输入
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "HEX:", style = TextStyle(fontSize = 14.sp))
            OutlinedTextField(
                value = hexInput,
                onValueChange = { newValue ->
                    hexInput = newValue.uppercase()
                    if (hexInput.length == 8) {
                        try {
                            val color = hexInput.toLong(16)
                            alpha = ((color shr 24) and 0xFF).toInt()
                            red = ((color shr 16) and 0xFF).toInt()
                            green = ((color shr 8) and 0xFF).toInt()
                            blue = (color and 0xFF).toInt()
                        } catch (_: Exception) {}
                    }
                },
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(fontSize = 14.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 确认按钮
        Button(
            onClick = { onColorSelected(composedColor) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(composedColor))
        ) {
            Text("应用颜色", color = if (alpha > 128) Color.Black else Color.White)
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Long,
    isSelected: Boolean,
    onClick: () -> Unit,
    showFavoriteIcon: Boolean = false,
    onFavoriteClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(color))
            .then(
                if (isSelected) Modifier.border(3.dp, Color.White, CircleShape)
                else Modifier.border(1.dp, Color.Gray.copy(alpha = 0.3f), CircleShape)
            )
            .clickable { onClick() }
    ) {
        if (showFavoriteIcon && onFavoriteClick != null) {
            Icon(
                imageVector = if (isSelected) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "收藏",
                tint = if (isSelected) Color.Red else Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(14.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .clickable { onFavoriteClick() }
            )
        }
    }
}

// 棋盘格图案
private fun checkerPattern() = androidx.compose.ui.graphics.Shader { size ->
    androidx.compose.ui.graphics.Color(
        android.graphics.Color.parseColor("#CCCCCC")
    )
}
