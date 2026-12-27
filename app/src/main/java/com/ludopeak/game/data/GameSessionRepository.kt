package com.ludopeak.game.data

import android.content.Context
import android.content.SharedPreferences
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.LudoConstants
import com.ludopeak.game.game.LudoEngine
import com.ludopeak.game.game.MatchStatus
import com.ludopeak.game.game.TurnPhase
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Abstraction for guest profile, settings, statistics, and saved match state.
 * Stage 2 online multiplayer, cloud profiles, and private rooms can swap/extend this cleanly.
 */
interface GameSessionRepository {
    fun loadProfile(): GuestProfile
    fun saveProfile(profile: GuestProfile)

    fun loadSettings(): GameSettings
    fun saveSettings(settings: GameSettings)

    fun loadStats(): PlayerStats
    fun saveStats(stats: PlayerStats)
    fun resetStats(): PlayerStats

    fun loadSavedGame(): GameState?
    fun loadSavedGameWithRecovery(): Pair<GameState?, Boolean> = loadSavedGame() to false
    fun saveGame(state: GameState)
    fun clearSavedGame()

    /** Resets guest profile, stats, coins, XP, achievements, and saved game locally. */
    fun resetAllProgress(): Pair<GuestProfile, PlayerStats>
}

class LocalGuestRepository(context: Context) : GameSessionRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val profileAdapter = moshi.adapter(GuestProfile::class.java)
    private val settingsAdapter = moshi.adapter(GameSettings::class.java)
    private val statsAdapter = moshi.adapter(PlayerStats::class.java)
    private val gameStateAdapter = moshi.adapter(GameState::class.java)

    override fun loadProfile(): GuestProfile {
        val raw = prefs.getString(KEY_PROFILE, null)
        val parsed = raw?.let { runCatching { profileAdapter.fromJson(it) }.getOrNull() }
        if (parsed != null) {
            val sanitized = sanitizeProfile(parsed)
            if (sanitized != parsed) saveProfile(sanitized)
            return sanitized
        }
        // Automatically create and persist a stable local guest profile on first launch or after corruption.
        val fresh = GuestProfile()
        saveProfile(fresh)
        return fresh
    }

    override fun saveProfile(profile: GuestProfile) {
        val sanitized = sanitizeProfile(profile)
        prefs.edit().putString(KEY_PROFILE, profileAdapter.toJson(sanitized)).commit()
    }

    override fun loadSettings(): GameSettings {
        val raw = prefs.getString(KEY_SETTINGS, null)
        val parsed = raw?.let { runCatching { settingsAdapter.fromJson(it) }.getOrNull() }
        if (parsed != null) {
            var sanitized = sanitizeSettings(parsed)
            if (!prefs.getBoolean(KEY_MUSIC_DEFAULT_OFF_MIGRATED, false)) {
                sanitized = sanitized.copy(musicEnabled = false)
                prefs.edit().putBoolean(KEY_MUSIC_DEFAULT_OFF_MIGRATED, true).commit()
                saveSettings(sanitized)
            } else if (sanitized != parsed) {
                saveSettings(sanitized)
            }
            return sanitized
        }
        val fresh = GameSettings()
        prefs.edit().putBoolean(KEY_MUSIC_DEFAULT_OFF_MIGRATED, true).commit()
        saveSettings(fresh)
        return fresh
    }

    override fun saveSettings(settings: GameSettings) {
        val sanitized = sanitizeSettings(settings)
        prefs.edit()
            .putString(KEY_SETTINGS, settingsAdapter.toJson(sanitized))
            .putBoolean(KEY_MUSIC_DEFAULT_OFF_MIGRATED, true)
            .commit()
    }

    override fun loadStats(): PlayerStats {
        val raw = prefs.getString(KEY_STATS, null)
        val parsed = raw?.let { runCatching { statsAdapter.fromJson(it) }.getOrNull() }
        if (parsed != null) {
            val sanitized = sanitizeStats(parsed)
            if (sanitized != parsed) saveStats(sanitized)
            return sanitized
        }
        val fresh = PlayerStats()
        saveStats(fresh)
        return fresh
    }

    override fun saveStats(stats: PlayerStats) {
        val sanitized = sanitizeStats(stats)
        prefs.edit().putString(KEY_STATS, statsAdapter.toJson(sanitized)).commit()
    }

    override fun resetStats(): PlayerStats {
        val fresh = PlayerStats()
        saveStats(fresh)
        return fresh
    }

    override fun loadSavedGame(): GameState? = loadSavedGameWithRecovery().first

    override fun loadSavedGameWithRecovery(): Pair<GameState?, Boolean> {
        val raw = prefs.getString(KEY_SAVED_GAME, null) ?: return null to false
        val parsed = runCatching { gameStateAdapter.fromJson(raw) }.getOrNull()
        if (parsed == null || !isRecoverableGameState(parsed)) {
            // Gracefully discard corrupt, finished, or inconsistent saved matches without awarding win rewards.
            clearSavedGame()
            return null to true
        }
        return parsed to false
    }

    override fun saveGame(state: GameState) {
        if (!isRecoverableGameState(state)) {
            clearSavedGame()
            return
        }
        prefs.edit().putString(KEY_SAVED_GAME, gameStateAdapter.toJson(state)).commit()
    }

    override fun clearSavedGame() {
        prefs.edit().remove(KEY_SAVED_GAME).commit()
    }

    override fun resetAllProgress(): Pair<GuestProfile, PlayerStats> {
        val freshProfile = GuestProfile()
        val freshStats = PlayerStats()
        prefs.edit()
            .remove(KEY_SAVED_GAME)
            .putString(KEY_PROFILE, profileAdapter.toJson(freshProfile))
            .putString(KEY_STATS, statsAdapter.toJson(freshStats))
            .commit()
        return freshProfile to freshStats
    }

    private fun sanitizeProfile(p: GuestProfile): GuestProfile {
        val validThemes = BoardTheme.entries.map { it.name }.toSet()
        val mergedThemes = (p.unlockedThemes.filter { it in validThemes } + BoardTheme.entries.map { it.name }).distinct()
        return p.copy(
            guestId = p.guestId.ifBlank { GuestProfile.generateLocalGuestId() },
            nickname = p.nickname.trim().take(18).ifBlank { GuestProfile.DEFAULT_NICKNAME },
            avatarId = p.avatarId.coerceIn(0, 11),
            bio = p.bio.trim().take(48).ifBlank { GuestProfile.DEFAULT_BIO },
            accentFrameId = p.accentFrameId.coerceIn(0, 5),
            coins = p.coins.coerceAtLeast(0),
            dailyStreak = p.dailyStreak.coerceAtLeast(0),
            totalDailyClaims = p.totalDailyClaims.coerceAtLeast(0),
            unlockedThemes = mergedThemes,
        )
    }

    private fun sanitizeSettings(s: GameSettings): GameSettings = s.copy(
        masterVolume = s.masterVolume.coerceIn(0f, 1f),
        musicVolume = s.musicVolume.coerceIn(0f, 1f),
        sfxVolume = s.sfxVolume.coerceIn(0f, 1f),
    )

    private fun sanitizeStats(st: PlayerStats): PlayerStats = st.copy(
        gamesPlayed = st.gamesPlayed.coerceAtLeast(0),
        gamesWon = st.gamesWon.coerceAtLeast(0),
        gamesLost = st.gamesLost.coerceAtLeast(0),
        tokensCaptured = st.tokensCaptured.coerceAtLeast(0),
        tokensFinished = st.tokensFinished.coerceAtLeast(0),
        sixesRolled = st.sixesRolled.coerceAtLeast(0),
        aiWinsEasy = st.aiWinsEasy.coerceAtLeast(0),
        aiWinsMedium = st.aiWinsMedium.coerceAtLeast(0),
        aiWinsHard = st.aiWinsHard.coerceAtLeast(0),
        localGamesPlayed = st.localGamesPlayed.coerceAtLeast(0),
        computerGamesPlayed = st.computerGamesPlayed.coerceAtLeast(0),
        quickPlayGamesPlayed = st.quickPlayGamesPlayed.coerceAtLeast(0),
        flawlessWins = st.flawlessWins.coerceAtLeast(0),
        fourTokenFinishes = st.fourTokenFinishes.coerceAtLeast(0),
        multiAiWins = st.multiAiWins.coerceAtLeast(0),
        currentWinStreak = st.currentWinStreak.coerceAtLeast(0),
        bestWinStreak = maxOf(st.bestWinStreak.coerceAtLeast(0), st.currentWinStreak.coerceAtLeast(0)),
        totalCoinsEarned = st.totalCoinsEarned.coerceAtLeast(0),
        bonusXp = st.bonusXp.coerceAtLeast(0),
        unlockedAchievementIds = st.unlockedAchievementIds.distinct(),
        recentMatches = st.recentMatches.distinctBy { it.matchId }.take(50),
        processedMatchIds = st.processedMatchIds.distinct().takeLast(200),
    )

    companion object {
        const val PREFS_NAME = "ludo_kingdom_local_prefs"
        const val KEY_PROFILE = "guest_profile_json"
        const val KEY_SETTINGS = "settings_json"
        const val KEY_STATS = "player_stats_json"
        const val KEY_SAVED_GAME = "saved_game_json"
        const val KEY_MUSIC_DEFAULT_OFF_MIGRATED = "music_default_off_migrated_v1"

        /**
         * Verifies that a persisted match snapshot is structurally valid, active,
         * and safe to resume without corrupting gameplay or inventing illegal moves.
         */
        fun isRecoverableGameState(state: GameState): Boolean {
            if (state.gameId.isBlank()) return false
            if (state.isGameOver || state.phase == TurnPhase.GAME_OVER || state.matchStatus == MatchStatus.FINISHED) return false
            if (state.players.size !in 2..4) return false
            if (state.players.map { it.color }.toSet().size != state.players.size) return false
            if (state.currentPlayerIndex !in state.players.indices) return false
            if (state.turnNumber < 1) return false

            for (player in state.players) {
                if (player.tokens.size != LudoConstants.TOKENS_PER_PLAYER) return false
                val tokenIds = player.tokens.map { it.id }.toSet()
                if (tokenIds != setOf(0, 1, 2, 3)) return false
                if (player.tokens.any { it.progress < -1 || it.progress > LudoConstants.FINISH_PROGRESS }) return false
            }

            // Validate dice & legal move consistency for WAIT_FOR_MOVE phase
            val active = state.players[state.currentPlayerIndex]
            if (state.phase == TurnPhase.WAIT_FOR_MOVE) {
                val dice = state.lastDiceValue ?: return false
                if (dice !in 1..6) return false
                val engineLegal = LudoEngine.getValidMoves(active, dice).toSet()
                if (state.validMoveTokenIds.isEmpty()) return false
                if (state.validMoveTokenIds.any { it !in engineLegal }) return false
            }
            if (state.lastDiceValue != null && state.lastDiceValue !in 1..6) return false

            return true
        }
    }
}
