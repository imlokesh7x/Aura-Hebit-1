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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode

@Immutable
data class AuraExtendedColors(
    val isDark: Boolean,
    val canvas: Color,
    val glassCard: Color,
    val glassElevated: Color,
    val rimStroke: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val emberStart: Color,
    val emberEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cutoutSurface: Color
)

private val DarkExtended = AuraExtendedColors(
    isDark = true,
    canvas = OledBackground,
    glassCard = OledSurfaceCard,
    glassElevated = OledSurfaceElevated,
    rimStroke = OledBorderRim,
    primaryAccent = EmeraldGlow,
    secondaryAccent = TealGlow,
    emberStart = EmberAmber,
    emberEnd = EmberRose,
    textPrimary = IvoryText,
    textSecondary = SageSlate,
    cutoutSurface = CutoutBlack
)

private val LightExtended = AuraExtendedColors(
    isDark = false,
    canvas = AlabasterBackground,
    glassCard = LightSurfaceCard,
    glassElevated = LightSurfaceElevated,
    rimStroke = LightBorderRim,
    primaryAccent = EmeraldLight,
    secondaryAccent = TealLight,
    emberStart = AmberLight,
    emberEnd = OrangeLight,
    textPrimary = PineCharcoal,
    textSecondary = MutedSage,
    cutoutSurface = CutoutBlack
)

val LocalAuraColors = staticCompositionLocalOf { DarkExtended }

private val AuraDarkScheme = darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = Color(0xFF04261B),
    secondary = TealGlow,
    onSecondary = Color(0xFF042524),
    tertiary = EmberAmber,
    onTertiary = Color(0xFF2B1B00),
    background = OledBackground,
    onBackground = IvoryText,
    surface = OledSurfaceCard,
    onSurface = IvoryText,
    surfaceVariant = OledSurfaceElevated,
    onSurfaceVariant = SageSlate,
    outline = OledBorderRim,
    outlineVariant = Color(0xFF1A2823)
)

private val AuraLightScheme = lightColorScheme(
    primary = EmeraldLight,
    onPrimary = Color.White,
    secondary = TealLight,
    onSecondary = Color.White,
    tertiary = AmberLight,
    onTertiary = Color.White,
    background = AlabasterBackground,
    onBackground = PineCharcoal,
    surface = LightSurfaceCard,
    onSurface = PineCharcoal,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = MutedSage,
    outline = LightBorderRim,
    outlineVariant = Color(0xFFD5DED8)
)

private val AuraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AuraHabitTheme(
    themeMode: ThemeMode = ThemeMode.OLED_DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.OLED_DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context).copy(background = OledBackground)
            else dynamicLightColorScheme(context)
        }
        isDark -> AuraDarkScheme
        else -> AuraLightScheme
    }

    val extended = if (isDark) DarkExtended else LightExtended

    CompositionLocalProvider(LocalAuraColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AuraTypography,
            shapes = AuraShapes,
            content = content
        )
    }
}

object AuraTheme {
    val colors: AuraExtendedColors
        @Composable get() = LocalAuraColors.current
}
