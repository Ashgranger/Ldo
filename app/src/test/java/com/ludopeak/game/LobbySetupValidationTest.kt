package com.ludopeak.game

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.data.AnimationSpeed
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.ui.LudoScreen
import com.ludopeak.game.ui.LudoViewModel
import com.ludopeak.game.ui.SetupDraft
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
class LobbySetupValidationTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("ludo_kingdom_local_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun defaultDrafts_2_3_4_players_areValidAndHaveUniqueColors() {
        for (mode in listOf(GameMode.COMPUTER, GameMode.LOCAL)) {
            for (count in listOf(2, 3, 4)) {
                val draft = SetupDraft(
                    mode = mode,
                    playerCount = count,
                    players = SetupDraft.defaultPlayers(mode, count, AiDifficulty.MEDIUM, "Guest Player", 0),
                )
                val result = draft.validate()
                assertTrue("Expected valid for mode=$mode count=$count issues=${result.issues}", result.isValid)
                assertEquals(count, draft.players.map { it.color }.toSet().size)
            }
        }
    }

    @Test
    fun validation_catchesBlankDuplicateNamesDuplicateColorsAndAllBots() {
        val blankDraft = SetupDraft(
            mode = GameMode.LOCAL,
            playerCount = 2,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "   ", isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, "Aria", isAi = false),
            ),
        )
        assertFalse(blankDraft.validate().isValid)
        assertTrue(blankDraft.validate().playerNameErrors.containsKey(0))

        val dupNameDraft = SetupDraft(
            mode = GameMode.LOCAL,
            playerCount = 2,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Aria", isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, " aria ", isAi = false),
            ),
        )
        val dupResult = dupNameDraft.validate()
        assertFalse(dupResult.isValid)
        assertTrue(dupResult.playerNameErrors.containsKey(0))
        assertTrue(dupResult.playerNameErrors.containsKey(1))

        val dupColorDraft = SetupDraft(
            mode = GameMode.LOCAL,
            playerCount = 2,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "A", isAi = false),
                PlayerSetupConfig(PlayerColor.RED, "B", isAi = false),
            ),
        )
        assertFalse(dupColorDraft.validate().isValid)

        val allBotDraft = SetupDraft(
            mode = GameMode.COMPUTER,
            playerCount = 2,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Bot 1", isAi = true),
                PlayerSetupConfig(PlayerColor.YELLOW, "Bot 2", isAi = true),
            ),
        )
        assertFalse(allBotDraft.validate().isValid)
    }

    @Test
    fun startConfiguredGame_blocksInvalidDraftAndProtectsLastHuman() {
        val vm = LudoViewModel(app)
        vm.selectModeForSetup(GameMode.COMPUTER)
        vm.updateSetupPlayerName(0, "   ")

        vm.startConfiguredGame()
        assertEquals(LudoScreen.PLAYER_SETUP, vm.uiState.value.currentScreen)
        assertNull(vm.uiState.value.gameState)

        // Cannot toggle the last human player into AI
        vm.updateSetupPlayerName(0, "Alex")
        vm.toggleSetupPlayerIsAi(0)
        assertFalse(vm.uiState.value.setupDraft.players[0].isAi)
    }

    @Test
    fun lobbyControls_configureMixedAndPassAndPlayMatchesWithThemesAndSettings() {
        val vm = LudoViewModel(app)
        vm.selectModeForSetup(GameMode.LOCAL)
        vm.setSetupPlayerCount(4)
        assertEquals(4, vm.uiState.value.setupDraft.players.size)
        assertEquals(4, vm.uiState.value.setupDraft.humanCount)

        // Edit names, avatars (including high indices 8..11), and swap colors
        vm.updateSetupPlayerName(0, "Alice")
        vm.updateSetupPlayerName(1, "Bob")
        vm.updateSetupPlayerName(2, "Cara")
        vm.updateSetupPlayerName(3, "Dev")
        vm.updateSetupPlayerAvatar(0, 8)
        vm.updateSetupPlayerAvatar(3, 11)
        vm.updateSetupPlayerColor(0, PlayerColor.BLUE)
        assertEquals(4, vm.uiState.value.setupDraft.players.map { it.color }.toSet().size)
        assertEquals(PlayerColor.BLUE, vm.uiState.value.setupDraft.players[0].color)

        // Configure board theme and match settings in lobby
        vm.setBoardTheme(BoardTheme.GOLDEN_PALACE)
        vm.setAnimationSpeed(AnimationSpeed.FAST)
        vm.toggleHighlightValidMoves()
        vm.toggleSound()
        vm.toggleVibration()

        assertEquals(BoardTheme.GOLDEN_PALACE, vm.uiState.value.settings.boardTheme)
        assertEquals(AnimationSpeed.FAST, vm.uiState.value.settings.animationSpeed)
        assertFalse(vm.uiState.value.settings.highlightValidMoves)
        assertFalse(vm.uiState.value.settings.soundEnabled)
        assertFalse(vm.uiState.value.settings.vibrationEnabled)

        // Launch 4-player same-device Pass & Play match
        vm.startConfiguredGame()
        assertEquals(LudoScreen.BOARD, vm.uiState.value.currentScreen)
        val gs = vm.uiState.value.gameState
        assertNotNull(gs)
        assertEquals(GameMode.LOCAL, gs!!.mode)
        assertEquals(4, gs.players.size)
        assertTrue(gs.players.all { !it.isAi })
        val alice = gs.players.first { it.name == "Alice" }
        assertEquals(PlayerColor.BLUE, alice.color)
        assertEquals(8, alice.avatarId)
        val dev = gs.players.first { it.name == "Dev" }
        assertEquals(11, dev.avatarId)
    }

    @Test
    fun mixedHumanAndIndividualAiDifficulties_preserveOnLaunch() {
        val vm = LudoViewModel(app)
        vm.selectModeForSetup(GameMode.COMPUTER)
        vm.setSetupPlayerCount(3)
        // Seat 0 = Human, Seat 1 = AI (Easy), Seat 2 = AI (Hard)
        vm.updateSetupPlayerDifficulty(1, AiDifficulty.EASY)
        vm.updateSetupPlayerDifficulty(2, AiDifficulty.HARD)
        // Turn Seat 2 into Human -> 2 Humans + 1 AI
        vm.toggleSetupPlayerIsAi(2)
        assertEquals(2, vm.uiState.value.setupDraft.humanCount)
        assertEquals(1, vm.uiState.value.setupDraft.aiCount)

        // Turn Seat 2 back to AI and give Hard difficulty
        vm.toggleSetupPlayerIsAi(2)
        vm.updateSetupPlayerDifficulty(2, AiDifficulty.HARD)

        vm.startConfiguredGame()
        val gs = vm.uiState.value.gameState!!
        assertEquals(3, gs.players.size)
        val bots = gs.players.filter { it.isAi }
        assertEquals(2, bots.size)
        assertTrue(bots.any { it.aiDifficulty == AiDifficulty.EASY })
        assertTrue(bots.any { it.aiDifficulty == AiDifficulty.HARD })
    }
}
