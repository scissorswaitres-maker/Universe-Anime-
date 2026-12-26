package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun darkScheme(amoled: Boolean) = darkColorScheme(
    primary = CoralCrimson,
    onPrimary = Color.White,
    primaryContainer = CoralContainer,
    onPrimaryContainer = CoralOnContainer,
    secondary = CyanGlow,
    onSecondary = Color(0xFF061B22),
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanGlow,
    tertiary = AmberGold,
    onTertiary = Color(0xFF261800),
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberGold,
    background = if (amoled) AmoledBlack else ObsidianBg,
    onBackground = TextPrimary,
    surface = if (amoled) Color(0xFF0A0A0D) else SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = if (amoled) AmoledBlack else Color(0xFF07080B),
    surfaceContainerLow = if (amoled) Color(0xFF0C0D12) else SurfaceDark,
    surfaceContainer = if (amoled) Color(0xFF12141A) else Color(0xFF171A24),
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceHighest,
    outline = OutlineSubtle,
    outlineVariant = Color(0xFF1E2333),
    error = Color(0xFFFF6B6B),
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = CoralCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E7),
    onPrimaryContainer = Color(0xFF7D0011),
    secondary = Color(0xFF0088A8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8F3FA),
    onSecondaryContainer = Color(0xFF004C5E),
    tertiary = Color(0xFFC27A00),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0xFFD6DCE8),
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KiroAnimeTheme(
    darkTheme: Boolean = true,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) darkScheme(amoledBlack) else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
