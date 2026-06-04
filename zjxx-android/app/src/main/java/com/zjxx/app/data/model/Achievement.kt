package com.zjxx.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val isUnlocked: Boolean = false,
    val unlockedAt: Long? = null
)

val ACHIEVEMENTS: List<Achievement> = listOf(
    Achievement(id = "first_char", title = "初入修途", description = "正确输入第一个字", icon = "🌱"),
    Achievement(id = "level_1", title = "筑基成功", description = "达到筑基期", icon = "🏗️"),
    Achievement(id = "level_3", title = "元婴大道", description = "达到元婴期", icon = "👶"),
    Achievement(id = "level_5", title = "合体之境", description = "达到合体期", icon = "🧘"),
    Achievement(id = "level_7", title = "渡劫飞升", description = "达到渡劫期", icon = "⚡"),
    Achievement(id = "streak_50", title = "连击五十", description = "连续正确输入50字", icon = "🔥"),
    Achievement(id = "streak_100", title = "百字连击", description = "连续正确输入100字", icon = "💥"),
    Achievement(id = "score_1000", title = "千分大关", description = "单局得分超过1000", icon = "🏆"),
    Achievement(id = "score_5000", title = "五千之巅", description = "单局得分超过5000", icon = "👑"),
    Achievement(id = "practice_1h", title = "苦修一载", description = "累计修炼1小时", icon = "⏰"),
    Achievement(id = "practice_10h", title = "十年磨剑", description = "累计修炼10小时", icon = "⚔️"),
    Achievement(id = "accuracy_95", title = "精准如神", description = "单局准确率超过95%", icon = "🎯"),
    Achievement(id = "all_modes", title = "三修圆满", description = "三种模式都完成过一局", icon = "🌟"),
    Achievement(id = "all_charsets", title = "博览群书", description = "使用过所有字集", icon = "📚")
)
