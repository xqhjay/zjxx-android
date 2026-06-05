# 字界修仙 - Android 汉字练习游戏

## 项目概述

**字界修仙**是一款基于 Android 平台的汉字输入练习游戏，采用修仙主题设计，帮助用户提升汉字输入速度和准确率。游戏包含三种模式：渡劫模式（挑战关卡）、修炼模式（自由练习）和试炼模式（限时挑战）。

### 技术栈

| 分类 | 技术 | 版本 |
|------|------|------|
| 语言 | Kotlin | 1.9+ |
| UI框架 | Jetpack Compose | 1.5.14 |
| 导航 | Navigation Compose | 2.7.7 |
| 数据存储 | DataStore Preferences | 1.1.1 |
| 序列化 | Kotlinx Serialization | 1.6.3 |
| 设计规范 | Material3 | 2024.06.00 |

---

## 项目架构

### 整体架构图

```
┌─────────────────────────────────────────────────────────────────┐
│                     MainActivity                                │
│                    (应用入口)                                   │
└───────────────────────┬─────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────────┐
│                      ZjxxApp                                   │
│               (Compose 根组件 + 导航)                            │
└───────────────────────┬─────────────────────────────────────────┘
                        │
        ┌───────────────┼───────────────┐
        ▼               ▼               ▼
┌─────────────┐  ┌─────────────┐  ┌─────────────┐
│  MenuScreen │  │  GameScreen │  │   Theme/    │
│   (主菜单)   │  │   (游戏界面) │  │  Stats/     │
│             │  │             │  │Achievements │
└─────────────┘  └──────┬──────┘  └─────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────────┐
│                        GameEngine                               │
│                 (游戏核心逻辑引擎)                               │
└───────────────────────┬─────────────────────────────────────────┘
                        │
        ┌───────────────┼───────────────┬───────────────┐
        ▼               ▼               ▼               ▼
┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐
│CharSetManager│  │GameMode    │  │LevelConfig  │  │FallingChar │
│ (字符集管理)  │  │ (游戏模式)  │  │  (关卡配置) │  │  (下落字符) │
└─────────────┘  └─────────────┘  └─────────────┘  └─────────────┘
```

### 模块职责划分

| 模块 | 包路径 | 职责描述 |
|------|--------|----------|
| **UI层** | `ui.screens`, `ui.components`, `ui.theme` | 界面展示、用户交互、主题管理 |
| **游戏逻辑** | `game` | 游戏引擎、字符管理、状态管理 |
| **数据层** | `data.model`, `data.repository` | 数据模型、持久化存储 |
| **工具层** | `audio`, `util` | 音效反馈、触觉振动 |

---

## 核心模块详解

### 1. 游戏引擎模块

#### 1.1 GameEngine - 核心游戏逻辑

**文件位置**: [`app/src/main/java/com/zjxx/app/game/GameEngine.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/game/GameEngine.kt)

**职责**: 管理游戏状态更新、字符生成、输入处理和练习系统。

**核心常量**:

| 常量 | 值 | 说明 |
|------|-----|------|
| `MAX_ACTIVE_CHARS` | 5 | 屏幕最大同时显示字符数 |
| `SPAWN_INTERVAL_MS` | 2500 | 字符生成间隔(毫秒) |
| `MAX_HP` | 50 | 最大生命值 |
| `TRIBULATION_DURATION_SECONDS` | 240 | 渡劫模式时长(4分钟) |

**核心方法**:

| 方法 | 功能 |
|------|------|
| `reset(mode)` | 重置游戏状态，初始化字库 |
| `update(deltaTime)` | 每帧更新，处理字符移动和碰撞 |
| `processInput(inputChar)` | 处理用户输入，匹配字符 |
| `spawnChar()` | 生成新的下落字符 |
| `levelUp()` | 渡劫模式升级 |

**字符选择策略**:
- 修炼模式：80%概率优先出未练过的字，50%概率重复练习列表中的字
- 同屏不出现重复字符（最多重试10次去重）

#### 1.2 GameMode - 游戏模式枚举

**文件位置**: [`app/src/main/java/com/zjxx/app/game/GameMode.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/game/GameMode.kt)

