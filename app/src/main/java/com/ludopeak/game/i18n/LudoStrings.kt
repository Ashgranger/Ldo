package com.ludopeak.game.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.ludopeak.game.data.AnimationSpeed
import com.ludopeak.game.data.AppLanguage
import com.ludopeak.game.data.ThemeMode
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameMode

data class LudoStrings(
    // Navigation
    val navHome: String = "Home",
    val navPlay: String = "Play",
    val navRewards: String = "Rewards",
    val navStats: String = "Stats",
    val navProfile: String = "Profile",

    // Splash & Home
    val loadingKingdom: String = "Loading the Kingdom...",
    val heroHeadline: String = "Roll the Dice.\nClaim the Crown.",
    val heroSubtitle: String = "Classic Ludo vs AI bots or with friends on one screen.",
    val playNow: String = "PLAY NOW",
    val resumeSavedMatch: String = "Resume Saved Match",
    val resumeBadge: String = "RESUME",
    val gameModes: String = "Game Modes",
    val computerBattle: String = "Computer Battle",
    val smartAiBots: String = "Smart AI Bots",
    val passAndPlay: String = "Pass & Play",
    val localPlayers2To4: String = "2–4 Local Players",
    val quickPlay: String = "Quick Play",
    val instant1v1: String = "Instant 1v1 Match",
    val onlinePlay: String = "Online Play",
    val comingSoon: String = "Coming Soon",
    val soonBadge: String = "SOON",
    val howToPlay: String = "How to Play",
    val rulesSubtitle: String = "Rules, safe stars & capture bonuses",

    // Mode Select & Setup Lobby
    val chooseGameMode: String = "Choose Game Mode",
    val computerMode: String = "Computer Mode",
    val localMultiplayer: String = "Local Multiplayer",
    val playWithFriends: String = "Play with Friends",
    val gameLobby: String = "Game Lobby",
    val vsComputer: String = "vs Computer",
    val vsAiBadge: String = "VS AI",
    val gameModeHeading: String = "Game Mode",
    val numberOfPlayers: String = "Number of Players",
    val playersSuffix: String = "Players",
    val allAiDifficulty: String = "All AI Difficulty",
    val easy: String = "Easy",
    val medium: String = "Medium",
    val hard: String = "Hard",
    val startGame: String = "START GAME",
    val coinsWord: String = "coins",

    // Board & Pause Menu
    val turnPrefix: String = "Turn",
    val finished: String = "Finished",
    val turnSuffix: String = "'s turn",
    val offline: String = "Offline",
    val gamePaused: String = "Game Paused",
    val pauseSubtitle: String = "Resume, save & exit, or exit match",
    val soundFx: String = "Sound FX",
    val music: String = "Music",
    val vibration: String = "Vibration",
    val volumeSliders: String = "Volume Sliders",
    val resumeGame: String = "Resume Game",
    val rules: String = "Rules",
    val restart: String = "Restart",
    val saveMatchAndExit: String = "Save Match & Exit",
    val exitMatch: String = "Exit Match",

    // Result Screen
    val victoryTitle: String = "VICTORY!",
    val defeatTitle: String = "DEFEAT",
    val matchCompleteTitle: String = "MATCH COMPLETE!",
    val winnerLabel: String = "Winner",
    val turnsWord: String = "turns",
    val levelUp: String = "LEVEL UP!",
    val levelWord: String = "Level",
    val playAgain: String = "Play Again",
    val finalStandings: String = "Final Standings",
    val achievementUnlocked: String = "Achievement Unlocked!",

    // Rules Screen
    val gameRules: String = "Game Rules",
    val backToGame: String = "Back to Game",
    val ruleObjective: String = "Objective",
    val ruleLeavingHome: String = "Leaving Home",
    val ruleThreeSixes: String = "Three Sixes Rule",
    val ruleCapturing: String = "Capturing Opponents",
    val ruleSafeSquares: String = "Safe Squares & Stars",
    val ruleExactFinish: String = "Exact Finish Required",
    val ruleFairPlay: String = "Fair Play & Auto-Skip",

    // Settings Screen
    val settings: String = "Settings",
    val language: String = "Language",
    val chooseLanguage: String = "Choose Language",
    val languageSubtitle: String = "Select your preferred app language",
    val chipAudio: String = "Audio",
    val chipGameplay: String = "Gameplay",
    val chipVisuals: String = "Visuals",
    val chipData: String = "Data & Privacy",
    val audioSettings: String = "Audio Settings",
    val masterVolume: String = "Master Volume",
    val musicVolume: String = "Music Volume",
    val effectsVolume: String = "Effects Volume",
    val backgroundMusic: String = "Background Music",
    val soundEffects: String = "Sound Effects",
    val hapticVibration: String = "Haptic Vibration",
    val gameplaySettings: String = "Gameplay Settings",
    val defaultGameMode: String = "Default Game Mode",
    val defaultAiDifficulty: String = "Default AI Difficulty",
    val diceAnimations: String = "Dice Animations",
    val tokenAnimations: String = "Token Animations",
    val animationSpeed: String = "Animation Speed",
    val speedNormal: String = "Normal",
    val speedFast: String = "Fast",
    val gameplayHints: String = "Gameplay Hints",
    val confirmBeforeRestart: String = "Confirm Before Restart",
    val visualSettings: String = "Visual Settings",
    val appearance: String = "Appearance",
    val themeDark: String = "Dark",
    val themeLight: String = "Light",
    val themeSystem: String = "System",
    val boardTheme: String = "Board Theme",
    val diceStyle: String = "Dice Style",
    val tokenStyle: String = "Token Style",
    val resetStatsHistory: String = "Reset Statistics & History",
    val resetAllProgress: String = "Reset All Progress",
    val returnToHome: String = "Return to Home",
    val quickAvatar: String = "Quick Avatar",

    // Common & Dialogs
    val cancel: String = "Cancel",
    val close: String = "Close",
    val gotIt: String = "Got It",
    val saveProfile: String = "Save Profile",
    val dailyFreeReward: String = "Daily Free Reward",
    val restartMatchTitle: String = "Restart Match?",
    val resetStatsTitle: String = "Reset Statistics?",
    val resetAllTitle: String = "Reset All Progress?",
)

