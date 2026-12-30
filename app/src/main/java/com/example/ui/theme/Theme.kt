package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = BrandBlueDeep,
    secondary = SunsetCoral,
    onSecondary = Color.White,
    secondaryContainer = SunsetCoralSoft,
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = FreshMint,
    onTertiary = Color.White,
    tertiaryContainer = FreshMintSoft,
    onTertiaryContainer = Color(0xFF064E3B),
    error = AlertRose,
    onError = Color.White,
    errorContainer = AlertRoseSoft,
    onErrorContainer = Color(0xFF7F1D1D),
    background = SilkCanvas,
    onBackground = TextPrimary,
    surface = SilkCanvas,
    onSurface = TextPrimary,
    surfaceVariant = FieldBg,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = CardWhite,
    surfaceContainer = FieldBg,
    surfaceContainerHigh = Color(0xFFE9EFF6),
    surfaceContainerHighest = BorderSubtle,
    outline = TextMuted,
    outlineVariant = BorderSubtle,
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = Color(0xFF062849),
    primaryContainer = Color(0xFF15375E),
    onPrimaryContainer = BrandBlueContainer,
    secondary = Color(0xFFFB923C),
    onSecondary = Color(0xFF431407),
    secondaryContainer = Color(0xFF6B2810),
    onSecondaryContainer = SunsetCoralSoft,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = FreshMintSoft,
    background = NightCanvas,
    onBackground = NightText,
    surface = NightCanvas,
    onSurface = NightText,
    surfaceVariant = NightCardHigh,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLowest = NightCard,
    surfaceContainerLow = NightCard,
    surfaceContainer = NightCardHigh,
    surfaceContainerHigh = Color(0xFF263449),
    surfaceContainerHighest = NightBorder,
    outline = Color(0xFF64748B),
    outlineVariant = NightBorder,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LingDuiTongTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
