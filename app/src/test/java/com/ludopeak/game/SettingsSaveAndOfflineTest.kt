package com.ludopeak.game

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.data.AnimationSpeed
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.data.DiceStyle
import com.ludopeak.game.data.GameSettings
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.data.LocalGuestRepository
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.data.ThemeMode
import com.ludopeak.game.data.TokenStyle
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameConfig
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.LudoEngine
import com.ludopeak.game.game.MatchStatus
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.game.TokenState
import com.ludopeak.game.game.TurnPhase
import com.ludopeak.game.ui.LudoScreen
import com.ludopeak.game.ui.LudoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsSaveAndOfflineTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences(LocalGuestRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun allSettings_persistAcrossColdRestart() {
        val vm = LudoViewModel(app)
        vm.setThemeMode(ThemeMode.LIGHT)
        vm.setBoardTheme(BoardTheme.VIOLET_GALAXY)
        vm.setDiceStyle(DiceStyle.MIDNIGHT_ONYX)
        vm.setTokenStyle(TokenStyle.GOLDEN_CROWN)
        vm.setDefaultGameMode(GameMode.LOCAL)
        vm.setDefaultAiDifficulty(AiDifficulty.HARD)
        vm.setMasterVolume(0.6f)
        vm.setMusicVolume(0.5f)
        vm.setSfxVolume(0.7f)
        vm.toggleMusic() // false
        vm.toggleSound() // false
        vm.toggleVibration() // false
        vm.toggleDiceAnimation() // false
        vm.toggleTokenAnimation() // false
        vm.setAnimationSpeed(AnimationSpeed.FAST)
        vm.toggleHighlightValidMoves() // false
        vm.toggleConfirmRestart() // false

        // Cold restart with a brand new ViewModel instance
        val reloaded = LudoViewModel(app)
        val s = reloaded.uiState.value.settings
        assertEquals(ThemeMode.LIGHT, s.themeMode)
        assertEquals(BoardTheme.VIOLET_GALAXY, s.boardTheme)
        assertEquals(DiceStyle.MIDNIGHT_ONYX, s.diceStyle)
        assertEquals(TokenStyle.GOLDEN_CROWN, s.tokenStyle)
        assertEquals(GameMode.LOCAL, s.defaultGameMode)
        assertEquals(AiDifficulty.HARD, s.defaultAiDifficulty)
        assertEquals(0.6f, s.masterVolume, 0.001f)
        assertEquals(0.5f, s.musicVolume, 0.001f)
        assertEquals(0.7f, s.sfxVolume, 0.001f)
        assertFalse(s.musicEnabled)
        assertFalse(s.soundEnabled)
        assertFalse(s.vibrationEnabled)
        assertFalse(s.diceAnimationEnabled)
        assertFalse(s.tokenAnimationEnabled)
        assertEquals(AnimationSpeed.FAST, s.animationSpeed)
        assertFalse(s.highlightValidMoves)
        assertFalse(s.confirmRestart)

        // Default game mode & difficulty should initialize the lobby draft on reload
        assertEquals(GameMode.LOCAL, reloaded.uiState.value.setupDraft.mode)
        assertEquals(AiDifficulty.HARD, reloaded.uiState.value.setupDraft.aiDifficulty)
    }

    @Test
    fun masterVolume_scalesAndMutesMusicAndSfx() {
        val vm = LudoViewModel(app)
        vm.setMusicVolume(0.5f)
        vm.setSfxVolume(0.8f)
        vm.setMasterVolume(0.5f)

        assertEquals(0.25f, vm.soundManager.effectiveMusicVolume(), 0.001f)
        assertEquals(0.40f, vm.soundManager.effectiveSfxVolume(), 0.001f)

        vm.setMasterVolume(0f)
        assertEquals(0f, vm.soundManager.effectiveMusicVolume(), 0.001f)
        assertEquals(0f, vm.soundManager.effectiveSfxVolume(), 0.001f)
    }

    @Test
    fun defaultAiDifficulty_appliesToQuickPlay() {
        val vm = LudoViewModel(app)
        vm.setDefaultAiDifficulty(AiDifficulty.HARD)
        vm.startQuickPlay()

        val game = vm.uiState.value.gameState
        assertNotNull(game)
        val aiPlayers = game!!.players.filter { it.isAi }
        assertTrue(aiPlayers.isNotEmpty())
        assertTrue(aiPlayers.all { it.aiDifficulty == AiDifficulty.HARD })
    }

    @Test
    fun profileNicknameAndAvatar_persistAndUpdateLobbyDraft() {
        val vm = LudoViewModel(app)
        vm.updateProfile("RoyalTester", 9)

        val reloaded = LudoViewModel(app)
        assertEquals("RoyalTester", reloaded.uiState.value.profile.nickname)
        assertEquals(9, reloaded.uiState.value.profile.avatarId)
        assertEquals("RoyalTester", reloaded.uiState.value.setupDraft.players.first().name)
        assertEquals(9, reloaded.uiState.value.setupDraft.players.first().avatarId)
    }

    @Test
    fun offlineMode_doesNotInterruptGameplayAndSavesRewardsLocally() {
        val vm = LudoViewModel(app)
        val startCoins = vm.uiState.value.profile.coins
        vm.setNetworkOnlineForTest(false)
        assertFalse(vm.uiState.value.isOnline)

        val base = LudoEngine.createNewGame(
            GameConfig(
                mode = GameMode.COMPUTER,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "OfflineHero", avatarId = 1, isAi = false),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Bot", avatarId = 2, isAi = true, aiDifficulty = AiDifficulty.EASY),
                ),
            ),
        )
        val finished = base.copy(
            players = base.players.mapIndexed { idx, p ->
                p.copy(
                    tokens = List(4) { t -> TokenState(t, if (idx == 0) 56 else 10) },
                    captures = if (idx == 0) 2 else 0,
                    sixesRolled = if (idx == 0) 3 else 1,
                    finishRank = if (idx == 0) 1 else 2,
                )
            },
            phase = TurnPhase.GAME_OVER,
            matchStatus = MatchStatus.FINISHED,
            winnerIndex = 0,
            rankingOrder = listOf(0, 1),
            turnNumber = 18,
            startedAtMillis = System.currentTimeMillis() - 60_000L,
        )

        vm.recordCompletedMatch(finished)
        assertFalse(vm.uiState.value.isOnline)
        assertTrue(vm.uiState.value.profile.coins > startCoins)
        assertEquals(1, vm.uiState.value.stats.gamesWon)

        // Switching back online preserves all local rewards
        vm.setNetworkOnlineForTest(true)
        assertTrue(vm.uiState.value.isOnline)

        val reloaded = LudoViewModel(app)
        assertEquals(1, reloaded.uiState.value.stats.gamesWon)
        assertTrue(reloaded.uiState.value.profile.coins > startCoins)
    }

    @Test
    fun appBackgrounded_savesActiveMatchAndResumesAccuratelyOnRestart() {
        val repo = LocalGuestRepository(app)
        val vm = LudoViewModel(app)
        val activeBase = LudoEngine.createNewGame(
            GameConfig(
                mode = GameMode.COMPUTER,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Alice", avatarId = 3, isAi = false),
                    PlayerSetupConfig(PlayerColor.BLUE, "Titan", avatarId = 4, isAi = true, aiDifficulty = AiDifficulty.HARD),
                ),
            ),
        )
        val midMatch = activeBase.copy(
            currentPlayerIndex = 0,
            turnNumber = 7,
            lastDiceValue = 6,
            phase = TurnPhase.WAIT_FOR_MOVE,
            validMoveTokenIds = listOf(0, 1, 2, 3),
            players = activeBase.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tokens = listOf(TokenState(0, -1), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)))
                else p
            },
        )
        repo.saveGame(midMatch)

        val vmWithActive = LudoViewModel(app)
        assertNotNull(vmWithActive.uiState.value.savedGame)
        vmWithActive.resumeSavedGame()
        assertEquals(LudoScreen.BOARD, vmWithActive.uiState.value.currentScreen)

        // Simulate app backgrounding mid-turn
        vmWithActive.onAppBackgrounded()

        val restarted = LudoViewModel(app)
        val recovered = restarted.uiState.value.savedGame
        assertNotNull(recovered)
        assertEquals(midMatch.gameId, recovered!!.gameId)
        assertEquals(7, recovered.turnNumber)
        assertEquals(6, recovered.lastDiceValue)
        assertEquals(TurnPhase.WAIT_FOR_MOVE, recovered.phase)
        assertEquals(listOf(0, 1, 2, 3), recovered.validMoveTokenIds)
        assertEquals(AiDifficulty.HARD, recovered.players[1].aiDifficulty)
    }

    @Test
    fun corruptedOrInvalidSavedStates_areDiscardedWithoutWinRewards() {
        val prefs = app.getSharedPreferences(LocalGuestRepository.PREFS_NAME, Context.MODE_PRIVATE)
        val repo = LocalGuestRepository(app)

        // 1. Corrupt JSON
        prefs.edit().putString(LocalGuestRepository.KEY_SAVED_GAME, "{not-valid-json").commit()
        val (corruptLoaded, corruptDiscarded) = repo.loadSavedGameWithRecovery()
        assertNull(corruptLoaded)
        assertTrue(corruptDiscarded)
        assertEquals(0, repo.loadStats().gamesWon)

        val validBase = LudoEngine.createNewGame(
            GameConfig(
                mode = GameMode.COMPUTER,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "P1", isAi = false),
                    PlayerSetupConfig(PlayerColor.GREEN, "P2", isAi = true),
                ),
            ),
        )

        // 2. Finished match should never be recoverable
        val finished = validBase.copy(phase = TurnPhase.GAME_OVER, matchStatus = MatchStatus.FINISHED, winnerIndex = 0)
        assertFalse(LocalGuestRepository.isRecoverableGameState(finished))

        // 3. Wrong token count
        val badTokenCount = validBase.copy(
            players = validBase.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tokens = p.tokens.take(2)) else p
            },
        )
        assertFalse(LocalGuestRepository.isRecoverableGameState(badTokenCount))

        // 4. Out-of-bounds token progress
        val badProgress = validBase.copy(
            players = validBase.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tokens = listOf(TokenState(0, 99), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1))) else p
            },
        )
        assertFalse(LocalGuestRepository.isRecoverableGameState(badProgress))

        // 5. Invalid validMoveTokenIds for rolled dice (rolling 3 with all tokens in base cannot move)
        val badMoves = validBase.copy(
            lastDiceValue = 3,
            phase = TurnPhase.WAIT_FOR_MOVE,
            validMoveTokenIds = listOf(0),
        )
        assertFalse(LocalGuestRepository.isRecoverableGameState(badMoves))

        // Saving invalid state clears it cleanly and awards zero wins
        repo.saveGame(badMoves)
        assertNull(repo.loadSavedGame())
        assertEquals(0, repo.loadStats().gamesWon)
        assertEquals(GuestProfile.STARTING_COINS, repo.loadProfile().coins)
    }

    @Test
    fun resetAllProgress_clearsProfileStatsAndSavedGame() {
        val repo = LocalGuestRepository(app)
        val vm = LudoViewModel(app)
        vm.updateProfile("Champion", 7)
        vm.startQuickPlay()
        vm.onAppBackgrounded()
        assertNotNull(repo.loadSavedGame())

        vm.resetAllProgress()
        val state = vm.uiState.value
        assertEquals(GuestProfile.DEFAULT_NICKNAME, state.profile.nickname)
        assertEquals(0, state.profile.avatarId)
        assertEquals(GuestProfile.STARTING_COINS, state.profile.coins)
        assertEquals(0, state.stats.gamesPlayed)
        assertEquals(0, state.stats.totalXp)
        assertTrue(state.stats.unlockedAchievementIds.isEmpty())
        assertNull(state.savedGame)
        assertNull(repo.loadSavedGame())
    }

    @Test
    fun sanitization_repairsInvalidProfileSettingsAndStatsValues() {
        val repo = LocalGuestRepository(app)
        repo.saveProfile(
            GuestProfile(
                guestId = "",
                nickname = "   ",
                avatarId = 999,
                accentFrameId = -5,
                coins = -100,
                dailyStreak = -2,
                unlockedThemes = listOf("NON_EXISTENT"),
            ),
        )
        val p = repo.loadProfile()
        assertTrue(p.guestId.isNotBlank())
        assertEquals(GuestProfile.DEFAULT_NICKNAME, p.nickname)
        assertEquals(11, p.avatarId)
        assertEquals(0, p.accentFrameId)
        assertEquals(0, p.coins)
        assertEquals(0, p.dailyStreak)
        assertEquals(BoardTheme.entries.map { it.name }.toSet(), p.unlockedThemes.toSet())

        repo.saveSettings(GameSettings(masterVolume = 5f, musicVolume = -1f, sfxVolume = 2f))
        val s = repo.loadSettings()
        assertEquals(1f, s.masterVolume, 0.001f)
        assertEquals(0f, s.musicVolume, 0.001f)
        assertEquals(1f, s.sfxVolume, 0.001f)

        repo.saveStats(
            PlayerStats(
                gamesPlayed = -4,
                gamesWon = -1,
                currentWinStreak = 3,
                bestWinStreak = 1,
                unlockedAchievementIds = listOf("first_crown", "first_crown"),
                processedMatchIds = listOf("m1", "m1", "m2"),
            ),
        )
        val st = repo.loadStats()
        assertEquals(0, st.gamesPlayed)
        assertEquals(0, st.gamesWon)
        assertEquals(3, st.bestWinStreak)
        assertEquals(listOf("first_crown"), st.unlockedAchievementIds)
        assertEquals(listOf("m1", "m2"), st.processedMatchIds)
    }
}
