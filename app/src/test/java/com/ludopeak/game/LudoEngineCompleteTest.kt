package com.ludopeak.game

import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameAction
import com.ludopeak.game.game.GameConfig
import com.ludopeak.game.game.GameEvent
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.LudoAiEngine
import com.ludopeak.game.game.LudoBoardGeometry
import com.ludopeak.game.game.LudoConstants
import com.ludopeak.game.game.LudoEngine
import com.ludopeak.game.game.LudoGameController
import com.ludopeak.game.game.MatchStatus
import com.ludopeak.game.game.MoveHistoryType
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.game.TokenState
import com.ludopeak.game.game.TokenZone
import com.ludopeak.game.game.TurnPhase
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Exhaustive deterministic tests covering all Part 5 Ludo engine rules,
 * all 4 color-specific routes, all 5 token zones, move history, and all 15 edge cases.
 */
class LudoEngineCompleteTest {

    private fun twoPlayerCfg() = GameConfig(
        mode = GameMode.LOCAL,
        players = listOf(
            PlayerSetupConfig(PlayerColor.RED, "Red"),
            PlayerSetupConfig(PlayerColor.YELLOW, "Yellow"),
        ),
    )

    private fun threePlayerCfg() = GameConfig(
        mode = GameMode.LOCAL,
        players = listOf(
            PlayerSetupConfig(PlayerColor.RED, "Red"),
            PlayerSetupConfig(PlayerColor.GREEN, "Green"),
            PlayerSetupConfig(PlayerColor.YELLOW, "Yellow"),
        ),
    )