```kotlin
enum class GameMode(val displayName: String) {
    TRIBULATION("渡劫"),   // 速度随关卡递增，挑战极限
    CULTIVATE("修炼"),     // 用户自定义速度，轻松练习
    TRIAL("试炼")          // 速度持续递增，看能撑多久
}
```

#### 1.3 LevelConfig - 关卡配置

**文件位置**: [`app/src/main/java/com/zjxx/app/game/LevelConfig.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/game/LevelConfig.kt)

| 关卡 | 名称 | 速度倍率 |
|------|------|----------|
| 0 | 练气期 | 0.5x |
| 1 | 筑基期 | 0.75x |
| 2 | 金丹期 | 1.0x |
| 3 | 元婴期 | 1.5x |
| 4 | 化神期 | 2.0x |
| 5 | 合体期 | 2.5x |
| 6 | 大乘期 | 3.0x |
| 7 | 渡劫期 | 4.0x |

#### 1.4 GameState - 游戏状态

**文件位置**: [`app/src/main/java/com/zjxx/app/game/GameState.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/game/GameState.kt)

**状态字段**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `mode` | GameMode | 当前游戏模式 |
| `hp` | Int | 当前生命值 |
| `score` | Int | 当前得分 |
| `level` | Int | 当前关卡（渡劫模式） |
| `activeChars` | List<FallingChar> | 屏幕上活跃的字符 |
| `isPaused` | Boolean | 是否暂停 |
| `isGameOver` | Boolean | 游戏是否结束 |
| `speedMultiplier` | Float | 速度倍率 |
| `practiceList` | List<String> | 练习列表（掉落的字） |
| `pendingWrong` | String? | 待处理的错误输入 |
| `consecutiveCorrect` | Int | 连续正确次数 |

#### 1.5 CharSetManager - 字符集管理

