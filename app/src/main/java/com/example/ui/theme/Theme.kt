package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = LedCyan,
    onPrimary = Color(0xFF04131E),
    primaryContainer = Color(0xFF0D2E42),
    onPrimaryContainer = LedCyanBright,
    secondary = LedAmber,
    onSecondary = Color(0xFF1F1200),
    secondaryContainer = Color(0xFF382405),
    onSecondaryContainer = LedAmberBright,
    tertiary = StatusOnline,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextMuted,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = StatusOffline,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LedCyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDF3FF),
    onPrimaryContainer = Color(0xFF003552),
    secondary = LedAmberDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF0D4),
    onSecondaryContainer = Color(0xFF4A2800),
    tertiary = StatusOnline,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextMuted,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    error = StatusOffline,
    onError = Color.White
)

@Immutable
data class CockpitVisualTokens(
    val isDark: Boolean,
    val backdropTop: Color,
    val backdropBottom: Color,
    val cardGlassTop: Color,
    val cardGlassBottom: Color,
    val rimHighlight: Color,
    val dockSurface: Color
)

val LocalCockpitTokens = staticCompositionLocalOf {
    CockpitVisualTokens(
        isDark = true,
        backdropTop = DarkBg,
        backdropBottom = DarkBgGradientBottom,
        cardGlassTop = Color(0xFF151E30),
        cardGlassBottom = Color(0xFF0E1420),
        rimHighlight = Color(0x28FFFFFF),
        dockSurface = Color(0xF00D1320)
    )
}

private val MahzShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MahzTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val cockpitTokens = if (useDark) {
        CockpitVisualTokens(
            isDark = true,
            backdropTop = DarkBg,
            backdropBottom = DarkBgGradientBottom,
            cardGlassTop = Color(0xFF151E30),
            cardGlassBottom = Color(0xFF0E1420),
            rimHighlight = Color(0x26FFFFFF),
            dockSurface = Color(0xF20C121E)
        )
    } else {
        CockpitVisualTokens(
            isDark = false,
            backdropTop = LightBg,
            backdropBottom = LightBgGradientBottom,
            cardGlassTop = Color(0xFFFFFFFF),
            cardGlassBottom = Color(0xFFF6F9FD),
            rimHighlight = Color(0x88FFFFFF),
            dockSurface = Color(0xF5FFFFFF)
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalCockpitTokens provides cockpitTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MahzTypography,
            shapes = MahzShapes
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}