    private fun fourPlayerCfg() = GameConfig(
        mode = GameMode.COMPUTER,
        players = listOf(
            PlayerSetupConfig(PlayerColor.RED, "P1", isAi = false),
            PlayerSetupConfig(PlayerColor.GREEN, "BotG", isAi = true, aiDifficulty = AiDifficulty.EASY),
            PlayerSetupConfig(PlayerColor.YELLOW, "BotY", isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
            PlayerSetupConfig(PlayerColor.BLUE, "BotB", isAi = true, aiDifficulty = AiDifficulty.HARD),
        ),
    )

    @Test
    fun colorSpecificRoutes_allFourColorsHaveDistinctHomeLanesAndValid57StepPaths() {
        val laneCellSets = LudoBoardGeometry.HOME_LANES.mapValues { it.value.toSet() }
        PlayerColor.entries.forEach { color ->
            // Verify start square -> 50 shared steps -> 5 own lane steps -> finish (56)
            assertEquals(color.startIndex, LudoBoardGeometry.toGlobalIndex(color, 0))
            assertEquals(color.entryIndex, LudoBoardGeometry.toGlobalIndex(color, 50))
            for (laneProgress in 51..56) {
                assertEquals(null, LudoBoardGeometry.toGlobalIndex(color, laneProgress))
            }
            val laneCells = laneCellSets.getValue(color)
            assertEquals(5, laneCells.size)
            // Home lane must NOT intersect main track or any other color's home lane
            assertTrue(laneCells.intersect(LudoBoardGeometry.MAIN_TRACK.toSet()).isEmpty())
            PlayerColor.entries.filter { it != color }.forEach { other ->
                assertTrue(laneCells.intersect(laneCellSets.getValue(other)).isEmpty())
            }
        }
    }

    @Test
    fun tokenZones_mapAllFiveStatesAccurately() {
        assertEquals(TokenZone.HOME, TokenState(0, -1).zone)
        assertEquals(TokenZone.START_SQUARE, TokenState(0, 0).zone)
        assertTrue(TokenState(0, 0).isOnStartSquare)
        assertEquals(TokenZone.SHARED_TRACK, TokenState(0, 1).zone)
        assertEquals(TokenZone.SHARED_TRACK, TokenState(0, 50).zone)
        assertEquals(TokenZone.HOME_LANE, TokenState(0, 51).zone)
        assertEquals(TokenZone.HOME_LANE, TokenState(0, 55).zone)
        assertEquals(TokenZone.FINISHED, TokenState(0, 56).zone)
    }

    @Test(expected = IllegalArgumentException::class)
    fun diceValidation_rejectsZero() {
        LudoEngine.rollDice(LudoEngine.createNewGame(twoPlayerCfg()), forcedValue = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun diceValidation_rejectsSeven() {
        LudoEngine.rollDice(LudoEngine.createNewGame(twoPlayerCfg()), forcedValue = 7)
    }

    @Test(expected = IllegalArgumentException::class)
    fun createNewGame_rejectsDuplicateColors() {
        LudoEngine.createNewGame(
            GameConfig(
                GameMode.LOCAL,
                listOf(
                    PlayerSetupConfig(PlayerColor.RED, "A"),
                    PlayerSetupConfig(PlayerColor.RED, "B"),
                ),
            ),
        )
    }

    @Test
    fun edgeCases1to4_homeRelease_noMove_multipleTokens_noLegalMoves() {
        // Case 1: Roll 6 with all tokens in home
        val s0 = LudoEngine.createNewGame(twoPlayerCfg())
        val r6 = LudoEngine.rollDice(s0, forcedValue = 6)
        assertEquals(listOf(0, 1, 2, 3), r6.state.validMoveTokenIds)
        val release = LudoEngine.moveToken(r6.state, 2)
        assertEquals(TokenZone.START_SQUARE, release.state.players[0].tokens[2].zone)
        assertTrue(release.events.any { it is GameEvent.TokenSelected })
        assertTrue(release.events.any { it is GameEvent.TokenReleased })

        // Case 2: Roll 1..5 with all tokens in home -> auto skip
        for (d in 1..5) {
            val out = LudoEngine.rollDice(s0, forcedValue = d)
            assertEquals(1, out.state.currentPlayerIndex)
            assertTrue(out.events.any { it is GameEvent.TurnSkippedNoMove })
        }

        // Case 3: Multiple legal tokens (mix of track + home on 6)
        val pMix = s0.players.toMutableList().apply {
            this[0] = this[0].copy(
                tokens = listOf(TokenState(0, 10), TokenState(1, 25), TokenState(2, -1), TokenState(3, 56)),
            )
        }
        val rMix = LudoEngine.rollDice(s0.copy(players = pMix), forcedValue = 6)
        assertEquals(listOf(0, 1, 2), rMix.state.validMoveTokenIds) // Finished token 3 excluded

        // Case 4: No legal moves (only near-finish token needs exact 1, rolls 4)
        val pNoMove = s0.players.toMutableList().apply {
            this[0] = this[0].copy(
                tokens = listOf(TokenState(0, 55), TokenState(1, 56), TokenState(2, 56), TokenState(3, 56)),
            )
        }
        val rNone = LudoEngine.rollDice(s0.copy(players = pNoMove), forcedValue = 4)
        assertEquals(1, rNone.state.currentPlayerIndex)
        assertTrue(rNone.state.moveHistory.any { it.type == MoveHistoryType.PLAYER_SKIPPED })
    }

    @Test
    fun edgeCases5to7_multiCapture_safeCells_ownTokenStacking() {
        val base = LudoEngine.createNewGame(twoPlayerCfg())

        // Case 5 & 7: Capture TWO stacked opponent tokens on non-safe cell global 10 (YELLOW progress = (10 - 26 + 52) % 52 = 36)
        assertFalse(10 in LudoConstants.SAFE_GLOBAL_INDICES)
        val capPlayers = base.players.toMutableList().apply {
            this[0] = this[0].copy(
                tokens = listOf(TokenState(0, 7), TokenState(1, 10), TokenState(2, -1), TokenState(3, -1)),
            )
            this[1] = this[1].copy(
                tokens = listOf(TokenState(0, 36), TokenState(1, 36), TokenState(2, -1), TokenState(3, -1)),
            )
        }
        val capRoll = LudoEngine.rollDice(base.copy(players = capPlayers), forcedValue = 3).state
        val capMove = LudoEngine.moveToken(capRoll, 0)
        // Own token #1 at progress 10 MUST remain safe (never capture own token)
        assertEquals(10, capMove.state.players[0].tokens[0].progress)
        assertEquals(10, capMove.state.players[0].tokens[1].progress)
        // Both opponent tokens sent home
        assertEquals(-1, capMove.state.players[1].tokens[0].progress)
        assertEquals(-1, capMove.state.players[1].tokens[1].progress)
        assertEquals(2, capMove.state.players[0].captures)
        assertEquals(2, capMove.events.filterIsInstance<GameEvent.TokenCaptured>().size)

        // Case 6: Every designated safe cell prevents capture
        LudoConstants.SAFE_GLOBAL_INDICES.forEach { safeGlobal ->
            val yellowProgress = (safeGlobal - PlayerColor.YELLOW.startIndex + 52) % 52
            if (yellowProgress <= 50 && safeGlobal >= 2) {
                val safePlayers = base.players.toMutableList().apply {
                    this[0] = this[0].copy(
                        tokens = listOf(TokenState(0, safeGlobal - 2), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)),
                    )
                    this[1] = this[1].copy(
                        tokens = listOf(TokenState(0, yellowProgress), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)),
                    )
                }
                val r = LudoEngine.rollDice(base.copy(players = safePlayers), forcedValue = 2).state
                val m = LudoEngine.moveToken(r, 0)
                assertEquals("Safe cell $safeGlobal must protect Yellow", yellowProgress, m.state.players[1].tokens[0].progress)
                assertTrue(m.events.none { it is GameEvent.TokenCaptured })
            }
        }
    }

    @Test
    fun edgeCases8to11_threeSixes_homeLane_overshoot_partialFinish() {
        val base = LudoEngine.createNewGame(twoPlayerCfg())

        // Case 8: Three consecutive sixes forfeit turn
        var s = LudoEngine.rollDice(base, forcedValue = 6).state
        s = LudoEngine.moveToken(s, 0).state
        s = LudoEngine.rollDice(s, forcedValue = 6).state
        s = LudoEngine.moveToken(s, 0).state
        val forfeit = LudoEngine.rollDice(s, forcedValue = 6)
        assertEquals(1, forfeit.state.currentPlayerIndex)
        assertTrue(forfeit.state.moveHistory.any { it.type == MoveHistoryType.TURN_FORFEITED })

        // Case 9: Enter home lane
        val lanePlayers = base.players.toMutableList().apply {
            this[0] = this[0].copy(tokens = listOf(TokenState(0, 50), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)))
        }
        val laneRoll = LudoEngine.rollDice(base.copy(players = lanePlayers), forcedValue = 2).state
        val laneMove = LudoEngine.moveToken(laneRoll, 0)
        assertEquals(TokenZone.HOME_LANE, laneMove.state.players[0].tokens[0].zone)
        assertTrue(laneMove.state.moveHistory.any { it.type == MoveHistoryType.ENTERED_HOME_LANE })

        // Case 10: Overshoot finish rejected (auto-skip)
        val nearPlayers = base.players.toMutableList().apply {
            this[0] = this[0].copy(tokens = listOf(TokenState(0, 54), TokenState(1, 56), TokenState(2, 56), TokenState(3, 56)))
        }
        val over = LudoEngine.rollDice(base.copy(players = nearPlayers), forcedValue = 5)
        assertEquals(1, over.state.currentPlayerIndex)

        // Case 11: Finish one token while another remains active -> extra turn, match still IN_PROGRESS
        val partPlayers = base.players.toMutableList().apply {
            this[0] = this[0].copy(tokens = listOf(TokenState(0, 54), TokenState(1, 10), TokenState(2, -1), TokenState(3, -1)))
        }
        val partRoll = LudoEngine.rollDice(base.copy(players = partPlayers), forcedValue = 2).state
        val partMove = LudoEngine.moveToken(partRoll, 0)
        assertEquals(TokenZone.FINISHED, partMove.state.players[0].tokens[0].zone)
        assertEquals(0, partMove.state.currentPlayerIndex)
        assertEquals(MatchStatus.IN_PROGRESS, partMove.state.matchStatus)
        assertFalse(partMove.state.isGameOver)
    }