**文件位置**: [`app/src/main/java/com/zjxx/app/game/CharSetManager.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/game/CharSetManager.kt)

**职责**: 从 `assets/data/` 目录加载字符集，支持切换和导入自定义字符集。

**字符集格式**:
```json
{
  "title": "常用字500",
  "words": ["的", "一", "是", "了", ...],
  "wordsPerGroup": 10
}
```

**支持的字符集**:
- `top0-500.json` - 常用字前500
- `top501-1000.json` - 常用字501-1000
- `top1001-1500.json` - 常用字1001-1500

---

### 2. 数据层模块

#### 2.1 数据模型

**ThemeConfig** - 主题配置
```kotlin
data class ThemeConfig(
    val name: String,           // 主题名称
    val isDark: Boolean,        // 是否深色模式
    val backgroundColor: Long,  // 背景色
    val surfaceColor: Long,     // 表面色
    val textColor: Long,        // 文字色
    val accentColor: Long,      // 强调色
    val hpBarColor: Long,       // 血条色
    val backgroundImageUri: String?  // 背景图片URI
)
```

**预设主题**: 修仙暗色、水墨丹青、碧海青天、紫气东来

**Achievement** - 成就模型
```kotlin
data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val isUnlocked: Boolean = false,
    val unlockedAt: Long? = null
)
```

**成就列表**:

| ID | 标题 | 描述 | 图标 |
|----|------|------|------|
| first_char | 初入修途 | 正确输入第一个字 | 🌱 |
| level_1 | 筑基成功 | 达到筑基期 | 🏗️ |
| level_3 | 元婴大道 | 达到元婴期 | 👶 |
| level_5 | 合体之境 | 达到合体期 | 🧘 |
| level_7 | 渡劫飞升 | 达到渡劫期 | ⚡ |
| streak_50 | 连击五十 | 连续正确输入50字 | 🔥 |
| streak_100 | 百字连击 | 连续正确输入100字 | 💥 |
| score_1000 | 千分大关 | 单局得分超过1000 | 🏆 |
| score_5000 | 五千之巅 | 单局得分超过5000 | 👑 |
| practice_1h | 苦修一载 | 累计修炼1小时 | ⏰ |
| practice_10h | 十年磨剑 | 累计修炼10小时 | ⚔️ |
| accuracy_95 | 精准如神 | 单局准确率超过95% | 🎯 |
| all_modes | 三修圆满 | 三种模式都完成过一局 | 🌟 |
| all_charsets | 博览群书 | 使用过所有字集 | 📚 |

#### 2.2 数据仓库

**GameRepository** - 游戏数据持久化
- 存储游戏记录、字符集选择、主题设置、成就解锁状态
- 使用 DataStore Preferences 存储

**StatsRepository** - 统计数据持久化
- 每日练习统计（输入字数、正确/错误数、时长）
- 支持按日期范围查询和汇总统计

---

### 3. UI层模块

#### 3.1 屏幕组件

**MenuScreen** - 主菜单
- 字符集选择器（左右切换 + 导入）
- 三种游戏模式卡片
- 底部功能按钮（主题、统计、成就）

**GameScreen** - 游戏界面
- HUD顶部栏（返回、暂停、专注模式切换）
- HP血条和分数显示
- 游戏画布（绘制下落字符）
- 输入框

**覆盖层组件**:
- `PauseOverlay` - 暂停界面
- `GameOverOverlay` - 游戏结束界面
- `TribulationResultOverlay` - 渡劫结果界面
- `SpeedSelectorOverlay` - 速度选择界面（修炼模式）

#### 3.2 通用组件

**HpBar** - 血条组件
- 支持动画过渡效果
- 根据HP百分比变色（绿→黄→红）

---

### 4. 工具模块

#### 4.1 SoundManager - 音效管理

**文件位置**: [`app/src/main/java/com/zjxx/app/audio/SoundManager.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/audio/SoundManager.kt)

- 使用 `ToneGenerator` 生成音效，无需外部音频文件
- 支持：正确输入、错误输入、升级、游戏结束

#### 4.2 HapticManager - 触觉反馈

