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
| 图片加载 | Coil | 2.6.0 |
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
│  MenuScreen │  │  GameScreen │  │ ThemeRoute  │
│   (主菜单)   │  │   (游戏界面) │  │  (主题设置) │
│             │  │             │  │             │
└──────┬──────┘  └──────┬──────┘  └──────┬──────┘
       │                │                │
       ▼                ▼                ▼
┌─────────────────────────────────────────────────────────────────┐
│                     BackgroundContainer                         │
│               (背景图片支持 + 透明度控制)                          │
└───────────────────────┬─────────────────────────────────────────┘
                        │
        ┌───────────────┼───────────────┐
        ▼               ▼               ▼
┌─────────────┐  ┌─────────────┐  ┌─────────────┐
│CharSetManager│  │GameEngine  │  │ GameRepository│
│  (字集管理)  │  │  (游戏引擎)  │  │  (数据持久化) │
└─────────────┘  └─────────────┘  └─────────────┘
```

### 模块职责划分

| 模块 | 包路径 | 职责描述 |
|------|--------|----------|
| **UI层** | `ui.screens`, `ui.components`, `ui.theme` | 界面展示、用户交互、主题管理、背景图片 |
| **游戏逻辑** | `game` | 游戏引擎、字符管理、状态管理 |
| **数据层** | `data.model`, `data.repository` | 数据模型、持久化存储 |
| **工具层** | `audio`, `util` | 音效反馈、触觉振动 |

---

## 核心模块详解

### 1. 字集管理模块 (CharSetManager)

**文件位置**: [`app/src/main/java/com/zjxx/app/game/CharSetManager.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/game/CharSetManager.kt)

**核心功能**:

| 功能 | 说明 |
|------|------|
| 新建字集 | 支持手动输入汉字或从txt文件导入 |
| 编辑字集 | 支持编辑所有字集（内置可重置为默认） |
| 删除字集 | 仅支持删除自定义字集 |
| 字集切换 | 支持下拉框选择字集 |

**字符集格式**:
```json
{
  "title": "常用字500",
  "words": ["的", "一", "是", "了", ...]
}
```

**支持的文件导入格式**:
- 每行一个汉字
- 逗号分隔的汉字列表
- 空格分隔的汉字列表

### 2. 主题配置 (ThemeConfig)

**文件位置**: [`app/src/main/java/com/zjxx/app/data/model/ThemeConfig.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/data/model/ThemeConfig.kt)

**配置字段**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `name` | String | 主题名称 |
| `isDark` | Boolean | 是否深色模式 |
| `backgroundColor` | Long | 背景颜色（ARGB） |
| `surfaceColor` | Long | 卡片颜色（ARGB） |
| `textColor` | Long | 文字颜色（ARGB） |
| `accentColor` | Long | 强调色（ARGB） |
| `hpBarColor` | Long | 血条颜色（ARGB） |
| `menuBackgroundImageUri` | String? | 主界面背景图片路径 |
| `gameBackgroundImageUri` | String? | 游戏界面背景图片路径 |
| `backgroundAlpha` | Int | 背景透明度（0-100） |
| `surfaceAlpha` | Int | 卡片透明度（0-100） |
| `favoriteColors` | List<Long> | 收藏颜色列表 |

**预设主题**: 修仙暗色、水墨丹青、碧海青天、紫气东来

### 3. 增强版颜色选择器 (EnhancedColorPicker)

**文件位置**: [`app/src/main/java/com/zjxx/app/ui/components/EnhancedColorPicker.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/ui/components/EnhancedColorPicker.kt)

**功能特性**:

| 特性 | 说明 |
|------|------|
| 预设调色板 | 56种预设颜色，支持快速选择 |
| 透明度滑块 | 0-255 级别透明度调节 |
| RGB滑块 | 独立红色、绿色、蓝色滑块 |
| HEX输入 | 支持直接输入十六进制颜色值 |
| 收藏颜色 | 可收藏常用颜色（待持久化） |
| 实时预览 | 棋盘格背景显示透明度效果 |

### 4. 背景容器组件 (BackgroundContainer)