    @Test
    fun edgeCases12to15_winLocksGame_skipCompletedPlayer_nearFinishSeparation() {
        val base = LudoEngine.createNewGame(fourPlayerCfg())

        // Case 12 & 13: Player 0 wins while others still have tokens on board -> game locks
        val winPlayers = base.players.toMutableList().apply {
            this[0] = this[0].copy(tokens = listOf(TokenState(0, 56), TokenState(1, 56), TokenState(2, 56), TokenState(3, 55)))
            this[1] = this[1].copy(tokens = listOf(TokenState(0, 20), TokenState(1, 52), TokenState(2, -1), TokenState(3, -1)))
        }
        val rolled = LudoEngine.rollDice(base.copy(players = winPlayers), forcedValue = 1).state
        val won = LudoEngine.moveToken(rolled, 3)
        assertTrue(won.state.isGameOver)
        assertEquals(MatchStatus.FINISHED, won.state.matchStatus)
        assertEquals(0, won.state.winnerIndex)
        assertTrue(won.state.moveHistory.any { it.type == MoveHistoryType.WINNER_DECLARED })

        // Subsequent dice roll and token move must be locked / ignored
        assertTrue(LudoEngine.rollDice(won.state, forcedValue = 6).events.isEmpty())
        assertTrue(LudoEngine.moveToken(won.state, 0).events.isEmpty())

        // Case 14: Completed player skipped during turn rotation
        val skipPlayers = base.players.toMutableList().apply {
            this[1] = this[1].copy(tokens = List(4) { TokenState(it, 56) })
            this[0] = this[0].copy(tokens = listOf(TokenState(0, 5), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)))
        }
        val rSkip = LudoEngine.rollDice(base.copy(players = skipPlayers, currentPlayerIndex = 0), forcedValue = 2).state
        val mSkip = LudoEngine.moveToken(rSkip, 0)
        assertEquals(2, mSkip.state.currentPlayerIndex) // Skipped completed player 1!

