package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val FrameShiftDarkColorScheme = darkColorScheme(
    primary = OpticalCyan,
    onPrimary = OpticalCyanDark,
    primaryContainer = OpticalCyanContainer,
    onPrimaryContainer = OpticalCyanOnContainer,
    secondary = CinemaAmber,
    onSecondary = CinemaAmberDark,
    secondaryContainer = CinemaAmberContainer,
    onSecondaryContainer = CinemaAmberOnContainer,
    tertiary = SignalEmerald,
    onTertiary = SignalEmeraldDark,
    tertiaryContainer = SignalEmeraldContainer,
    onTertiaryContainer = SignalEmeraldOnContainer,
    error = SignalCoral,
    onError = SignalCoralDark,
    errorContainer = SignalCoralContainer,
    onErrorContainer = SignalCoralOnContainer,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurfaceLow,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = SlateSurfaceHighest,
    outline = SlateOutline,
    outlineVariant = SlateOutlineVariant,
)

private val FrameShiftLightColorScheme = lightColorScheme(
    primary = OpticalBlueLight,
    onPrimary = DaylightSurface,
    primaryContainer = OpticalBlueLightContainer,
    onPrimaryContainer = OpticalBlueLightOnContainer,
    secondary = CinemaAmberLight,
    onSecondary = DaylightSurface,
    secondaryContainer = CinemaAmberLightContainer,
    onSecondaryContainer = CinemaAmberLightOnContainer,
    tertiary = SignalEmeraldLight,
    onTertiary = DaylightSurface,
    tertiaryContainer = SignalEmeraldLightContainer,
    onTertiaryContainer = SignalEmeraldLightOnContainer,
    error = SignalCoralLight,
    onError = DaylightSurface,
    errorContainer = SignalCoralLightContainer,
    onErrorContainer = SignalCoralLightOnContainer,
    background = DaylightBg,
    onBackground = TextPrimaryLight,
    surface = DaylightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = DaylightSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = DaylightSurfaceLow,
    surfaceContainer = DaylightSurface,
    surfaceContainerHigh = DaylightSurfaceHigh,
    surfaceContainerHighest = DaylightSurfaceHighest,
    outline = DaylightOutline,
    outlineVariant = DaylightOutlineVariant,
)

val FrameShiftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FrameShiftTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) FrameShiftDarkColorScheme else FrameShiftLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FrameShiftTypography,
        shapes = FrameShiftShapes,
        content = content,
    )
}