**文件位置**: [`app/src/main/java/com/zjxx/app/ui/theme/Theme.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/ui/theme/Theme.kt#L108-L152)

**功能**:
- 支持设置主界面背景图片和游戏界面背景图片
- 半透明渐变遮罩层
- 透明度控制
- Coil 图片加载

### 5. 游戏引擎模块

#### 5.1 GameEngine - 核心游戏逻辑

**文件位置**: [`app/src/main/java/com/zjxx/app/game/GameEngine.kt`](file:///workspace/zjxx-android/app/src/main/java/com/zjxx/app/game/GameEngine.kt)

**核心方法**:

| 方法 | 功能 |
|------|------|
| `reset(mode)` | 重置游戏状态，初始化字库 |
| `update(deltaTime)` | 每帧更新，处理字符移动和碰撞 |
| `processInput(inputChar)` | 处理用户输入，匹配字符 |
| `spawnChar()` | 生成新的下落字符 |
| `setCultivateSpeed(multiplier)` | 设置修炼模式速度 |
| `resetCultivateStartTime()` | 重置修炼开始时间（点击确定后调用） |
| `togglePause()` | 暂停/恢复游戏 |
| `levelUp()` | 渡劫模式升级 |

**修炼模式流程**:
```
进入修炼模式 → 弹出速度设置 → 用户设定速度 → 点击"开始修炼"
    ↓
resetCultivateStartTime() → togglePause() → 正式开始计时和游戏
```

---

## UI设计规范

### 商业级UI特点

| 特点 | 实现 |
|------|------|
| **卡片设计** | 圆角卡片（16-20dp）、阴影elevation |
| **渐变按钮** | 模式选择卡片使用水平渐变 |
| **图标背景** | 半透明圆形背景增强层次感 |
| **发光标题** | 文字描边和阴影效果 |
| **颜色系统** | 统一的强调色、透明度控制 |
| **间距规范** | 统一的间距倍数（8dp基准） |

### 主题切换效果

- 状态栏和导航栏颜色同步更新
- 背景图片支持（主界面和游戏界面独立）
- 透明度动态调节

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
            │   ├── MenuRoute → MenuScreen
            │   ├── GameRoute → GameScreen + BackgroundContainer
            │   ├── ThemeRoute → ThemeEditDialog
            │   ├── StatsRoute
            │   ├── AchievementsRoute
            │   └── CharSetManagerScreen
            │
            └── ZjxxTheme  (主题系统 + 透明度 + 背景图片)
```

### 核心依赖

```kotlin
// Compose UI
implementation("androidx.compose.ui:ui")
implementation("androidx.compose.ui:ui-graphics")
implementation("androidx.compose.material3:material3")
implementation("androidx.compose.material:material-icons-extended")

// Navigation
implementation("androidx.navigation:navigation-compose:2.7.7")

// DataStore
implementation("androidx.datastore:datastore-preferences:1.1.1")

// Lifecycle
implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")

// Image Loading
implementation("io.coil-kt:coil-compose:2.6.0")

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

# 清理构建缓存
./gradlew clean
```

---

## 扩展开发

### 添加新字符集

1. **手动输入方式**:
   - 在字集管理界面点击"新建字集"
   - 输入字集名称
   - 在文本框中输入汉字（每行一个或逗号分隔）

2. **文件导入方式**:
   - 在字集管理界面点击"新建字集"
   - 切换到"从文件导入"标签
   - 点击"选择文件"按钮
   - 支持 .txt 文件，每行一个汉字或逗号分隔

3. **内置字集编辑**:
   - 编辑内置字集后会创建副本
   - 点击"重置"按钮可恢复为默认状态

### 添加新主题

在主题设置界面点击"新建主题"，支持:
- 自定义颜色（使用增强版颜色选择器）
- 设置透明度（背景和卡片）
- 设置背景图片（主界面和游戏界面）
- 深色/浅色模式切换

### 背景图片设置

1. 进入主题设置
2. 创建或编辑主题
3. 点击"主界面"或"游戏界面"按钮选择图片
4. 图片会自动复制到应用私有目录
5. 可以通过点击"主界面 ✕"或"游戏界面 ✕"删除已设置的图片

---

## 版本历史

| 版本 | 日期 | 更新内容 |
|------|------|----------|
| 1.1 | 2024 | 新增：字集管理（新建/编辑/删除）、增强版颜色选择器、背景图片支持、透明度控制、商业级UI优化 |
| 1.0 | 2024 | 初始版本，包含三种游戏模式、多主题支持、成就系统 |

---

## 许可证

本项目仅供学习和参考使用。