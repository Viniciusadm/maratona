package com.archieapps.maratona.ui.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class MaratonaPalette(
    val accent: Color,
    val accentWash: Color,
    val accentInk: Color,
    val social: Color,
    val socialWash: Color,
    val socialInk: Color,
    val hairline: Color,
    val inkFaint: Color,
    val success: Color,
    val successWash: Color,
    val warn: Color,
    val warnWash: Color,
    val dangerWash: Color,
    val elevatedHigh: Color,
    val elevatedTop: Color,
)

private val palette = MaratonaPalette(
    accent = VioletLight,
    accentWash = VioletDeep,
    accentInk = VioletInk,
    social = VioletLight,
    socialWash = VioletDeep,
    socialInk = VioletInk,
    hairline = Hairline,
    inkFaint = InkFaint,
    success = SuccessGreen,
    successWash = SuccessWash,
    warn = WarnAmber,
    warnWash = WarnWash,
    dangerWash = DangerWash,
    elevatedHigh = ElevatedHigh,
    elevatedTop = ElevatedTop,
)

val LocalMaratonaPalette = staticCompositionLocalOf { palette }

val CoverScrim = Brush.verticalGradient(
    0.40f to Color.Transparent,
    0.88f to Canvas.copy(alpha = 0.72f),
    1f to Canvas.copy(alpha = 0.94f),
)

private val colorScheme = darkColorScheme(
    primary = Violet,
    onPrimary = OnViolet,
    primaryContainer = Violet,
    onPrimaryContainer = OnViolet,
    inversePrimary = VioletLight,
    secondary = Lilac,
    onSecondary = OnLilac,
    secondaryContainer = ElevatedTop,
    onSecondaryContainer = Ink,
    tertiary = VioletLight,
    onTertiary = VioletDeep,
    tertiaryContainer = VioletDeep,
    onTertiaryContainer = VioletInk,
    background = Canvas,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Elevated,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Canvas,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = Elevated,
    surfaceContainerHigh = ElevatedHigh,
    surfaceContainerHighest = ElevatedTop,
    outline = Outline,
    outlineVariant = Hairline,
    error = DangerRed,
    onError = OnDangerRed,
    errorContainer = DangerWash,
    onErrorContainer = Ink,
    scrim = Color.Black,
)

@Composable
fun MaratonaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaratonaTypography,
        shapes = MaratonaShapes,
        content = content,
    )
}
