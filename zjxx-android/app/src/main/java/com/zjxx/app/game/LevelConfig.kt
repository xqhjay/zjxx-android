package com.zjxx.app.game

/**
 * 关卡配置数据类
 *
 * @param index     关卡序号（0-based）
 * @param name      修仙境界名称
 * @param speedMult 速度倍率
 */
data class Level(
    val index: Int,
    val name: String,
    val speedMult: Float
)

/**
 * 默认关卡列表：八大修仙境界
 */
val DEFAULT_LEVELS: List<Level> = listOf(
    Level(0, "练气期", 0.5f),
    Level(1, "筑基期", 0.75f),
    Level(2, "金丹期", 1.0f),
    Level(3, "元婴期", 1.5f),
    Level(4, "化神期", 2.0f),
    Level(5, "合体期", 2.5f),
    Level(6, "大乘期", 3.0f),
    Level(7, "渡劫期", 4.0f)
)