**文件位置**: [`app/src/main/java/com/zjxx/app/util/HapticManager.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/util/HapticManager.kt)

- 支持正确输入（30ms轻震）、错误输入（80ms中震）、升级（双次震动）
- 兼容 Android O 前后版本

---

## 游戏流程

### 主流程

```
主菜单 → 选择模式 → 游戏中 → 游戏结束 → 返回主菜单
           │              │
           ▼              ▼
      选择字符集     暂停/速度设置
```

### 游戏循环

```
┌──────────────────────────────────────────────┐
│              游戏主循环 (~60fps)              │
├──────────────────────────────────────────────┤
│  1. 更新游戏状态 (deltaTime = 16ms)          │
│     - 移动字符                               │
│     - 检测掉出屏幕的字符（扣血）              │
│     - 试炼模式：每15秒加速                    │
│     - 渡劫模式：更新倒计时                    │
│                                              │
│  2. 检测游戏结束                             │
│     - HP <= 0 或 渡劫时间耗尽                 │
│                                              │
│  3. 检测是否生成新字符                       │
│     - 间隔 >= SPAWN_INTERVAL_MS              │
│     - 活跃字符数 < MAX_ACTIVE_CHARS           │
└──────────────────────────────────────────────┘
```

### 输入处理流程

```
用户输入 → 取最后一个字符 → 查找匹配的下落字符
                              │
              ┌───────────────┼───────────────┐
              ▼                               ▼
         匹配成功                          匹配失败
              │                               │
              ▼                               ▼
         消除字符                          扣1点HP
         加分+10                          加入练习列表
         播放正确音效                      播放错误音效
```

---

## 依赖关系

### 依赖树

```
MainActivity
    ├── GameRepository     (游戏数据存储)
    ├── StatsRepository    (统计数据存储)
    └── CharSetManager     (字符集管理)
            │
            ▼
    ZjxxApp (Compose根组件)
            ├── NavHost    (导航管理)
            │   ├── MenuScreen
            │   ├── GameScreen
            │   ├── ThemeRoute
            │   ├── StatsRoute
            │   └── AchievementsRoute
            │
            └── ZjxxTheme  (主题系统)
```

### 核心依赖

```kotlin
// Compose UI
implementation("androidx.compose.ui:ui")
implementation("androidx.compose.ui:ui-graphics")
implementation("androidx.compose.material3:material3")

// Navigation
implementation("androidx.navigation:navigation-compose:2.7.7")

// DataStore
implementation("androidx.datastore:datastore-preferences:1.1.1")

// Lifecycle
implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")

// Serialization
implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
```

---

## 项目运行

### 环境要求

- Android Studio Hedgehog (2023.1.1) 或更高版本
- Gradle 8.14.4
- JDK 17
- Android SDK 34 (compile/target)
- Min SDK 30

### 构建命令

```bash
# 构建 debug 版本
./gradlew assembleDebug

# 构建 release 版本
./gradlew assembleRelease

# 运行测试
./gradlew test

# 清理构建缓存
./gradlew clean
```

### 安装运行

1. 连接 Android 设备或启动模拟器
2. 在 Android Studio 中点击 "Run" 按钮
3. 或使用命令：`./gradlew installDebug`

---

## 数据存储

### 文件结构

```
├── app/
│   ├── src/main/
│   │   ├── assets/data/           # 字符集数据
│   │   │   ├── char-sets.json     # 字符集清单
│   │   │   ├── top0-500.json      # 常用字前500
│   │   │   ├── top501-1000.json   # 常用字501-1000
│   │   │   └── top1001-1500.json  # 常用字1001-1500
│   │   ├── java/com/zjxx/app/     # Kotlin源码
│   │   └── res/                   # 资源文件
│   └── build.gradle.kts           # 模块配置
└── README.md                       # 项目说明
```

### 数据存储路径

| 数据类型 | 存储方式 | 路径 |
|----------|----------|------|
| 游戏配置 | DataStore | `/data/data/com.zjxx.app/files/datastore/game_prefs.preferences_pb` |
| 统计数据 | DataStore | `/data/data/com.zjxx.app/files/datastore/stats_prefs.preferences_pb` |
| 自定义字符集 | 文件存储 | `/data/data/com.zjxx.app/files/charsets/` |

---

## 扩展开发

### 添加新字符集

1. 创建 JSON 文件，格式如下：
```json
{
  "title": "我的字集",
  "words": ["字1", "字2", "字3", ...],
  "wordsPerGroup": 10
}
```

2. 将文件放入 `assets/data/` 目录

3. 在 `char-sets.json` 中添加文件名

### 添加新主题

在 `ThemeConfig.kt` 的 `PRESET_THEMES` 列表中添加新主题配置：

```kotlin
ThemeConfig(
    name = "新主题名称",
    isDark = true,
    backgroundColor = 0xFF...,
    surfaceColor = 0xFF...,
    textColor = 0xFF...,
    accentColor = 0xFF...,
    hpBarColor = 0xFF...
)
```

### 添加新成就

在 `Achievement.kt` 的 `ACHIEVEMENTS` 列表中添加新成就，并在 `GameScreen.kt` 的 `checkAchievements` 函数中添加解锁逻辑。

---

## 版本历史

| 版本 | 日期 | 说明 |
|------|------|------|
| 1.0 | 2024 | 初始版本，包含三种游戏模式、多主题支持、成就系统 |

---

## 许可证

本项目仅供学习和参考使用。