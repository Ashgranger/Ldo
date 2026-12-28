package com.ludopeak.game.data

import com.ludopeak.game.game.MatchSummary
import com.ludopeak.game.game.PlayerColor
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GuestProfile(
    val guestId: String = generateLocalGuestId(),
    val nickname: String = DEFAULT_NICKNAME,
    val avatarId: Int = 0,
    val bio: String = DEFAULT_BIO,
    val accentFrameId: Int = 0,
    val favoriteColor: PlayerColor = PlayerColor.RED,
    val coins: Int = STARTING_COINS,
    val lastDailyClaimDayEpoch: Long = -1L,
    val dailyStreak: Int = 0,
    val totalDailyClaims: Int = 0,
    val unlockedThemes: List<String> = BoardTheme.entries.map { it.name },
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    fun canClaimDailyReward(todayEpochDay: Long): Boolean = lastDailyClaimDayEpoch < todayEpochDay

    fun nextDailyRewardAmount(): Int {
        val nextStreak = (dailyStreak % 7) + 1
        return DAILY_REWARDS[nextStreak - 1]
    }

    companion object {
        const val DEFAULT_NICKNAME = "Guest Player"
        const val DEFAULT_BIO = "Ready to roll a 6!"
        const val STARTING_COINS = 500
        val DAILY_REWARDS = listOf(50, 75, 100, 125, 150, 200, 350)

        fun generateLocalGuestId(): String =
            "LK-" + java.util.UUID.randomUUID().toString().take(8).uppercase()
    }
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class BoardTheme(
    val label: String,
    val subtitle: String,
    val frameColors: List<Long>,
    val borderColors: List<Long>,
) {
    CLASSIC_ROYAL(
        label = "Classic Royal",
        subtitle = "Warm mahogany & gold",
        frameColors = listOf(0xFF4A2E20, 0xFF3E2723, 0xFF2D1B14),
        borderColors = listOf(0xFFFFD859, 0xFFF5B700, 0xFF9E6E00),
    ),
    VIOLET_GALAXY(
        label = "Violet Galaxy",
        subtitle = "Nebula indigo & violet",
        frameColors = listOf(0xFF3B1D6E, 0xFF241247, 0xFF140928),
        borderColors = listOf(0xFFC4B5FD, 0xFF8B5CF6, 0xFF5B21B6),
    ),
    EMERALD_FOREST(
        label = "Emerald Forest",
        subtitle = "Deep jade & amber",
        frameColors = listOf(0xFF134E3A, 0xFF0C3829, 0xFF07241B),
        borderColors = listOf(0xFF6EE7B7, 0xFF10B981, 0xFF047857),
    ),
    GOLDEN_PALACE(
        label = "Golden Palace",
        subtitle = "Champagne bronze & gold",
        frameColors = listOf(0xFF785109, 0xFF593905, 0xFF3B2403),
        borderColors = listOf(0xFFFEF08A, 0xFFF5B700, 0xFFB45309),
    ),
}

enum class AnimationSpeed(val label: String, val stepDelayMs: Long, val diceTickMs: Long, val aiThinkMs: Long) {
    NORMAL("Normal", stepDelayMs = 155L, diceTickMs = 68L, aiThinkMs = 620L),
    FAST("Fast", stepDelayMs = 80L, diceTickMs = 42L, aiThinkMs = 310L),
}

enum class DiceStyle(
    val label: String,
    val bodyColors: List<Long>,
    val pipOverrideColor: Long?,
    val sixPipColor: Long,
    val borderOverrideColor: Long?,
) {
    CLASSIC_IVORY(
        label = "Classic Ivory",
        bodyColors = listOf(0xFFFFFFFF, 0xFFF6F2E9, 0xFFE2DAC7),
        pipOverrideColor = null,
        sixPipColor = 0xFFDC2626,
        borderOverrideColor = null,
    ),
    ROYAL_GOLD(
        label = "Royal Gold",
        bodyColors = listOf(0xFFFFF8D6, 0xFFFDE047, 0xFFD97706),
        pipOverrideColor = 0xFF451A03,
        sixPipColor = 0xFFB91C1C,
        borderOverrideColor = 0xFFFEF08A,
    ),
    MIDNIGHT_ONYX(
        label = "Midnight Onyx",
        bodyColors = listOf(0xFF334155, 0xFF1E293B, 0xFF0F172A),
        pipOverrideColor = 0xFFF8FAFC,
        sixPipColor = 0xFFFBBF24,
        borderOverrideColor = 0xFF94A3B8,
    ),
    CRYSTAL_VIOLET(
        label = "Crystal Violet",
        bodyColors = listOf(0xFFF3E8FF, 0xFFDDD6FE, 0xFFC4B5FD),
        pipOverrideColor = 0xFF4C1D95,
        sixPipColor = 0xFFBE185D,
        borderOverrideColor = 0xFF8B5CF6,
    ),
}

enum class TokenStyle(
    val label: String,
    val subtitle: String,
) {
    ROYAL_JEWEL("Royal Jewel", "Glossy ring & shine"),
    GOLDEN_CROWN("Golden Crown", "Gold bezel & star core"),
    NEON_RING("Neon Halo", "Dark core & glowing rim"),
    CLASSIC_MATTE("Classic Matte", "Traditional solid pawn"),
}

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false,
) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "हिन्दी", "Hindi"),
    SPANISH("es", "Español", "Spanish"),
    PORTUGUESE("pt", "Português", "Portuguese"),
    ARABIC("ar", "العربية", "Arabic", isRtl = true),
    FRENCH("fr", "Français", "French"),
    INDONESIAN("id", "Bahasa Indonesia", "Indonesian"),
    GERMAN("de", "Deutsch", "German"),
    RUSSIAN("ru", "Русский", "Russian"),
    BENGALI("bn", "বাংলা", "Bengali"),
}

