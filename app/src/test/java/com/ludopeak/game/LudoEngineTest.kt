package com.ludopeak.game

import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.ExtraTurnReason
import com.ludopeak.game.game.GameConfig
import com.ludopeak.game.game.GameEvent
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.LudoAiEngine
import com.ludopeak.game.game.LudoBoardGeometry
import com.ludopeak.game.game.LudoConstants
import com.ludopeak.game.game.LudoEngine
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.game.TokenState
import com.ludopeak.game.game.TurnPhase
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LudoEngineTest {

    private fun twoPlayerConfig(): GameConfig = GameConfig(
        mode = GameMode.LOCAL,
        players = listOf(
            PlayerSetupConfig(PlayerColor.RED, "Alice"),
            PlayerSetupConfig(PlayerColor.YELLOW, "Bob"),
        ),
    )

    private fun fourPlayerConfig(): GameConfig = GameConfig(
        mode = GameMode.COMPUTER,
        players = listOf(
            PlayerSetupConfig(PlayerColor.RED, "You", isAi = false),
            PlayerSetupConfig(PlayerColor.GREEN, "Bot 1", isAi = true, aiDifficulty = AiDifficulty.EASY),
            PlayerSetupConfig(PlayerColor.YELLOW, "Bot 2", isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
            PlayerSetupConfig(PlayerColor.BLUE, "Bot 3", isAi = true, aiDifficulty = AiDifficulty.HARD),
        ),
    )

    @Test
    fun boardGeometry_has52UniqueValidTrackCells() {
        assertEquals(52, LudoBoardGeometry.MAIN_TRACK.size)
        assertEquals(52, LudoBoardGeometry.MAIN_TRACK.toSet().size)
        LudoBoardGeometry.MAIN_TRACK.forEach { cell ->
            assertTrue("Row out of bounds: $cell", cell.row in 0..14)
            assertTrue("Col out of bounds: $cell", cell.col in 0..14)
        }
        assertEquals(8, LudoConstants.SAFE_GLOBAL_INDICES.size)
        // Check entry squares align with home lane starts
        assertEquals(50, PlayerColor.RED.entryIndex)
        assertEquals(11, PlayerColor.GREEN.entryIndex)
        assertEquals(24, PlayerColor.YELLOW.entryIndex)
        assertEquals(37, PlayerColor.BLUE.entryIndex)
        PlayerColor.entries.forEach { color ->
            assertEquals(5, LudoBoardGeometry.HOME_LANES.getValue(color).size)
            assertEquals(color.entryIndex, LudoBoardGeometry.toGlobalIndex(color, 50))
        }
    }

    @Test
    fun allPlayerConfigurations_initializeProperly() {
        for (count in 2..4) {
            val colors = PlayerColor.entries.take(count)
            val cfg = GameConfig(
                mode = GameMode.LOCAL,
                players = colors.map { PlayerSetupConfig(it, it.displayName) },
            )
            val state = LudoEngine.createNewGame(cfg)
            assertEquals(count, state.players.size)
            assertEquals(TurnPhase.WAIT_FOR_ROLL, state.phase)
            state.players.forEach { p ->
                assertEquals(4, p.tokens.size)
                assertTrue(p.tokens.all { it.isInHome })
            }
        }
    }

    @Test
    fun rollingOneThroughFive_withAllTokensHome_autoSkipsTurn() {
        for (dice in 1..5) {
            val initial = LudoEngine.createNewGame(twoPlayerConfig())
            val outcome = LudoEngine.rollDice(initial, forcedValue = dice)
            assertEquals(1, outcome.state.currentPlayerIndex)
            assertEquals(TurnPhase.WAIT_FOR_ROLL, outcome.state.phase)
            assertTrue(outcome.events.any { it is GameEvent.TurnSkippedNoMove })
            assertTrue(outcome.events.any { it is GameEvent.TurnChanged })
        }
    }

    @Test
    fun rollingSix_releasesTokenAndGrantsExtraTurn() {
        val initial = LudoEngine.createNewGame(twoPlayerConfig())
        val roll = LudoEngine.rollDice(initial, forcedValue = 6)
        assertEquals(TurnPhase.WAIT_FOR_MOVE, roll.state.phase)
        assertEquals(listOf(0, 1, 2, 3), roll.state.validMoveTokenIds)

        val move = LudoEngine.moveToken(roll.state, tokenId = 0)
        assertEquals(0, move.state.players[0].tokens[0].progress)
        assertEquals(0, move.state.currentPlayerIndex) // Extra turn!
        assertEquals(TurnPhase.WAIT_FOR_ROLL, move.state.phase)
        assertTrue(move.events.any { it is GameEvent.TokenReleased })
        assertTrue(move.events.any { it is GameEvent.ExtraTurn && it.reason == ExtraTurnReason.ROLLED_SIX })
    }

    @Test
    fun threeConsecutiveSixes_forfeitTurn() {
        var state = LudoEngine.createNewGame(twoPlayerConfig())
        // First 6 -> release token 0
        state = LudoEngine.rollDice(state, forcedValue = 6).state
        state = LudoEngine.moveToken(state, tokenId = 0).state
        assertEquals(1, state.consecutiveSixes)

        // Second 6 -> move token 0 to 6
        state = LudoEngine.rollDice(state, forcedValue = 6).state
        state = LudoEngine.moveToken(state, tokenId = 0).state
        assertEquals(2, state.consecutiveSixes)

        // Third 6 -> turn forfeited!
        val outcome = LudoEngine.rollDice(state, forcedValue = 6)
        assertTrue(outcome.events.any { it is GameEvent.TurnForfeitedThreeSixes })
        assertEquals(1, outcome.state.currentPlayerIndex)
        assertEquals(0, outcome.state.consecutiveSixes)
        assertEquals(TurnPhase.WAIT_FOR_ROLL, outcome.state.phase)
    }

    @Test
    fun captureOpponentOnNonSafeSquare_sendsHomeAndGrantsExtraTurn() {
        val base = LudoEngine.createNewGame(twoPlayerConfig())
        // Put RED at progress 3 (global 3) and YELLOW at global 5 -> (26 + 31) % 52 = 5
        val setupPlayers = base.players.toMutableList()
        setupPlayers[0] = setupPlayers[0].copy(
            tokens = listOf(TokenState(0, 3), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)),
        )
        setupPlayers[1] = setupPlayers[1].copy(
            tokens = listOf(TokenState(0, 31), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)),
        )
        val state = base.copy(players = setupPlayers, currentPlayerIndex = 0)
        assertEquals(5, LudoBoardGeometry.toGlobalIndex(PlayerColor.YELLOW, 31))

        val rolled = LudoEngine.rollDice(state, forcedValue = 2).state
        val moved = LudoEngine.moveToken(rolled, tokenId = 0)

        assertEquals(5, moved.state.players[0].tokens[0].progress)
        assertEquals(-1, moved.state.players[1].tokens[0].progress) // Sent home!
        assertEquals(1, moved.state.players[0].captures)
        assertEquals(0, moved.state.currentPlayerIndex) // Extra turn!
        assertTrue(moved.events.any { it is GameEvent.TokenCaptured })
    }

    @Test
    fun safeSquare_preventsCapture() {
        val base = LudoEngine.createNewGame(twoPlayerConfig())
        // Global index 8 is a star safe cell: RED progress 8, YELLOW progress 34 -> (26 + 34) % 52 = 8
        assertTrue(8 in LudoConstants.SAFE_GLOBAL_INDICES)
        val setupPlayers = base.players.toMutableList()
        setupPlayers[0] = setupPlayers[0].copy(
            tokens = listOf(TokenState(0, 6), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)),
        )
        setupPlayers[1] = setupPlayers[1].copy(
            tokens = listOf(TokenState(0, 34), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)),
        )
        val state = base.copy(players = setupPlayers, currentPlayerIndex = 0)

        val rolled = LudoEngine.rollDice(state, forcedValue = 2).state
        val moved = LudoEngine.moveToken(rolled, tokenId = 0)

        assertEquals(8, moved.state.players[0].tokens[0].progress)
        assertEquals(34, moved.state.players[1].tokens[0].progress) // Safe! Not captured!
        assertEquals(0, moved.state.players[0].captures)
        assertFalse(moved.events.any { it is GameEvent.TokenCaptured })
        assertEquals(1, moved.state.currentPlayerIndex)
    }

    @Test
    fun exactDiceRequiredToFinish_andPreventIllegalMoves() {
        val base = LudoEngine.createNewGame(twoPlayerConfig())
        val setupPlayers = base.players.toMutableList()
        setupPlayers[0] = setupPlayers[0].copy(
            tokens = listOf(TokenState(0, 54), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)),
        )
        val state = base.copy(players = setupPlayers, currentPlayerIndex = 0)

        // Roll 3 -> overshoots 56 -> auto skip
        val overshoot = LudoEngine.rollDice(state, forcedValue = 3)
        assertTrue(overshoot.events.any { it is GameEvent.TurnSkippedNoMove })

        // Roll 2 -> exactly reaches 56 -> finishes token & grants extra turn
        val exact = LudoEngine.rollDice(state, forcedValue = 2)
        assertEquals(listOf(0), exact.state.validMoveTokenIds)

        // Attempting illegal tokenId 1 does nothing
        val illegal = LudoEngine.moveToken(exact.state, tokenId = 1)
        assertTrue(illegal.events.isEmpty())
        assertEquals(exact.state, illegal.state)

        // Valid finish
        val finish = LudoEngine.moveToken(exact.state, tokenId = 0)
        assertTrue(finish.state.players[0].tokens[0].isFinished)
        assertEquals(0, finish.state.currentPlayerIndex)
        assertTrue(finish.events.any { it is GameEvent.TokenFinished })
    }

    @Test
    fun winningCondition_triggersGameOverAndValidRanking() {
        val base = LudoEngine.createNewGame(fourPlayerConfig())
        val setupPlayers = base.players.toMutableList()
        setupPlayers[0] = setupPlayers[0].copy(
            tokens = listOf(TokenState(0, 56), TokenState(1, 56), TokenState(2, 56), TokenState(3, 55)),
        )
        val state = base.copy(players = setupPlayers, currentPlayerIndex = 0)

        val rolled = LudoEngine.rollDice(state, forcedValue = 1).state
        val outcome = LudoEngine.moveToken(rolled, tokenId = 3)

        assertTrue(outcome.state.isGameOver)
        assertEquals(0, outcome.state.winnerIndex)
        assertEquals(0, outcome.state.rankingOrder.first())
        assertEquals(4, outcome.state.rankingOrder.size)
        assertTrue(outcome.events.any { it is GameEvent.GameOver })
    }

    @Test
    fun aiEngines_chooseValidMovesAndPrioritizeCapturesAndFinishes() {
        val base = LudoEngine.createNewGame(twoPlayerConfig())
        // Token 0 can finish (55 + 1 = 56); token 1 is merely advancing on track (10 + 1 = 11)
        val setupPlayers = base.players.toMutableList()
        setupPlayers[0] = setupPlayers[0].copy(
            isAi = true,
            tokens = listOf(TokenState(0, 55), TokenState(1, 10), TokenState(2, -1), TokenState(3, -1)),
        )
        val state = base.copy(players = setupPlayers, currentPlayerIndex = 0)
        val rolled = LudoEngine.rollDice(state, forcedValue = 1).state

        assertEquals(0, LudoAiEngine.chooseMove(rolled, AiDifficulty.MEDIUM, Random(42)))
        assertEquals(0, LudoAiEngine.chooseMove(rolled, AiDifficulty.HARD, Random(42)))
        val easyPick = LudoAiEngine.chooseMove(rolled, AiDifficulty.EASY, Random(42))
        assertNotNull(easyPick)
        assertTrue(easyPick in rolled.validMoveTokenIds)
    }

    @Test
    fun gameState_serializesAndRestoresAccurately() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(GameState::class.java)

        var state = LudoEngine.createNewGame(fourPlayerConfig())
        state = LudoEngine.rollDice(state, forcedValue = 6).state
        state = LudoEngine.moveToken(state, tokenId = 0).state

        val json = adapter.toJson(state)
        val restored = adapter.fromJson(json)
        assertNotNull(restored)
        assertEquals(state.gameId, restored!!.gameId)
        assertEquals(state.players.size, restored.players.size)
        assertEquals(state.players[0].tokens[0].progress, restored.players[0].tokens[0].progress)
        assertEquals(state.currentPlayerIndex, restored.currentPlayerIndex)
        assertEquals(state.consecutiveSixes, restored.consecutiveSixes)
    }

    @Test
    fun enteringHomeLane_emitsEventAndPreviewDetectsIt() {
        val base = LudoEngine.createNewGame(twoPlayerConfig())
        val setupPlayers = base.players.toMutableList()
        setupPlayers[0] = setupPlayers[0].copy(
            tokens = listOf(TokenState(0, 49), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)),
        )
        val state = base.copy(players = setupPlayers, currentPlayerIndex = 0)

        val rolled = LudoEngine.rollDice(state, forcedValue = 4).state
        val preview = LudoEngine.previewMove(rolled, tokenId = 0)
        assertNotNull(preview)
        assertTrue(preview!!.entersHomeLane)
        assertTrue(preview.landsOnSafeCell)
        assertEquals(53, preview.toProgress)
        assertEquals(4, preview.stepPath.size)

        val moved = LudoEngine.moveToken(rolled, tokenId = 0)
        val laneEvent = moved.events.filterIsInstance<GameEvent.EnteredHomeLane>().single()
        assertEquals(3, laneEvent.laneStep)
        assertTrue(moved.state.players[0].tokens[0].isInHomeLane)
    }

    @Test
    fun gameController_dispatchesActionsTracksEventsAndRollsBack() {
        val controller = com.ludopeak.game.game.LudoGameController(Random(7))
        controller.dispatch(com.ludopeak.game.game.GameAction.StartGame(twoPlayerConfig()))
        assertNotNull(controller.state.value)
        assertFalse(controller.canRollback)

        val rollEvents = controller.dispatch(com.ludopeak.game.game.GameAction.RollDice(forcedValue = 6))
        assertTrue(rollEvents.any { it is GameEvent.DiceRolled })
        assertTrue(controller.canRollback)
        assertEquals(TurnPhase.WAIT_FOR_MOVE, controller.state.value!!.phase)

        val previewList = controller.previewAllValidMoves()
        assertEquals(4, previewList.size)
        assertTrue(previewList.all { it.releasesFromHome && it.grantsExtraTurn })

        val moveEvents = controller.dispatch(com.ludopeak.game.game.GameAction.MoveToken(tokenId = 2))
        assertTrue(moveEvents.any { it is GameEvent.TokenReleased })
        assertEquals(0, controller.state.value!!.players[0].tokens[2].progress)

        // Rollback undoes the token move cleanly back to WAIT_FOR_MOVE
        val undone = controller.rollbackLastAction()
        assertNotNull(undone)
        assertEquals(TurnPhase.WAIT_FOR_MOVE, controller.state.value!!.phase)
        assertEquals(-1, controller.state.value!!.players[0].tokens[2].progress)
    }
}
