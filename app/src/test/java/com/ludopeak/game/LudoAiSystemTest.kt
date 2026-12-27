package com.ludopeak.game

import com.ludopeak.game.data.AnimationSpeed
import com.ludopeak.game.game.AiDecisionTag
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameConfig
import com.ludopeak.game.game.GameEvent
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.LudoAiEngine
import com.ludopeak.game.game.LudoBoardGeometry
import com.ludopeak.game.game.LudoEngine
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.game.PlayerState
import com.ludopeak.game.game.TokenState
import com.ludopeak.game.game.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LudoAiSystemTest {

    private fun buildState(
        players: List<PlayerState>,
        currentIdx: Int,
        dice: Int,
        phase: TurnPhase = TurnPhase.WAIT_FOR_MOVE,
        consecutiveSixes: Int = 0,
    ): GameState {
        val valid = if (phase == TurnPhase.WAIT_FOR_MOVE) {
            LudoEngine.getValidMoves(players[currentIdx], dice)
        } else {
            emptyList()
        }
        return GameState(
            gameId = "ai-test",
            mode = GameMode.COMPUTER,
            players = players,
            currentPlayerIndex = currentIdx,
            phase = phase,
            lastDiceValue = dice,
            consecutiveSixes = consecutiveSixes,
            validMoveTokenIds = valid,
        )
    }

    @Test
    fun `medium and hard AI choose capture over plain advance`() {
        // RED token 0 at progress 10 (global 10); GREEN token 0 at progress 0? Wait, 13 is safe.
        // Put GREEN token 0 at progress 1 (global 14). Roll 4 for RED token 0 -> global 14 (non-safe capture!)
        val red = PlayerState(
            color = PlayerColor.RED,
            name = "Red Bot",
            isAi = true,
            tokens = listOf(
                TokenState(0, progress = 10), // lands on global 14 -> CAPTURES GREEN
                TokenState(1, progress = 2),  // plain advance to 6
                TokenState(2, progress = -1),
                TokenState(3, progress = -1),
            ),
        )
        val green = PlayerState(
            color = PlayerColor.GREEN,
            name = "Green",
            isAi = true,
            tokens = listOf(
                TokenState(0, progress = 1), // global 14 (vulnerable)
                TokenState(1, progress = -1),
                TokenState(2, progress = -1),
                TokenState(3, progress = -1),
            ),
        )
        val state = buildState(listOf(red, green), currentIdx = 0, dice = 4)

        val medPick = LudoAiEngine.chooseMove(state, AiDifficulty.MEDIUM, Random(42))
        val hardPick = LudoAiEngine.chooseMove(state, AiDifficulty.HARD, Random(42))
        assertEquals(0, medPick)
        assertEquals(0, hardPick)
        val hardEval = LudoAiEngine.evaluateMoves(state, AiDifficulty.HARD, Random(42)).first { it.tokenId == 0 }
        assertEquals(AiDecisionTag.CAPTURE, hardEval.tag)
    }

    @Test
    fun `hard AI prioritizes capturing higher-progress opponent token`() {
        // RED token 0 at progress 10 -> roll 4 lands on global 14 (BLUE progress 27 -> far along!)
        // RED token 1 at progress 28 -> roll 4 lands on global 32 (GREEN progress 19 -> less far along)
        // Verify exact global indices first:
        // RED start=0, prog 10 -> 10, +4 = 14 (BLUE start=39 -> prog (14-39+52)%52 = 27)
        // RED start=0, prog 28 -> 28, +4 = 32 (GREEN start=13 -> prog (32-13+52)%52 = 19)
        val red = PlayerState(
            color = PlayerColor.RED,
            name = "Hard Red",
            isAi = true,
            aiDifficulty = AiDifficulty.HARD,
            tokens = listOf(
                TokenState(0, progress = 10),
                TokenState(1, progress = 28),
                TokenState(2, progress = -1),
                TokenState(3, progress = -1),
            ),
        )
        val green = PlayerState(
            color = PlayerColor.GREEN,
            name = "Green",
            tokens = listOf(
                TokenState(0, progress = 19), // global 32
                TokenState(1, progress = -1),
                TokenState(2, progress = -1),
                TokenState(3, progress = -1),
            ),
        )
        val blue = PlayerState(
            color = PlayerColor.BLUE,
            name = "Blue",
            tokens = listOf(
                TokenState(0, progress = 27), // global 14 (higher progress!)
                TokenState(1, progress = -1),
                TokenState(2, progress = -1),
                TokenState(3, progress = -1),
            ),
        )
        val state = buildState(listOf(red, green, blue), currentIdx = 0, dice = 4)
        assertEquals(14, LudoBoardGeometry.toGlobalIndex(PlayerColor.BLUE, 27))
        assertEquals(32, LudoBoardGeometry.toGlobalIndex(PlayerColor.GREEN, 19))

        val evals = LudoAiEngine.evaluateMoves(state, AiDifficulty.HARD, Random(7))
        val capHigh = evals.first { it.tokenId == 0 }
        val capLow = evals.first { it.tokenId == 1 }
        assertTrue(capHigh.score > capLow.score)
    }

    @Test
    fun `medium and hard AI always prioritize winning finishing move`() {
        val red = PlayerState(
            color = PlayerColor.RED,
            name = "Red",
            isAi = true,
            tokens = listOf(
                TokenState(0, progress = 56),
                TokenState(1, progress = 56),
                TokenState(2, progress = 56),
                TokenState(3, progress = 53), // roll 3 -> WIN MATCH
            ),
        )
        val yellow = PlayerState(
            color = PlayerColor.YELLOW,
            name = "Yellow",
            isAi = true,
            tokens = List(4) { TokenState(it, progress = 10) },
        )
        val state = buildState(listOf(red, yellow), currentIdx = 0, dice = 3)

        assertEquals(3, LudoAiEngine.chooseMove(state, AiDifficulty.MEDIUM, Random(1)))
        assertEquals(3, LudoAiEngine.chooseMove(state, AiDifficulty.HARD, Random(1)))
        val winEval = LudoAiEngine.evaluateMoves(state, AiDifficulty.HARD, Random(1)).first()
        assertEquals(AiDecisionTag.WIN_MATCH, winEval.tag)
    }

    @Test
    fun `hard AI escapes immediate threat instead of moving safe token into danger`() {
        // YELLOW token 0 at progress 15 (global 41) threatened by BLUE token at global 39 (dist 2).
        // Wait: global 39 is BLUE's start square (safe), still legal to capture FROM it!
        // With dice = 6, YELLOW token 0 moves 41 -> 47 (star SAFE SQUARE!)
        // YELLOW token 1 is at progress 4 (global 30); +6 = 36 (unsafe, threatened if opp behind)
        val yellow = PlayerState(
            color = PlayerColor.YELLOW,
            name = "Hard Yellow",
            isAi = true,
            aiDifficulty = AiDifficulty.HARD,
            tokens = listOf(
                TokenState(0, progress = 15), // global 41 -> +6 = 47 (star safe!)
                TokenState(1, progress = 4),  // global 30 -> +6 = 36
                TokenState(2, progress = -1),
                TokenState(3, progress = -1),
            ),
        )
        val blue = PlayerState(
            color = PlayerColor.BLUE,
            name = "Blue",
            tokens = listOf(
                TokenState(0, progress = 0), // global 39 (2 behind YELLOW token 0)
                TokenState(1, progress = -1),
                TokenState(2, progress = -1),
                TokenState(3, progress = -1),
            ),
        )
        val state = buildState(listOf(yellow, blue), currentIdx = 0, dice = 6)
        val pick = LudoAiEngine.chooseMove(state, AiDifficulty.HARD, Random(3))
        assertEquals(0, pick)
    }

    @Test
    fun `easy AI returns varied legal moves and never picks illegal token`() {
        val red = PlayerState(
            color = PlayerColor.RED,
            name = "Easy Red",
            isAi = true,
            aiDifficulty = AiDifficulty.EASY,
            tokens = listOf(
                TokenState(0, progress = -1),
                TokenState(1, progress = 5),
                TokenState(2, progress = 12),
                TokenState(3, progress = 56), // finished (illegal!)
            ),
        )
        val blue = PlayerState(color = PlayerColor.BLUE, name = "Blue", isAi = true)
        val state = buildState(listOf(red, blue), currentIdx = 0, dice = 6)

        val picks = (1..40).mapNotNull { seed ->
            LudoAiEngine.chooseMove(state, AiDifficulty.EASY, Random(seed))
        }.toSet()

        assertTrue("Easy AI should never pick finished token 3", 3 !in picks)
        assertTrue("Easy AI should produce varied moves across seeds", picks.size >= 2)
    }

    @Test
    fun `no valid moves returns null cleanly`() {
        val red = PlayerState(
            color = PlayerColor.RED,
            name = "Red",
            isAi = true,
            tokens = listOf(
                TokenState(0, progress = -1),
                TokenState(1, progress = -1),
                TokenState(2, progress = -1),
                TokenState(3, progress = 55), // needs exact 1
            ),
        )
        val green = PlayerState(color = PlayerColor.GREEN, name = "Green", isAi = true)
        val state = buildState(listOf(red, green), currentIdx = 0, dice = 4)

        AiDifficulty.entries.forEach { diff ->
            assertNull(LudoAiEngine.chooseMove(state, diff, Random(10)))
        }
    }

    @Test
    fun `simulated matches complete cleanly for all player counts and colors with zero illegal moves`() {
        val configs = listOf(
            // 1v1
            GameConfig(
                GameMode.COMPUTER,
                listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Bot1", isAi = true, aiDifficulty = AiDifficulty.EASY),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Bot2", isAi = true, aiDifficulty = AiDifficulty.HARD),
                ),
            ),
            // 1v2 (3 players)
            GameConfig(
                GameMode.COMPUTER,
                listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Bot1", isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
                    PlayerSetupConfig(PlayerColor.GREEN, "Bot2", isAi = true, aiDifficulty = AiDifficulty.EASY),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Bot3", isAi = true, aiDifficulty = AiDifficulty.HARD),
                ),
            ),
            // 1v3 (4 players, all colors)
            GameConfig(
                GameMode.COMPUTER,
                listOf(
                    PlayerSetupConfig(PlayerColor.RED, "R", isAi = true, aiDifficulty = AiDifficulty.EASY),
                    PlayerSetupConfig(PlayerColor.GREEN, "G", isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Y", isAi = true, aiDifficulty = AiDifficulty.HARD),
                    PlayerSetupConfig(PlayerColor.BLUE, "B", isAi = true, aiDifficulty = AiDifficulty.HARD),
                ),
            ),
        )

        configs.forEachIndexed { cIdx, config ->
            val rng = Random(100 + cIdx * 31)
            var state = LudoEngine.createNewGame(config)
            var steps = 0
            var sawExtraTurn = false
            var sawThreeSixesOrSkip = false
            while (!state.isGameOver && steps < 4000) {
                steps++
                when (state.phase) {
                    TurnPhase.WAIT_FOR_ROLL -> {
                        val out = LudoEngine.rollDice(state, random = rng)
                        assertTrue("rollDice must emit events", out.events.isNotEmpty())
                        if (out.events.any { it is GameEvent.TurnForfeitedThreeSixes || it is GameEvent.TurnSkippedNoMove }) {
                            sawThreeSixesOrSkip = true
                        }
                        state = out.state
                    }
                    TurnPhase.WAIT_FOR_MOVE -> {
                        val ai = state.currentPlayer
                        val choice = LudoAiEngine.chooseMove(state, ai.aiDifficulty, rng)
                        assertNotNull("AI must pick a move when WAIT_FOR_MOVE", choice)
                        assertTrue("AI pick must be legal", choice!! in state.validMoveTokenIds)
                        val out = LudoEngine.moveToken(state, choice)
                        assertTrue("moveToken must emit events", out.events.isNotEmpty())
                        if (out.events.any { it is GameEvent.ExtraTurn }) {
                            sawExtraTurn = true
                        }
                        state = out.state
                    }
                    TurnPhase.GAME_OVER -> break
                }
            }
            assertTrue("Match $cIdx must finish cleanly (steps=$steps)", state.isGameOver)
            assertNotNull(state.winnerIndex)
            assertEquals(config.players.size, state.rankingOrder.size)
            assertTrue(sawExtraTurn)
            assertTrue(sawThreeSixesOrSkip)
        }
    }

    @Test
    fun `hard AI outperforms easy AI across simulated tournament`() {
        var hardWins = 0
        var easyWins = 0
        val games = 40

        for (i in 0 until games) {
            // Alternate colors so turn-order advantage cancels out fairly
            val hardColor = if (i % 2 == 0) PlayerColor.RED else PlayerColor.YELLOW
            val easyColor = if (i % 2 == 0) PlayerColor.YELLOW else PlayerColor.RED
            val config = GameConfig(
                mode = GameMode.COMPUTER,
                players = listOf(
                    PlayerSetupConfig(hardColor, "Hard", isAi = true, aiDifficulty = AiDifficulty.HARD),
                    PlayerSetupConfig(easyColor, "Easy", isAi = true, aiDifficulty = AiDifficulty.EASY),
                ),
            )
            val rng = Random(1000 + i)
            var state = LudoEngine.createNewGame(config)
            var steps = 0
            while (!state.isGameOver && steps < 4000) {
                steps++
                state = when (state.phase) {
                    TurnPhase.WAIT_FOR_ROLL -> LudoEngine.rollDice(state, random = rng).state
                    TurnPhase.WAIT_FOR_MOVE -> {
                        val pick = LudoAiEngine.chooseMove(state, state.currentPlayer.aiDifficulty, rng)!!
                        LudoEngine.moveToken(state, pick).state
                    }
                    TurnPhase.GAME_OVER -> state
                }
            }
            assertTrue(state.isGameOver)
            val winner = state.players[state.winnerIndex!!]
            if (winner.aiDifficulty == AiDifficulty.HARD) hardWins++ else easyWins++
        }

        // Hard should clearly outperform Easy while remaining beatable (not 100% deterministic shutout)
        assertTrue("Expected Hard ($hardWins) > Easy ($easyWins)", hardWins > easyWins)
        assertTrue("Expected Easy to still win at least occasionally across $games games (won $easyWins)", easyWins >= 1)
    }

    @Test
    fun `thinking delays stay responsive and scale by personality and speed`() {
        val easyNormal = LudoAiEngine.thinkingDelayMs(AiDifficulty.EASY, AnimationSpeed.NORMAL, isMovePhase = true, random = Random(1))
        val hardNormal = LudoAiEngine.thinkingDelayMs(AiDifficulty.HARD, AnimationSpeed.NORMAL, isMovePhase = true, random = Random(1))
        val hardFast = LudoAiEngine.thinkingDelayMs(AiDifficulty.HARD, AnimationSpeed.FAST, isMovePhase = true, random = Random(1))

        assertTrue(hardNormal > easyNormal)
        assertTrue(hardFast < hardNormal)
        assertTrue(hardNormal <= 780L)
        assertNotEquals(
            LudoAiEngine.reactionForOutcome(AiDifficulty.EASY, captured = true),
            LudoAiEngine.reactionForOutcome(AiDifficulty.HARD, captured = true),
        )
        assertFalse(LudoAiEngine.reactionForOutcome(AiDifficulty.MEDIUM, finished = true).isNullOrBlank())
    }
}
