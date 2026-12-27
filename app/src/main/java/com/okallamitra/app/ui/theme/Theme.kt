package com.okallamitra.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

// Every role is set: any left out falls back to Material's lavender in dialogs, menus and pickers.
private val AppColors = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = SurfaceWhite,
    primaryContainer = MintGreen,
    onPrimaryContainer = PrimaryDark,
    secondary = PaddyGreen,
    onSecondary = SurfaceWhite,
    secondaryContainer = MintGreen,
    onSecondaryContainer = PrimaryDark,
    tertiary = Turmeric,
    onTertiary = TextPrimary,
    tertiaryContainer = TurmericTint,
    onTertiaryContainer = TurmericInk,
    background = BackgroundGreenTint,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = QuietTint,
    onSurfaceVariant = TextSecondary,
    surfaceTint = PrimaryGreen,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = SurfaceWhite,
    surfaceContainer = SurfaceWhite,
    surfaceContainerHigh = SurfaceWhite,
    surfaceContainerHighest = QuietTint,
    error = AlertRed,
    onError = SurfaceWhite,
    errorContainer = AlertTint,
    onErrorContainer = AlertRed,
    outline = androidx.compose.ui.graphics.Color(0xFF8A9A8F),
    outlineVariant = DividerGrey
)

/** Light only: it stays readable in direct sun, where most people use the app. */
@Composable
fun OkallaMitraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AppColors, typography = Typography, shapes = AppShapes, content = content)
}
