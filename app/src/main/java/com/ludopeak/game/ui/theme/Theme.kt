package com.ludopeak.game.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ludopeak.game.data.ThemeMode

private val LudoDarkColorScheme = darkColorScheme(
    primary = VibrantViolet,
    onPrimary = Color.White,
    primaryContainer = VibrantVioletDark,
    onPrimaryContainer = IvoryText,
    secondary = RoyalGold,
    onSecondary = Color(0xFF281A00),
    secondaryContainer = RoyalNavySurface,
    onSecondaryContainer = RoyalGoldBright,
    tertiary = LudoBlue,
    onTertiary = Color.White,
    background = RoyalNavyDark,
    onBackground = IvoryText,
    surface = RoyalNavy,
    onSurface = IvoryText,
    surfaceVariant = RoyalNavyElevated,
    onSurfaceVariant = MutedSlate,
    outline = VibrantVioletLight.copy(alpha = 0.34f),
    outlineVariant = RoyalNavySurface,
    error = DangerCrimson,
    onError = Color.White,
)

private val LudoLightColorScheme = lightColorScheme(
    primary = VibrantVioletDark,
    onPrimary = Color.White,
    primaryContainer = LightElevated,
    onPrimaryContainer = LightInk,
    secondary = Color(0xFFD99B00),
    onSecondary = Color(0xFF281A00),
    secondaryContainer = Color(0xFFFFF3C4),
    onSecondaryContainer = Color(0xFF452E00),
    tertiary = LudoBlue,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightElevated,
    onSurfaceVariant = LightMuted,
    outline = VibrantVioletDark.copy(alpha = 0.25f),
    outlineVariant = LightSurfaceVariant,
    error = DangerCrimson,
    onError = Color.White,
)

private val LudoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

val LocalIsDarkTheme = staticCompositionLocalOf { true }

@Composable
fun LudoKingdomTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val scheme = if (isDark) LudoDarkColorScheme else LudoLightColorScheme

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = scheme,
            typography = LudoTypography,
            shapes = LudoShapes,
            content = content,
        )
    }
}
