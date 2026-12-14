package com.jisuanyusuiji.toolbox.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.data.Prefs

private val LightColors = lightColorScheme(
    primary = Color(0xFF005E9D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFEBFF),
    onPrimaryContainer = Color(0xFF001257),
    secondary = Color(0xFF5B5D72),
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiary = Color(0xFF77536D),
    tertiaryContainer = Color(0xFFFFD7F0),
    onTertiaryContainer = Color(0xFF2D1228),
    background = Color(0xFFF3F6FB),
    surface = Color(0xFFF3F6FB),
    surfaceVariant = Color(0xFFE7EFF9),
    surfaceContainerHighest = Color.White,
    surfaceContainer = Color(0xFFE8F0FD),
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color.White,
    outlineVariant = Color(0xFFD8E3F3),
    onSurface = Color(0xFF162746),
    onSurfaceVariant = Color(0xFF526580),
    outline = Color(0xFF667A96)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6BD6FF),
    onPrimary = Color(0xFF002A40),
    primaryContainer = Color(0xFF104E74),
    onPrimaryContainer = Color(0xFFDFEBFF),
    secondary = Color(0xFFC4C5DD),
    secondaryContainer = Color(0xFF273D5E),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFE6BAD7),
    tertiaryContainer = Color(0xFF5D3C53),
    onTertiaryContainer = Color(0xFFFFD7F0),
    background = Color(0xFF070F1C),
    surface = Color(0xFF070F1C),
    surfaceVariant = Color(0xFF233957),
    surfaceContainerHighest = Color(0xFF111E30),
    surfaceContainer = Color(0xFF1E304C),
    surfaceContainerLow = Color(0xFF111E30),
    surfaceContainerHigh = Color(0xFF223653),
    outlineVariant = Color(0xFF354D6C),
    onSurface = Color(0xFFEBF2FF),
    onSurfaceVariant = Color(0xFFB4C7E4),
    outline = Color(0xFF91909A)
)

/** 统一使用更圆润的卡片/按钮形状，界面更现代。 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ToolboxTheme(
    themeMode: String = Prefs.THEME_SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        Prefs.THEME_DARK -> true
        Prefs.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        shapes = AppShapes,
        content = content
    )
}
