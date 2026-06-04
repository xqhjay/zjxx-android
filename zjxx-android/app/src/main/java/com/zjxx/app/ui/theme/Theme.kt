package com.zjxx.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.zjxx.app.data.model.ThemeConfig

/** 将 ThemeConfig 中的 Long 颜色值转为 Compose Color */
fun Long.toComposeColor(): Color = Color(this)

/**
 * 字界修仙排版配置
 *
 * 使用中文友好的字体大小和行高。
 */
val ZjxxTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 42.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 48.sp
    ),
    displayMedium = TextStyle(
        fontSize = 36.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 42.sp
    ),
    displaySmall = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 34.sp
    ),
    headlineLarge = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 30.sp
    ),
    headlineMedium = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 26.sp
    ),
    headlineSmall = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 24.sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 14.sp
    )
)

/**
 * 字界修仙 应用主题
 *
 * 基于 ThemeConfig 动态生成颜色方案，支持深色/浅色主题切换。
 */
@Composable
fun ZjxxTheme(
    themeConfig: ThemeConfig,
    content: @Composable () -> Unit
) {
    val backgroundColor = themeConfig.backgroundColor.toComposeColor()
    val surfaceColor = themeConfig.surfaceColor.toComposeColor()
    val textColor = themeConfig.textColor.toComposeColor()
    val accentColor = themeConfig.accentColor.toComposeColor()
    val hpBarColor = themeConfig.hpBarColor.toComposeColor()

    val colorScheme = if (themeConfig.isDark) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = backgroundColor,
            secondary = accentColor.copy(alpha = 0.7f),
            onSecondary = backgroundColor,
            tertiary = hpBarColor,
            background = backgroundColor,
            onBackground = textColor,
            surface = surfaceColor,
            onSurface = textColor,
            surfaceVariant = surfaceColor.copy(alpha = 0.8f),
            onSurfaceVariant = textColor.copy(alpha = 0.7f),
            outline = textColor.copy(alpha = 0.3f),
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor.copy(alpha = 0.7f),
            onSecondary = Color.White,
            tertiary = hpBarColor,
            background = backgroundColor,
            onBackground = textColor,
            surface = surfaceColor,
            onSurface = textColor,
            surfaceVariant = surfaceColor.copy(alpha = 0.8f),
            onSurfaceVariant = textColor.copy(alpha = 0.7f),
            outline = textColor.copy(alpha = 0.3f),
        )
    }

    // 设置状态栏和导航栏颜色
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = backgroundColor.toArgb()
            window.navigationBarColor = backgroundColor.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !themeConfig.isDark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !themeConfig.isDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZjxxTypography,
        content = content
    )
}
