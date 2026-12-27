package com.ludopeak.game

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.data.LocalGuestRepository
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameConfig
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.LudoAiEngine
import com.ludopeak.game.game.LudoBoardGeometry
import com.ludopeak.game.game.LudoConstants
import com.ludopeak.game.game.LudoEngine
import com.ludopeak.game.game.MatchStatus
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.game.TurnPhase
import com.ludopeak.game.ui.LudoViewModel
import com.ludopeak.game.ui.screens.GameBoardScreen
import com.ludopeak.game.ui.theme.LudoKingdomTheme
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinalReleaseQaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences(LocalGuestRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private fun runFullSimulatedMatch(
        mode: GameMode,
        players: List<PlayerSetupConfig>,
        seed: Int,
        maxSteps: Int = 6000,
    ): GameState {
        val rng = Random(seed)
        var state = LudoEngine.createNewGame(GameConfig(mode, players))
        var steps = 0
        while (!state.isGameOver && steps < maxSteps) {
            steps++
            when (state.phase) {
                TurnPhase.WAIT_FOR_ROLL -> {
                    val roll = rng.nextInt(1, 7)
                    val (next, _) = LudoEngine.rollDice(state, roll)
                    // Engine must always keep turn state structurally consistent
                    assertTrue(
                        "Mid-match state must stay recoverable or finished (step $steps)",
                        next.isGameOver || LocalGuestRepository.isRecoverableGameState(next),
                    )
                    state = next
                }
                TurnPhase.WAIT_FOR_MOVE -> {
                    val active = state.currentPlayer
                    assertTrue("WAIT_FOR_MOVE must have legal moves", state.validMoveTokenIds.isNotEmpty())
                    val chosen = if (active.isAi) {
                        LudoAiEngine.chooseMove(state, active.aiDifficulty, rng)
                    } else {
                        state.validMoveTokenIds.first()
                    }
                    assertNotNull("AI/Human must pick a move when legal moves exist", chosen)
                    assertTrue(
                        "Chosen token $chosen must be in legal moves ${state.validMoveTokenIds}",
                        chosen!! in state.validMoveTokenIds,
                    )
                    val (next, _) = LudoEngine.moveToken(state, chosen)
                    state = next
                }
                TurnPhase.GAME_OVER -> break
            }
        }
        assertTrue("Match must finish cleanly within $maxSteps steps (ended at phase=${state.phase})", state.isGameOver)
        assertEquals(MatchStatus.FINISHED, state.matchStatus)
        assertNotNull("Winner index must be set", state.winnerIndex)
        assertEquals(LudoConstants.TOKENS_PER_PLAYER, state.players[state.winnerIndex!!].finishedCount)
        assertEquals(players.size, state.rankingOrder.size)
        return state
    }

    @Test
    fun fullSimulatedMatches_2p_3p_4p_andPassAndPlay_completeLegally() {
        // 2-player Human vs Easy AI
        val m2 = runFullSimulatedMatch(
            mode = GameMode.COMPUTER,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Human", avatarId = 0, isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, "Easy Bot", avatarId = 1, isAi = true, aiDifficulty = AiDifficulty.EASY),
            ),
            seed = 101,
        )
        assertEquals(2, m2.players.size)

        // 3-player Human vs Medium + Hard AI
        val m3 = runFullSimulatedMatch(
            mode = GameMode.COMPUTER,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Human", avatarId = 0, isAi = false),
                PlayerSetupConfig(PlayerColor.GREEN, "Med Bot", avatarId = 2, isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
                PlayerSetupConfig(PlayerColor.BLUE, "Hard Bot", avatarId = 3, isAi = true, aiDifficulty = AiDifficulty.HARD),
            ),
            seed = 202,
        )
        assertEquals(3, m3.players.size)

        // 4-player Pass & Play (all humans, all 4 colors)
        val m4 = runFullSimulatedMatch(
            mode = GameMode.LOCAL,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "P1", avatarId = 0, isAi = false),
                PlayerSetupConfig(PlayerColor.GREEN, "P2", avatarId = 1, isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, "P3", avatarId = 2, isAi = false),
                PlayerSetupConfig(PlayerColor.BLUE, "P4", avatarId = 3, isAi = false),
            ),
            seed = 303,
        )
        assertEquals(4, m4.players.size)
    }

    @Test
    fun fullSimulatedMatch_allAiMixedDifficulties_completesWithoutIllegalMoves() {
        val result = runFullSimulatedMatch(
            mode = GameMode.COMPUTER,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Bot Easy", avatarId = 0, isAi = true, aiDifficulty = AiDifficulty.EASY),
                PlayerSetupConfig(PlayerColor.GREEN, "Bot Med", avatarId = 1, isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
                PlayerSetupConfig(PlayerColor.YELLOW, "Bot Hard", avatarId = 2, isAi = true, aiDifficulty = AiDifficulty.HARD),
                PlayerSetupConfig(PlayerColor.BLUE, "Bot Hard 2", avatarId = 3, isAi = true, aiDifficulty = AiDifficulty.HARD),
            ),
            seed = 404,
        )
        assertTrue(result.moveHistory.isNotEmpty() && result.turnNumber > 10)
    }

    @Test
    fun geometry_allFourColorsHaveDistinctStartCellsAndSafeZones() {
        val starts = PlayerColor.entries.map { it.startIndex }.toSet()
        assertEquals(4, starts.size)
        assertTrue(LudoConstants.SAFE_GLOBAL_INDICES.containsAll(starts))
        assertEquals(52, LudoBoardGeometry.MAIN_TRACK.size)
    }

    @Test
    fun diceClickGuards_rejectInactiveAndAiSeats() {
        val vm = LudoViewModel(app)
        vm.startGame(
            GameConfig(
                mode = GameMode.COMPUTER,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Alice", avatarId = 0, isAi = false),
                    PlayerSetupConfig(PlayerColor.GREEN, "Bot", avatarId = 1, isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
                ),
            ),
        )

        // Inactive color GREEN cannot roll on RED's turn
        vm.onDiceClicked(PlayerColor.GREEN)
        assertFalse(vm.uiState.value.isRollingDice)
        assertEquals(PlayerColor.RED, vm.uiState.value.gameState?.currentPlayer?.color)

        // Unoccupied colors cannot roll
        vm.onDiceClicked(PlayerColor.YELLOW)
        vm.onDiceClicked(PlayerColor.BLUE)
        assertFalse(vm.uiState.value.isRollingDice)
    }

    @Test
    fun finishedMatch_backgroundingAndHomeExit_neverDoubleAwardRewards() {
        val vm = LudoViewModel(app)
        val initialCoins = vm.uiState.value.profile.coins
        val finished = runFullSimulatedMatch(
            mode = GameMode.COMPUTER,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Hero", avatarId = 0, isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, "Bot", avatarId = 1, isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
            ),
            seed = 777,
        )

        val first = vm.recordCompletedMatch(finished)
        assertNotNull(first)
        val coinsAfterFirst = vm.uiState.value.profile.coins
        val matchesAfterFirst = vm.uiState.value.stats.gamesPlayed
        assertTrue(coinsAfterFirst > initialCoins)
        assertEquals(1, matchesAfterFirst)

        // Repeated calls with same gameId must be idempotent (zero extra coins/XP/history/achievements)
        val duplicate = vm.recordCompletedMatch(finished)
        assertNotNull(duplicate)
        assertTrue(duplicate!!.second.isEmpty())
        assertEquals(first!!.first.matchId, duplicate.first.matchId)
        vm.onAppBackgrounded()
        vm.goHomeFromBoard()
        assertEquals(coinsAfterFirst, vm.uiState.value.profile.coins)
        assertEquals(matchesAfterFirst, vm.uiState.value.stats.gamesPlayed)
        assertEquals(1, vm.uiState.value.stats.recentMatches.size)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-port-mdpi")
    fun gameBoard_smallPhonePortrait_displaysAllFourDiceZones() {
        assertAllFourDiceZonesDisplayed()
    }

    @Test
    @Config(qualifiers = "w960dp-h480dp-land-mdpi")
    fun gameBoard_landscapeWideScreen_displaysAllFourDiceZones() {
        assertAllFourDiceZonesDisplayed()
    }

    private fun assertAllFourDiceZonesDisplayed() {
        val state = LudoEngine.createNewGame(
            GameConfig(
                mode = GameMode.LOCAL,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Red", avatarId = 0, isAi = false),
                    PlayerSetupConfig(PlayerColor.GREEN, "Green", avatarId = 1, isAi = false),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Yellow", avatarId = 2, isAi = false),
                    PlayerSetupConfig(PlayerColor.BLUE, "Blue", avatarId = 3, isAi = false),
                ),
            ),
        )
        composeRule.setContent {
            LudoKingdomTheme {
                GameBoardScreen(
                    gameState = state,
                    soundEnabled = true,
                    musicEnabled = true,
                    highlightValidMoves = true,
                    isRollingDice = false,
                    rollingPlayerColor = null,
                    playerDiceValues = PlayerColor.entries.associateWith { 1 },
                    sixCelebrationColor = null,
                    isAnimatingMove = false,
                    activeTokenAnim = null,
                    returningTokenAnims = emptyList(),
                    captureBurst = null,
                    showVictoryOverlay = false,
                    toastMessage = null,
                    onPause = {},
                    onOpenAudioControls = {},
                    onOpenMoveHistory = {},
                    onOpenRules = {},
                    onDiceClick = {},
                    onTokenTap = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("dice_zone_green").assertIsDisplayed()
        composeRule.onNodeWithTag("dice_zone_yellow").assertIsDisplayed()
        composeRule.onNodeWithTag("dice_zone_red").assertIsDisplayed()
        composeRule.onNodeWithTag("dice_zone_blue").assertIsDisplayed()
        composeRule.onNodeWithTag("pause_button").assertIsDisplayed()

        // Only the active player (RED on turn 1) displays their dice
        composeRule.onNodeWithTag("roll_dice_red").assertIsDisplayed()
        composeRule.onNodeWithTag("roll_dice_green").assertDoesNotExist()
        composeRule.onNodeWithTag("roll_dice_yellow").assertDoesNotExist()
        composeRule.onNodeWithTag("roll_dice_blue").assertDoesNotExist()
    }

    @Test
    fun exitMatchWithoutSaving_discardsMatch_whileGoHomeFromBoard_savesMatch() {
        val vm = LudoViewModel(app)
        vm.startQuickPlay()
        assertNotNull(vm.uiState.value.gameState)

        // Save Match & Exit keeps the match resumable
        vm.goHomeFromBoard()
        assertNotNull(vm.uiState.value.savedGame)

        // Resume, then Exit Match discards saved state completely
        vm.resumeSavedGame()
        assertNotNull(vm.uiState.value.gameState)
        vm.exitMatchWithoutSaving()
        assertNull(vm.uiState.value.savedGame)
        assertNull(vm.uiState.value.gameState)
        vm.onAppBackgrounded()
        assertNull(LocalGuestRepository(app).loadSavedGame())
    }
}
