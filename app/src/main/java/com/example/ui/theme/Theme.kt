package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ParticleLabColorScheme = darkColorScheme(
    primary = LabCyan,
    onPrimary = Color(0xFF04141D),
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = LabTextPrimary,
    secondary = LabAmber,
    onSecondary = Color(0xFF1E1402),
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = LabTextPrimary,
    tertiary = LabEmerald,
    onTertiary = Color(0xFF031A10),
    background = ObsidianVoid,
    onBackground = LabTextPrimary,
    surface = ObsidianSurface,
    onSurface = LabTextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = LabTextSecondary,
    outline = ObsidianOutline,
    error = LabCoral,
    onError = Color.White,
)

@Composable
fun ParticleLifeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ParticleLabColorScheme,
        typography = Typography,
        content = content,
    )
}
