package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ConsoleAmber,
    onPrimary = Color(0xFF280D00),
    primaryContainer = ConsoleAmberContainer,
    onPrimaryContainer = OnConsoleAmberContainer,
    secondary = ConsoleTeal,
    onSecondary = Color(0xFF00201D),
    secondaryContainer = ConsoleTealContainer,
    onSecondaryContainer = OnConsoleTealContainer,
    tertiary = ConsoleIndigo,
    onTertiary = Color(0xFF0A144A),
    tertiaryContainer = ConsoleIndigoContainer,
    onTertiaryContainer = OnConsoleIndigoContainer,
    background = ConsoleObsidian,
    onBackground = ConsoleInk,
    surface = ConsoleObsidian,
    onSurface = ConsoleInk,
    surfaceVariant = ConsoleSlateHigh,
    onSurfaceVariant = ConsoleInkMuted,
    surfaceContainerLowest = ConsoleObsidian,
    surfaceContainerLow = ConsoleSlate,
    surfaceContainer = ConsoleSlateHigh,
    surfaceContainerHigh = ConsoleSlateHighest,
    outline = ConsoleHairline,
    outlineVariant = Color(0xFF282D37),
    error = ConsoleError,
    errorContainer = ConsoleErrorContainer,
    onErrorContainer = OnConsoleErrorContainer,
)

private val LightColorScheme = lightColorScheme(
    primary = SignalAmber,
    onPrimary = Color.White,
    primaryContainer = SignalAmberContainer,
    onPrimaryContainer = OnSignalAmberContainer,
    secondary = SignalTeal,
    onSecondary = Color.White,
    secondaryContainer = SignalTealContainer,
    onSecondaryContainer = OnSignalTealContainer,
    tertiary = SignalIndigo,
    onTertiary = Color.White,
    tertiaryContainer = SignalIndigoContainer,
    onTertiaryContainer = OnSignalIndigoContainer,
    background = StudioIvory,
    onBackground = StudioInk,
    surface = StudioIvory,
    onSurface = StudioInk,
    surfaceVariant = StudioSand,
    onSurfaceVariant = StudioInkMuted,
    surfaceContainerLowest = StudioPaper,
    surfaceContainerLow = StudioPaper,
    surfaceContainer = StudioSand,
    surfaceContainerHigh = StudioSandHigh,
    outline = StudioHairline,
    outlineVariant = Color(0xFFE3DDD0),
    error = SignalError,
    errorContainer = SignalErrorContainer,
    onErrorContainer = OnSignalErrorContainer,
)

val GlyphCodeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GlyphCodeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GlyphCodeShapes,
        content = content,
    )
}
