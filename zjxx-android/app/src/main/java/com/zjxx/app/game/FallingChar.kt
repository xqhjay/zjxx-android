package com.zjxx.app.game

/**
 * 下落字符数据类
 *
 * @param char   显示的汉字
 * @param x      水平位置，0-1 归一化
 * @param y      垂直位置，像素坐标，从屏幕上方外（负值）下落到屏幕底部
 * @param speed  下落速度（像素/秒）
 * @param id     唯一标识符
 */
data class FallingChar(
    val char: String,
    val x: Float,
    val y: Float,
    val speed: Float,
    val id: Long
)