        // Case 15: Two players at progress 55 near finish do NOT interfere or collide
        val finishPlayers = base.players.toMutableList().apply {
            this[0] = this[0].copy(tokens = listOf(TokenState(0, 55), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)))
            this[1] = this[1].copy(tokens = listOf(TokenState(0, 55), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1)))
        }
        val p0Pt = LudoBoardGeometry.getTokenPoint(PlayerColor.RED, finishPlayers[0].tokens[0])
        val p1Pt = LudoBoardGeometry.getTokenPoint(PlayerColor.GREEN, finishPlayers[1].tokens[0])
        assertFalse(p0Pt == p1Pt)
        val rFin = LudoEngine.rollDice(base.copy(players = finishPlayers), forcedValue = 1).state
        val mFin = LudoEngine.moveToken(rFin, 0)
        assertEquals(56, mFin.state.players[0].tokens[0].progress)
        assertEquals(55, mFin.state.players[1].tokens[0].progress)
    }

    @Test
    fun doubleRollAndDoubleMove_areBlockedByController() {
        val controller = LudoGameController(Random(123))
        controller.dispatch(GameAction.StartGame(twoPlayerCfg()))

        assertTrue(controller.dispatch(GameAction.RollDice(forcedValue = 6)).isNotEmpty())
        // Attempting to roll again before resolving the move is rejected
        assertTrue(controller.dispatch(GameAction.RollDice(forcedValue = 4)).isEmpty())
        assertEquals(TurnPhase.WAIT_FOR_MOVE, controller.state.value!!.phase)

        assertTrue(controller.dispatch(GameAction.MoveToken(tokenId = 0)).isNotEmpty())
        // Attempting to move again before rolling is rejected
        assertTrue(controller.dispatch(GameAction.MoveToken(tokenId = 1)).isEmpty())
        assertEquals(TurnPhase.WAIT_FOR_ROLL, controller.state.value!!.phase)
    }

    @Test
    fun fullSimulatedMatches_2_3_4_players_reachValidVictoryWithHistory() {
        listOf(twoPlayerCfg(), threePlayerCfg(), fourPlayerCfg()).forEachIndexed { cfgIdx, cfg ->
            val rng = Random(1000L + cfgIdx * 77L)
            val controller = LudoGameController(rng)
            controller.dispatch(GameAction.StartGame(cfg))

            var steps = 0
            while (!controller.state.value!!.isGameOver && steps < 6000) {
                val gs = controller.state.value!!
                when (gs.phase) {
                    TurnPhase.WAIT_FOR_ROLL -> controller.dispatch(GameAction.RollDice())
                    TurnPhase.WAIT_FOR_MOVE -> {
                        val move = LudoAiEngine.chooseMove(gs, AiDifficulty.HARD, rng)
                        assertNotNull(move)
                        assertTrue(controller.dispatch(GameAction.MoveToken(move!!)).isNotEmpty())
                    }
                    TurnPhase.GAME_OVER -> break
                }
                steps++
            }

            val finalState = controller.state.value!!
            assertTrue("Match ${cfg.players.size}p should finish within 6000 steps", finalState.isGameOver)
            assertEquals(MatchStatus.FINISHED, finalState.matchStatus)
            assertNotNull(finalState.winnerIndex)
            assertEquals(cfg.players.size, finalState.rankingOrder.size)
            assertTrue(finalState.players[finalState.winnerIndex!!].hasWon)
            assertTrue(finalState.moveHistory.isNotEmpty())
            assertTrue(finalState.moveHistory.last().type == MoveHistoryType.WINNER_DECLARED)

            // Verify Moshi serialization round-trip preserves matchStatus & moveHistory
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(GameState::class.java)
            val restored = adapter.fromJson(adapter.toJson(finalState))!!
            assertEquals(finalState.matchStatus, restored.matchStatus)
            assertEquals(finalState.moveHistory.size, restored.moveHistory.size)
        }
    }
}
