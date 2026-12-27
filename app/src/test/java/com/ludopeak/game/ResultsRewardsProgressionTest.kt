package com.ludopeak.game

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.data.LocalGuestRepository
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
import com.ludopeak.game.game.formatMatchDuration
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
class ResultsRewardsProgressionTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("ludo_kingdom_local_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private fun finishedState(
        mode: GameMode = GameMode.COMPUTER,
        players: List<PlayerSetupConfig>,
        winnerIndex: Int,
        gameId: String = java.util.UUID.randomUUID().toString(),
        startedAtMillis: Long = 1_000_000L,
        turns: Int = 24,
        capturesByIdx: Map<Int, Int> = emptyMap(),
        timesCapturedByIdx: Map<Int, Int> = emptyMap(),
        sixesByIdx: Map<Int, Int> = emptyMap(),
        finishedByIdx: Map<Int, Int> = emptyMap(),
    ): GameState {
        val base = LudoEngine.createNewGame(GameConfig(mode, players))
        val updatedPlayers = base.players.mapIndexed { idx, p ->
            val finishedCount = finishedByIdx[idx] ?: if (idx == winnerIndex) 4 else 1
            val tokens = List(4) { tIdx ->
                TokenState(id = tIdx, progress = if (tIdx < finishedCount) 56 else 10 + tIdx)
            }
            p.copy(
                tokens = tokens,
                captures = capturesByIdx[idx] ?: 0,
                timesCaptured = timesCapturedByIdx[idx] ?: 0,
                sixesRolled = sixesByIdx[idx] ?: 0,
                finishRank = if (idx == winnerIndex) 1 else null,
            )
        }
        val ranking = LudoEngine.computeRanking(updatedPlayers, winnerIndex)
        val ranked = updatedPlayers.mapIndexed { idx, p ->
            p.copy(finishRank = ranking.indexOf(idx) + 1)
        }
        return base.copy(
            gameId = gameId,
            players = ranked,
            phase = TurnPhase.GAME_OVER,
            matchStatus = MatchStatus.FINISHED,
            winnerIndex = winnerIndex,
            rankingOrder = ranking,
            turnNumber = turns,
            startedAtMillis = startedAtMillis,
            statusBanner = "${ranked[winnerIndex].name} wins!",
        )
    }

    @Test
    fun humanWinVsHardMultiAi_unlocksExpectedAchievementsAndLevelsUp() {
        val vm = LudoViewModel(app)
        val initialCoins = vm.uiState.value.profile.coins
        val state = finishedState(
            mode = GameMode.COMPUTER,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Hero", avatarId = 5, isAi = false),
                PlayerSetupConfig(PlayerColor.GREEN, "Bot A", avatarId = 2, isAi = true, AiDifficulty.MEDIUM),
                PlayerSetupConfig(PlayerColor.YELLOW, "Bot B", avatarId = 3, isAi = true, AiDifficulty.HARD),
                PlayerSetupConfig(PlayerColor.BLUE, "Bot C", avatarId = 4, isAi = true, AiDifficulty.HARD),
            ),
            winnerIndex = 0,
            startedAtMillis = 100_000L,
            turns = 32,
            capturesByIdx = mapOf(0 to 2),
            timesCapturedByIdx = mapOf(0 to 0), // Flawless victory!
            sixesByIdx = mapOf(0 to 5),
        )

        val result = vm.recordCompletedMatch(state, nowMillis = 285_000L)
        assertNotNull(result)
        val (summary, unlocked) = result!!

        assertTrue(summary.humanWon)
        assertFalse(summary.isLocalMatch)
        assertEquals("Hero", summary.winnerName)
        assertEquals(5, summary.winnerAvatarId)
        assertEquals(PlayerColor.RED, summary.winnerColor)
        assertEquals(185L, summary.durationSeconds)
        assertEquals(32, summary.totalTurns)
        assertEquals(4, summary.players.size)
        assertTrue("Expected Level Up after multi-achievement win", summary.leveledUp)
        assertTrue(summary.levelAfter > summary.levelBefore)

        val ids = vm.uiState.value.stats.unlockedAchievementIds
        assertTrue("first_crown" in ids)
        assertTrue("first_capture" in ids)
        assertTrue("finish_all_four" in ids)
        assertTrue("flawless_win" in ids)
        assertTrue("beat_multi_ai" in ids)
        assertTrue("strategist" in ids)
        assertTrue(unlocked.isNotEmpty())
        assertTrue(vm.uiState.value.profile.coins > initialCoins + summary.coinsEarned)
        assertEquals(1, vm.uiState.value.stats.gamesWon)
        assertEquals(0, vm.uiState.value.stats.gamesLost)
        assertEquals(1, vm.uiState.value.stats.flawlessWins)
        assertEquals(1, vm.uiState.value.stats.multiAiWins)
        assertEquals(1, vm.uiState.value.stats.currentWinStreak)
        assertEquals(1, vm.uiState.value.stats.bestWinStreak)
    }

    @Test
    fun humanLossVsAi_recordsLossResetsStreakAndDoesNotUnlockFlawlessOrWinAchievements() {
        val vm = LudoViewModel(app)
        val winState = finishedState(
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Hero", isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, "Bot", isAi = true, aiDifficulty = AiDifficulty.EASY),
            ),
            winnerIndex = 0,
            timesCapturedByIdx = mapOf(0 to 1), // Not flawless
        )
        vm.recordCompletedMatch(winState, nowMillis = 1_060_000L)
        assertEquals(1, vm.uiState.value.stats.currentWinStreak)
        assertEquals(0, vm.uiState.value.stats.flawlessWins)

        val lossState = finishedState(
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Hero", isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, "Bot", isAi = true, aiDifficulty = AiDifficulty.EASY),
            ),
            winnerIndex = 1,
            finishedByIdx = mapOf(0 to 2, 1 to 4),
        )
        val lossResult = vm.recordCompletedMatch(lossState, nowMillis = 1_120_000L)!!
        val summary = lossResult.first

        assertFalse(summary.humanWon)
        assertEquals("DEFEAT", summary.resultLabel)
        assertEquals(2, vm.uiState.value.stats.gamesPlayed)
        assertEquals(1, vm.uiState.value.stats.gamesWon)
        assertEquals(1, vm.uiState.value.stats.gamesLost)
        assertEquals(50, vm.uiState.value.stats.winRatePercent)
        assertEquals(0, vm.uiState.value.stats.currentWinStreak)
        assertEquals(1, vm.uiState.value.stats.bestWinStreak)
    }

    @Test
    fun localMultiplayer2_3_4Players_preserveRankingsAndDoNotMutateAiWinLossCounters() {
        val vm = LudoViewModel(app)
        listOf(2, 3, 4).forEach { count ->
            val colors = PlayerColor.entries.take(count)
            val players = colors.mapIndexed { idx, c ->
                PlayerSetupConfig(c, "Local $idx", avatarId = idx, isAi = false)
            }
            val localState = finishedState(
                mode = GameMode.LOCAL,
                players = players,
                winnerIndex = count - 1,
            )
            val summary = vm.recordCompletedMatch(localState, nowMillis = 1_100_000L + count * 1000L)!!.first
            assertTrue(summary.isLocalMatch)
            assertEquals("LOCAL MATCH", summary.resultLabel)
            assertEquals(count, summary.players.size)
            assertEquals(1, summary.players.first().rank)
            assertEquals("Local ${count - 1}", summary.winnerName)
        }

        val stats = vm.uiState.value.stats
        assertEquals(3, stats.localGamesPlayed)
        assertEquals(0, stats.gamesWon)
        assertEquals(0, stats.gamesLost)
        assertEquals(GameMode.LOCAL.label, stats.favoriteGameMode)
        assertTrue("party_host" in stats.unlockedAchievementIds)
    }

    @Test
    fun duplicateMatchRecording_awardsCoinsXpStatsAndHistoryOnlyOnce() {
        val vm = LudoViewModel(app)
        val sameMatchId = "match-dup-check-123"
        val finished = finishedState(
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Hero", isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, "Bot", isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
            ),
            winnerIndex = 0,
            gameId = sameMatchId,
            capturesByIdx = mapOf(0 to 1),
        )

        val first = vm.recordCompletedMatch(finished, nowMillis = 1_050_000L)
        assertNotNull(first)
        val coinsAfterFirst = vm.uiState.value.profile.coins
        val xpAfterFirst = vm.uiState.value.stats.totalXp
        val matchesAfterFirst = vm.uiState.value.stats.recentMatches.size
        val gamesAfterFirst = vm.uiState.value.stats.gamesPlayed

        // Attempt to record the exact same completed match again
        val second = vm.recordCompletedMatch(finished, nowMillis = 1_090_000L)
        assertNotNull(second)
        assertTrue(second!!.second.isEmpty())
        assertEquals(coinsAfterFirst, vm.uiState.value.profile.coins)
        assertEquals(xpAfterFirst, vm.uiState.value.stats.totalXp)
        assertEquals(matchesAfterFirst, vm.uiState.value.stats.recentMatches.size)
        assertEquals(gamesAfterFirst, vm.uiState.value.stats.gamesPlayed)
        assertEquals(1, vm.uiState.value.stats.processedMatchIds.count { it == sameMatchId })
    }

    @Test
    fun dailyReward_cannotBeClaimedTwiceOnSameDay() {
        val vm = LudoViewModel(app)
        val startCoins = vm.uiState.value.profile.coins

        vm.claimDailyReward()
        val afterFirstClaim = vm.uiState.value.profile.coins
        assertTrue(afterFirstClaim > startCoins)
        assertFalse(vm.uiState.value.canClaimDaily)

        // Second claim attempt same day must do nothing
        vm.claimDailyReward()
        assertEquals(afterFirstClaim, vm.uiState.value.profile.coins)
        assertEquals(1, vm.uiState.value.profile.totalDailyClaims)
    }

    @Test
    fun interruptedOrUnfinishedMatch_awardsZeroCompletionRewards() {
        val vm = LudoViewModel(app)
        val startCoins = vm.uiState.value.profile.coins
        val unfinished = LudoEngine.createNewGame(
            GameConfig(
                mode = GameMode.COMPUTER,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Hero", isAi = false),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Bot", isAi = true, aiDifficulty = AiDifficulty.EASY),
                ),
            ),
        )
        assertNull(vm.recordCompletedMatch(unfinished))

        // Start a real match and exit home before finishing
        vm.startQuickPlay()
        vm.goHomeFromBoard()

        assertEquals(startCoins, vm.uiState.value.profile.coins)
        assertEquals(0, vm.uiState.value.stats.gamesPlayed)
        assertEquals(0, vm.uiState.value.stats.totalXp)
        assertTrue(vm.uiState.value.stats.recentMatches.isEmpty())
    }

    @Test
    fun milestones_win5_win10_play25_unlockAtExactThresholds() {
        val vm = LudoViewModel(app)
        val players = listOf(
            PlayerSetupConfig(PlayerColor.RED, "Hero", isAi = false),
            PlayerSetupConfig(PlayerColor.YELLOW, "Bot", isAi = true, aiDifficulty = AiDifficulty.EASY),
        )

        repeat(4) {
            vm.recordCompletedMatch(finishedState(players = players, winnerIndex = 0))
        }
        assertFalse("win_5" in vm.uiState.value.stats.unlockedAchievementIds)

        vm.recordCompletedMatch(finishedState(players = players, winnerIndex = 0))
        assertTrue("win_5" in vm.uiState.value.stats.unlockedAchievementIds)
        assertFalse("win_10" in vm.uiState.value.stats.unlockedAchievementIds)

        repeat(5) {
            vm.recordCompletedMatch(finishedState(players = players, winnerIndex = 0))
        }
        assertTrue("win_10" in vm.uiState.value.stats.unlockedAchievementIds)
        assertFalse("play_25" in vm.uiState.value.stats.unlockedAchievementIds)

        repeat(15) {
            vm.recordCompletedMatch(finishedState(players = players, winnerIndex = 1))
        }
        assertEquals(25, vm.uiState.value.stats.gamesPlayed)
        assertTrue("play_25" in vm.uiState.value.stats.unlockedAchievementIds)
    }

    @Test
    fun engineCapture_incrementsVictimTimesCaptured() {
        val base = LudoEngine.createNewGame(
            GameConfig(
                mode = GameMode.LOCAL,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "P1", isAi = false),
                    PlayerSetupConfig(PlayerColor.GREEN, "P2", isAi = false),
                ),
            ),
        )
        // RED global index 15 is progress 15; GREEN startIndex is 13, so global 15 is GREEN progress 2 (non-safe!)
        val readyToCapture = base.copy(
            currentPlayerIndex = 0,
            phase = TurnPhase.WAIT_FOR_MOVE,
            lastDiceValue = 3,
            validMoveTokenIds = listOf(0),
            players = listOf(
                base.players[0].copy(tokens = listOf(TokenState(0, 12), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1))),
                base.players[1].copy(tokens = listOf(TokenState(0, 2), TokenState(1, -1), TokenState(2, -1), TokenState(3, -1))),
            ),
        )

        val outcome = LudoEngine.moveToken(readyToCapture, tokenId = 0)
        assertEquals(1, outcome.state.players[0].captures)
        assertEquals(1, outcome.state.players[1].timesCaptured)
        assertEquals(-1, outcome.state.players[1].tokens[0].progress)
    }

    @Test
    fun statsAndMatchHistory_persistAcrossRepositoryRestart() {
        val vm1 = LudoViewModel(app)
        val match = finishedState(
            mode = GameMode.QUICK_PLAY,
            players = listOf(
                PlayerSetupConfig(PlayerColor.RED, "Hero", avatarId = 7, isAi = false),
                PlayerSetupConfig(PlayerColor.YELLOW, "Bot", avatarId = 1, isAi = true, AiDifficulty.MEDIUM),
            ),
            winnerIndex = 0,
            gameId = "persist-match-01",
            startedAtMillis = 10_000L,
            turns = 19,
            capturesByIdx = mapOf(0 to 1),
        )
        vm1.recordCompletedMatch(match, nowMillis = 85_000L)
        val savedCoins = vm1.uiState.value.profile.coins
        val savedXp = vm1.uiState.value.stats.totalXp
        val savedLevel = vm1.uiState.value.stats.level

        val vm2 = LudoViewModel(app)
        assertEquals(savedCoins, vm2.uiState.value.profile.coins)
        assertEquals(savedXp, vm2.uiState.value.stats.totalXp)
        assertEquals(savedLevel, vm2.uiState.value.stats.level)
        assertEquals(1, vm2.uiState.value.stats.recentMatches.size)
        assertEquals(GameMode.QUICK_PLAY.label, vm2.uiState.value.stats.favoriteGameMode)
        val reloadedMatch = vm2.uiState.value.stats.recentMatches.first()
        assertEquals("persist-match-01", reloadedMatch.matchId)
        assertEquals(75L, reloadedMatch.durationSeconds)
        assertEquals(7, reloadedMatch.winnerAvatarId)
        assertTrue("persist-match-01" in vm2.uiState.value.stats.processedMatchIds)

        // Ensure duplicate award guard also survives cold restart!
        vm2.recordCompletedMatch(match, nowMillis = 99_000L)
        assertEquals(savedCoins, vm2.uiState.value.profile.coins)
        assertEquals(1, vm2.uiState.value.stats.gamesPlayed)
    }

    @Test
    fun formatMatchDuration_formatsSecondsMinutesAndHours() {
        assertEquals("45s", formatMatchDuration(45))
        assertEquals("2m 05s", formatMatchDuration(125))
        assertEquals("1h 05m", formatMatchDuration(3900))
        assertEquals("0s", formatMatchDuration(-10))
    }
}