@JsonClass(generateAdapter = true)
data class GameSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val boardTheme: BoardTheme = BoardTheme.CLASSIC_ROYAL,
    val diceStyle: DiceStyle = DiceStyle.CLASSIC_IVORY,
    val tokenStyle: TokenStyle = TokenStyle.ROYAL_JEWEL,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val defaultGameMode: com.ludopeak.game.game.GameMode = com.ludopeak.game.game.GameMode.COMPUTER,
    val defaultAiDifficulty: com.ludopeak.game.game.AiDifficulty = com.ludopeak.game.game.AiDifficulty.MEDIUM,
    val masterVolume: Float = 1.0f,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val musicVolume: Float = 0.35f,
    val sfxVolume: Float = 0.85f,
    val vibrationEnabled: Boolean = true,
    val diceAnimationEnabled: Boolean = true,
    val tokenAnimationEnabled: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val highlightValidMoves: Boolean = true,
    val confirmRestart: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class PlayerStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val gamesLost: Int = 0,
    val tokensCaptured: Int = 0,
    val tokensFinished: Int = 0,
    val sixesRolled: Int = 0,
    val aiWinsEasy: Int = 0,
    val aiWinsMedium: Int = 0,
    val aiWinsHard: Int = 0,
    val localGamesPlayed: Int = 0,
    val computerGamesPlayed: Int = 0,
    val quickPlayGamesPlayed: Int = 0,
    val flawlessWins: Int = 0,
    val fourTokenFinishes: Int = 0,
    val multiAiWins: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val totalCoinsEarned: Int = 0,
    val bonusXp: Int = 0,
    val unlockedAchievementIds: List<String> = emptyList(),
    val recentMatches: List<MatchSummary> = emptyList(),
    val processedMatchIds: List<String> = emptyList(),
) {
    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else ((gamesWon * 100f) / gamesPlayed).toInt()

    val favoriteGameMode: String
        get() {
            if (gamesPlayed == 0 && recentMatches.isEmpty()) return "None yet"
            val counts = mapOf(
                com.ludopeak.game.game.GameMode.COMPUTER.label to computerGamesPlayed,
                com.ludopeak.game.game.GameMode.LOCAL.label to localGamesPlayed,
                com.ludopeak.game.game.GameMode.QUICK_PLAY.label to quickPlayGamesPlayed,
            )
            val top = counts.maxByOrNull { it.value }
            if (top != null && top.value > 0) return top.key
            return recentMatches.groupingBy { it.mode.label }
                .eachCount()
                .maxByOrNull { it.value }?.key ?: "Computer Mode"
        }

    /** Total XP derived cleanly from real gameplay milestones plus achievement XP bonuses. */
    val totalXp: Int
        get() = (gamesPlayed * 45) +
            (gamesWon * 110) +
            (tokensCaptured * 25) +
            (tokensFinished * 20) +
            (sixesRolled * 6) +
            bonusXp

    val xpPerLevel: Int get() = 250
    val level: Int get() = 1 + (totalXp / xpPerLevel)
    val levelXpProgress: Int get() = totalXp % xpPerLevel
    val levelProgressFraction: Float get() = levelXpProgress.toFloat() / xpPerLevel.toFloat()
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val rewardXp: Int = 50,
    val target: Int,
    val progressProvider: (PlayerStats, GuestProfile) -> Int,
)