val EnglishStrings = LudoStrings()

val LocalLudoStrings = staticCompositionLocalOf { EnglishStrings }

fun stringsFor(language: AppLanguage): LudoStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.HINDI -> HindiStrings
    AppLanguage.SPANISH -> SpanishStrings
    AppLanguage.PORTUGUESE -> PortugueseStrings
    AppLanguage.ARABIC -> ArabicStrings
    AppLanguage.FRENCH -> FrenchStrings
    AppLanguage.INDONESIAN -> IndonesianStrings
    AppLanguage.GERMAN -> GermanStrings
    AppLanguage.RUSSIAN -> RussianStrings
    AppLanguage.BENGALI -> BengaliStrings
}

@Composable
fun tr(): LudoStrings = LocalLudoStrings.current

@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val strings = stringsFor(language)
    val direction = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalLudoStrings provides strings,
        LocalLayoutDirection provides direction,
        content = content,
    )
}

fun themeModeLabel(mode: ThemeMode, s: LudoStrings): String = when (mode) {
    ThemeMode.DARK -> s.themeDark
    ThemeMode.LIGHT -> s.themeLight
    ThemeMode.SYSTEM -> s.themeSystem
}

fun animationSpeedLabel(speed: AnimationSpeed, s: LudoStrings): String = when (speed) {
    AnimationSpeed.NORMAL -> s.speedNormal
    AnimationSpeed.FAST -> s.speedFast
}

fun difficultyLabel(diff: AiDifficulty, s: LudoStrings): String = when (diff) {
    AiDifficulty.EASY -> s.easy
    AiDifficulty.MEDIUM -> s.medium
    AiDifficulty.HARD -> s.hard
}

fun gameModeLabel(mode: GameMode, s: LudoStrings): String = when (mode) {
    GameMode.COMPUTER -> s.computerMode
    GameMode.LOCAL -> s.localMultiplayer
    GameMode.QUICK_PLAY -> s.quickPlay
}
