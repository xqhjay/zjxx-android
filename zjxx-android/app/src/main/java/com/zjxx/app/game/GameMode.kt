package com.zjxx.app.game

/**
 * 游戏模式枚举
 *
 * - 渡劫(TRIBULATION): 速度随关卡递增，挑战极限
 * - 修炼(CULTIVATE): 用户自定义速度，轻松练习
 * - 试炼(TRIAL): 速度持续递增，看能撑多久
 */
enum class GameMode(val displayName: String) {
    TRIBULATION("渡劫"),
    CULTIVATE("修炼"),
    TRIAL("试炼")
}