object AchievementsCatalog {
    val ALL: List<AchievementDef> = listOf(
        AchievementDef(
            id = "first_crown",
            title = "First Victory",
            description = "Win your very first Ludo match",
            rewardCoins = 100,
            rewardXp = 75,
            target = 1,
            progressProvider = { stats, _ -> stats.gamesWon },
        ),
        AchievementDef(
            id = "first_capture",
            title = "First Capture",
            description = "Capture an opponent token for the first time",
            rewardCoins = 60,
            rewardXp = 40,
            target = 1,
            progressProvider = { stats, _ -> stats.tokensCaptured },
        ),
        AchievementDef(
            id = "finish_all_four",
            title = "Full House",
            description = "Bring all 4 of your tokens safely home in a match",
            rewardCoins = 120,
            rewardXp = 80,
            target = 1,
            progressProvider = { stats, _ -> stats.fourTokenFinishes },
        ),
        AchievementDef(
            id = "capture_rookie",
            title = "Royal Knight",
            description = "Capture 5 opponent tokens",
            rewardCoins = 120,
            rewardXp = 70,
            target = 5,
            progressProvider = { stats, _ -> stats.tokensCaptured },
        ),
        AchievementDef(
            id = "capture_master",
            title = "Capture Master",
            description = "Capture 20 opponent tokens",
            rewardCoins = 250,
            rewardXp = 140,
            target = 20,
            progressProvider = { stats, _ -> stats.tokensCaptured },
        ),
        AchievementDef(
            id = "lucky_sixes",
            title = "Six Machine",
            description = "Roll 15 sixes across your games",
            rewardCoins = 100,
            rewardXp = 60,
            target = 15,
            progressProvider = { stats, _ -> stats.sixesRolled },
        ),
        AchievementDef(
            id = "home_run",
            title = "Home Runner",
            description = "Bring 12 tokens safely home",
            rewardCoins = 150,
            rewardXp = 90,
            target = 12,
            progressProvider = { stats, _ -> stats.tokensFinished },
        ),
        AchievementDef(
            id = "win_5",
            title = "Rising Monarch",
            description = "Win 5 matches against computer opponents",
            rewardCoins = 200,
            rewardXp = 120,
            target = 5,
            progressProvider = { stats, _ -> stats.gamesWon },
        ),
        AchievementDef(
            id = "win_10",
            title = "Kingdom Champion",
            description = "Win 10 matches against computer opponents",
            rewardCoins = 350,
            rewardXp = 200,
            target = 10,
            progressProvider = { stats, _ -> stats.gamesWon },
        ),
        AchievementDef(
            id = "play_25",
            title = "Royal Veteran",
            description = "Complete 25 Ludo matches",
            rewardCoins = 300,
            rewardXp = 180,
            target = 25,
            progressProvider = { stats, _ -> stats.gamesPlayed },
        ),
        AchievementDef(
            id = "flawless_win",
            title = "Untouchable",
            description = "Win a match without losing a single token",
            rewardCoins = 250,
            rewardXp = 150,
            target = 1,
            progressProvider = { stats, _ -> stats.flawlessWins },
        ),
        AchievementDef(
            id = "beat_multi_ai",
            title = "Multi-Bot Slayer",
            description = "Defeat 2 or more computer opponents in one match",
            rewardCoins = 200,
            rewardXp = 120,
            target = 1,
            progressProvider = { stats, _ -> stats.multiAiWins },
        ),
        AchievementDef(
            id = "strategist",
            title = "Grand Strategist",
            description = "Defeat a Hard AI opponent",
            rewardCoins = 250,
            rewardXp = 150,
            target = 1,
            progressProvider = { stats, _ -> stats.aiWinsHard },
        ),
        AchievementDef(
            id = "win_streak",
            title = "Royal Streak",
            description = "Win 3 matches in a row",
            rewardCoins = 200,
            rewardXp = 120,
            target = 3,
            progressProvider = { stats, _ -> stats.bestWinStreak },
        ),
        AchievementDef(
            id = "party_host",
            title = "Social Champion",
            description = "Play 3 Local Multiplayer matches",
            rewardCoins = 150,
            rewardXp = 80,
            target = 3,
            progressProvider = { stats, _ -> stats.localGamesPlayed },
        ),
        AchievementDef(
            id = "daily_visitor",
            title = "Loyal Subject",
            description = "Claim 3 Daily Free Rewards",
            rewardCoins = 120,
            rewardXp = 60,
            target = 3,
            progressProvider = { _, profile -> profile.totalDailyClaims },
        ),
    )
}
