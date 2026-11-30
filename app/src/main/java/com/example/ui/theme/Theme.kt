package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.calculator.model.ThemePreference

@Immutable
data class CalculatorPalette(
    val digitKeyBg: Color,
    val digitKeyFg: Color,
    val functionKeyBg: Color,
    val functionKeyFg: Color,
    val operatorKeyBg: Color,
    val operatorKeyFg: Color,
    val equalsKeyBg: Color,
    val equalsKeyFg: Color,
    val clearKeyBg: Color,
    val clearKeyFg: Color,
    val displayCardBg: Color,
    val displayGlow: Color,
    val accentCyan: Color,
    val accentAmber: Color,
    val accentEmerald: Color,
    val accentViolet: Color,
    val isDark: Boolean,
)

private val DarkPalette = CalculatorPalette(
    digitKeyBg = DarkKeyDigit,
    digitKeyFg = DarkTextPrimary,
    functionKeyBg = DarkKeyFunction,
    functionKeyFg = ElectricCyan,
    operatorKeyBg = Color(0xFF292524),
    operatorKeyFg = WarmAmber,
    equalsKeyBg = ElectricCyan,
    equalsKeyFg = Color(0xFF06131F),
    clearKeyBg = Color(0xFF311622),
    clearKeyFg = CoralClear,
    displayCardBg = DarkSurface,
    displayGlow = ElectricCyan.copy(alpha = 0.14f),
    accentCyan = ElectricCyan,
    accentAmber = WarmAmber,
    accentEmerald = EmeraldSolve,
    accentViolet = VioletGraph,
    isDark = true,
)

private val LightPalette = CalculatorPalette(
    digitKeyBg = LightKeyDigit,
    digitKeyFg = LightTextPrimary,
    functionKeyBg = LightKeyFunction,
    functionKeyFg = ElectricCyanDark,
    operatorKeyBg = Color(0xFFFEF3C7),
    operatorKeyFg = WarmAmberDark,
    equalsKeyBg = ElectricCyanDark,
    equalsKeyFg = Color.White,
    clearKeyBg = Color(0xFFFFE4E6),
    clearKeyFg = CoralClearDark,
    displayCardBg = LightSurface,
    displayGlow = ElectricCyanDark.copy(alpha = 0.10f),
    accentCyan = ElectricCyanDark,
    accentAmber = WarmAmberDark,
    accentEmerald = EmeraldSolveDark,
    accentViolet = VioletGraph,
    isDark = false,
)

val LocalCalculatorPalette = staticCompositionLocalOf { DarkPalette }

private val CoolDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF06131F),
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = DarkTextPrimary,
    secondary = WarmAmber,
    onSecondary = Color(0xFF1F1302),
    secondaryContainer = DarkKeyOperator,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = EmeraldSolve,
    onTertiary = Color(0xFF031B12),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = CoralClear,
    onError = Color.White,
)

private val CoolLightColorScheme = lightColorScheme(
    primary = ElectricCyanDark,
    onPrimary = Color.White,
    primaryContainer = LightKeyOperator,
    onPrimaryContainer = LightTextPrimary,
    secondary = WarmAmberDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = LightTextPrimary,
    tertiary = EmeraldSolveDark,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = CoralClearDark,
    onError = Color.White,
)

@Composable
fun CoolCalculatorTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) CoolDarkColorScheme else CoolLightColorScheme
    val palette = if (useDark) DarkPalette else LightPalette

    CompositionLocalProvider(LocalCalculatorPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
