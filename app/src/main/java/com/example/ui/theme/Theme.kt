package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DailyTaskExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoSoft: Color,
    val barBackground: Color,
    val subtleBorder: Color,
    val accentText: Color,
    val isDark: Boolean,
) {
    val successSoft: Color get() = successContainer
    val warningSoft: Color get() = warningContainer
    val dangerSoft: Color get() = dangerContainer
}

private val LightExtendedColors = DailyTaskExtendedColors(
    success = LightSuccess,
    successContainer = LightSuccessSoft,
    warning = LightWarning,
    warningContainer = LightWarningSoft,
    dangerContainer = LightDangerSoft,
    info = Color(0xFF0284C7),
    infoSoft = Color(0xFFE0F2FE),
    barBackground = LightBarBg,
    subtleBorder = LightBorder,
    accentText = LightAccentText,
    isDark = false,
)

private val DarkExtendedColors = DailyTaskExtendedColors(
    success = DarkSuccess,
    successContainer = DarkSuccessSoft,
    warning = DarkWarning,
    warningContainer = DarkWarningSoft,
    dangerContainer = DarkDangerSoft,
    info = Color(0xFF38BDF8),
    infoSoft = Color(0xFF0C4A6E),
    barBackground = DarkBarBg,
    subtleBorder = DarkBorder,
    accentText = DarkAccentText,
    isDark = true,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = LightAccentSoft,
    onPrimaryContainer = LightAccentText,
    secondary = LightAccentHover,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = LightWarning,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMuted,
    outline = LightBorder,
    outlineVariant = LightOutlineVariant,
    error = LightDanger,
    onError = Color.White,
    errorContainer = LightDangerSoft,
    onErrorContainer = LightDanger,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color.White,
    primaryContainer = DarkAccentSoft,
    onPrimaryContainer = DarkAccentText,
    secondary = DarkAccentHover,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = DarkWarning,
    onTertiary = Color(0xFF451A03),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkBorder,
    outlineVariant = DarkOutlineVariant,
    error = DarkDanger,
    onError = Color(0xFF450A0A),
    errorContainer = DarkDangerSoft,
    onErrorContainer = DarkDanger,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun DailyTaskTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    lang: String = "en",
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val typography = buildAppTypography(lang)

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content,
        )
    }
}

object DailyTaskColors {
    val extended: DailyTaskExtendedColors
        @Composable get() = LocalExtendedColors.current
}
