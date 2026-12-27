package com.ludopeak.game.ui.theme

import androidx.compose.ui.graphics.Color
import com.ludopeak.game.game.PlayerColor

// Deep Navy / Dark Purple + Vibrant Violet + Golden Yellow (Dark Mode Tokens)
val RoyalNavyDark = Color(0xFF0E0C1F)
val RoyalNavy = Color(0xFF181332)
val RoyalNavyElevated = Color(0xFF241C47)
val RoyalNavySurface = Color(0xFF2F255A)
val IvoryText = Color(0xFFF8FAFC)
val MutedSlate = Color(0xFFB5AED6)

// Light Mode Tokens (Soft Lavender-Ivory + Violet + Gold)
val LightBg = Color(0xFFF6F3FF)
val LightSurface = Color(0xFFFFFFFF)
val LightElevated = Color(0xFFEDE8FF)
val LightSurfaceVariant = Color(0xFFE3DCFF)
val LightInk = Color(0xFF1C1538)
val LightMuted = Color(0xFF5D547E)

// Brand Accents: Vibrant Violet (Primary) + Golden Yellow (Secondary)
val VibrantViolet = Color(0xFF8B5CF6)
val VibrantVioletLight = Color(0xFFA78BFA)
val VibrantVioletDark = Color(0xFF6D28D9)
val RoyalGold = Color(0xFFF5B700)
val RoyalGoldBright = Color(0xFFFFD859)
val RoyalGoldDark = Color(0xFFB57F00)

// Board & Utility Tokens
val BoardAlabaster = Color(0xFFFFFDF5)
val BoardGridStroke = Color(0xFFCBD5E1)
val BoardWoodFrame = Color(0xFF3E2723)
val BoardWoodLight = Color(0xFF6D4C41)
val SafeStarGold = Color(0xFFD97706)
val CoinAmber = Color(0xFFFFB703)
val SuccessEmerald = Color(0xFF22C55E)
val DangerCrimson = Color(0xFFEF4444)

// Classic Ludo 4-Color Palette
val LudoRed = Color(0xFFE53935)
val LudoRedLight = Color(0xFFFF7A74)
val LudoRedDark = Color(0xFF9A1B19)
val LudoRedTint = Color(0xFFFEE2E2)

val LudoGreen = Color(0xFF16A34A)
val LudoGreenLight = Color(0xFF5CE08C)
val LudoGreenDark = Color(0xFF0B6830)
val LudoGreenTint = Color(0xFFDCFCE7)

val LudoYellow = Color(0xFFEAB308)
val LudoYellowLight = Color(0xFFFFE566)
val LudoYellowDark = Color(0xFF9E6E00)
val LudoYellowTint = Color(0xFFFEF9C3)

val LudoBlue = Color(0xFF2563EB)
val LudoBlueLight = Color(0xFF6EA8FE)
val LudoBlueDark = Color(0xFF153EA3)
val LudoBlueTint = Color(0xFFDBEAFE)

data class LudoPalette(
    val primary: Color,
    val light: Color,
    val dark: Color,
    val tint: Color,
    val onPrimary: Color,
)

fun PlayerColor.palette(): LudoPalette = when (this) {
    PlayerColor.RED -> LudoPalette(LudoRed, LudoRedLight, LudoRedDark, LudoRedTint, Color.White)
    PlayerColor.GREEN -> LudoPalette(LudoGreen, LudoGreenLight, LudoGreenDark, LudoGreenTint, Color.White)
    PlayerColor.YELLOW -> LudoPalette(LudoYellow, LudoYellowLight, LudoYellowDark, LudoYellowTint, Color(0xFF2B1D00))
    PlayerColor.BLUE -> LudoPalette(LudoBlue, LudoBlueLight, LudoBlueDark, LudoBlueTint, Color.White)
}
