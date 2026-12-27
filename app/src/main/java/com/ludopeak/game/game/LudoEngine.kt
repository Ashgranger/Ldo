package com.ludopeak.game.game

import java.util.UUID
import kotlin.random.Random

/**
 * Pure, UI-independent Ludo game engine implementing all traditional rules:
 * - Roll of 6 required to release a token from home yard
 * - Dice results 1..6; rolling a 6 grants an extra turn
 * - Three consecutive 6s forfeit the current turn
 * - Exact dice roll required to reach center finish (progress 56)
 * - Capturing opponent(s) on non-safe main-track cells sends them home & grants an extra turn
 * - Finishing a token grants an extra turn (unless player wins)
 * - Safe cells (4 colored start squares + 4 star squares) prevent captures
 * - Auto-skip detection when no valid move exists
 * - Full ranking calculation & immutable GameState snapshots ready for online sync
 */
object LudoEngine {

    fun createNewGame(config: GameConfig): GameState {
        require(config.players.size in 2..4) { "Ludo requires 2 to 4 players." }
        require(config.players.map { it.color }.toSet().size == config.players.size) {
            "Each player must have a unique color."
        }
        val ordered = config.players.sortedBy { it.color.turnOrder }
        val players = ordered.map { setup ->
            PlayerState(
                color = setup.color,
                name = setup.name.trim().ifEmpty { setup.color.displayName },
                avatarId = setup.avatarId.coerceIn(0, 11),
                isAi = setup.isAi,
                aiDifficulty = setup.aiDifficulty,
                tokens = List(LudoConstants.TOKENS_PER_PLAYER) { TokenState(id = it, progress = -1) },
            )
        }
        return GameState(
            gameId = UUID.randomUUID().toString(),
            mode = config.mode,
            players = players,
            currentPlayerIndex = 0,
            phase = TurnPhase.WAIT_FOR_ROLL,
            matchStatus = MatchStatus.IN_PROGRESS,
            moveHistory = emptyList(),
            statusBanner = "${players[0].name}'s turn — Roll the dice!",
        )
    }

    /** Returns token IDs (0..3) that can legally move for the given player and dice value. */
    fun getValidMoves(player: PlayerState, diceValue: Int): List<Int> {
        if (diceValue !in 1..6) return emptyList()
        return player.tokens.filter { token ->
            when {
                token.isFinished -> false
                token.isInHome -> diceValue == 6
                else -> token.progress + diceValue <= LudoConstants.FINISH_PROGRESS
            }
        }.map { it.id }
    }

    /**
     * Roll the dice for the current player.
     * Pass [forcedValue] in unit tests to deterministically test every edge case.
     */
    fun rollDice(state: GameState, forcedValue: Int? = null, random: Random = Random.Default): EngineOutcome {
        if (state.isGameOver || state.phase != TurnPhase.WAIT_FOR_ROLL) {
            return EngineOutcome(state, emptyList())
        }

        val playerIdx = state.currentPlayerIndex
        val player = state.players.getOrNull(playerIdx) ?: return EngineOutcome(state, emptyList())
        if (player.hasWon) {
            val nextIdx = nextActivePlayerIndex(state.players, playerIdx)
            if (nextIdx == playerIdx) return EngineOutcome(state, emptyList())
            val skippedEvents = listOf(GameEvent.TurnChanged(playerIdx, nextIdx))
            val nextState = state.copy(
                currentPlayerIndex = nextIdx,
                phase = TurnPhase.WAIT_FOR_ROLL,
                validMoveTokenIds = emptyList(),
                consecutiveSixes = 0,
                extraTurnGranted = false,
                statusBanner = "${state.players[nextIdx].name}'s turn — Roll the dice!",
                updatedAtMillis = System.currentTimeMillis(),
            )
            return EngineOutcome(nextState, skippedEvents)
        }

        val dice = forcedValue?.also { require(it in 1..6) { "Dice must be 1..6" } }
            ?: random.nextInt(1, 7)

        val events = mutableListOf<GameEvent>()
        val historyAdditions = mutableListOf<MoveHistoryEntry>()

        val newConsecutiveSixes = if (dice == 6) state.consecutiveSixes + 1 else 0
        val updatedPlayer = if (dice == 6) {
            player.copy(sixesRolled = player.sixesRolled + 1)
        } else {
            player
        }
        val updatedPlayers = state.players.toMutableList().apply { set(playerIdx, updatedPlayer) }

        events += GameEvent.DiceRolled(playerIdx, dice, newConsecutiveSixes)
        historyAdditions += MoveHistoryEntry(
            turnNumber = state.turnNumber,
            playerIndex = playerIdx,
            playerName = player.name,
            playerColor = player.color,
            type = MoveHistoryType.DICE_ROLLED,
            diceValue = dice,
            description = "${player.name} rolled $dice",
        )

        // Classic rule: Three consecutive 6s forfeit the turn
        if (newConsecutiveSixes >= LudoConstants.MAX_CONSECUTIVE_SIXES) {
            events += GameEvent.TurnForfeitedThreeSixes(playerIdx)
            historyAdditions += MoveHistoryEntry(
                turnNumber = state.turnNumber,
                playerIndex = playerIdx,
                playerName = player.name,
                playerColor = player.color,
                type = MoveHistoryType.TURN_FORFEITED,
                diceValue = dice,
                description = "${player.name} rolled three 6s — turn forfeited",
            )
            val nextIdx = nextActivePlayerIndex(updatedPlayers, playerIdx)
            events += GameEvent.TurnChanged(playerIdx, nextIdx)
            val nextState = state.copy(
                players = updatedPlayers,
                currentPlayerIndex = nextIdx,
                phase = TurnPhase.WAIT_FOR_ROLL,
                lastDiceValue = dice,
                consecutiveSixes = 0,
                validMoveTokenIds = emptyList(),
                turnNumber = state.turnNumber + 1,
                extraTurnGranted = false,
                statusBanner = "Three 6s! ${player.name}'s turn skipped — ${updatedPlayers[nextIdx].name}'s turn!",
                moveHistory = appendHistory(state.moveHistory, historyAdditions),
                updatedAtMillis = System.currentTimeMillis(),
            )
            return EngineOutcome(nextState, events)
        }

        val validMoves = getValidMoves(updatedPlayer, dice)

        // Auto-skip if no legal move exists
        if (validMoves.isEmpty()) {
            events += GameEvent.TurnSkippedNoMove(playerIdx, dice)
            historyAdditions += MoveHistoryEntry(
                turnNumber = state.turnNumber,
                playerIndex = playerIdx,
                playerName = player.name,
                playerColor = player.color,
                type = MoveHistoryType.PLAYER_SKIPPED,
                diceValue = dice,
                description = "${player.name} had no legal moves for $dice",
            )
            val nextIdx = nextActivePlayerIndex(updatedPlayers, playerIdx)
            events += GameEvent.TurnChanged(playerIdx, nextIdx)
            val banner = if (updatedPlayer.homeCount == LudoConstants.TOKENS_PER_PLAYER && dice != 6) {
                "${player.name} rolled $dice (need 6). ${updatedPlayers[nextIdx].name}'s turn!"
            } else {
                "${player.name} rolled $dice — no moves. ${updatedPlayers[nextIdx].name}'s turn!"
            }
            val nextState = state.copy(
                players = updatedPlayers,
                currentPlayerIndex = nextIdx,
                phase = TurnPhase.WAIT_FOR_ROLL,
                lastDiceValue = dice,
                consecutiveSixes = 0,
                validMoveTokenIds = emptyList(),
                turnNumber = state.turnNumber + 1,
                extraTurnGranted = false,
                statusBanner = banner,
                moveHistory = appendHistory(state.moveHistory, historyAdditions),
                updatedAtMillis = System.currentTimeMillis(),
            )
            return EngineOutcome(nextState, events)
        }

        val prompt = when {
            validMoves.size == 1 && updatedPlayer.tokens[validMoves.first()].isInHome ->
                "${player.name} rolled 6! Tap your glowing token to leave home."
            dice == 6 -> "${player.name} rolled a 6! Choose a glowing token (extra turn!)."
            else -> "${player.name} rolled $dice — tap a glowing token to move."
        }

        val nextState = state.copy(
            players = updatedPlayers,
            phase = TurnPhase.WAIT_FOR_MOVE,
            lastDiceValue = dice,
            consecutiveSixes = newConsecutiveSixes,
            validMoveTokenIds = validMoves,
            extraTurnGranted = false,
            statusBanner = prompt,
            moveHistory = appendHistory(state.moveHistory, historyAdditions),
            updatedAtMillis = System.currentTimeMillis(),
        )
        return EngineOutcome(nextState, events)
    }

    /**
     * Move a validated token for the current player using [GameState.lastDiceValue].
     * Illegal moves are strictly ignored and return the unchanged state.
     */
    fun moveToken(state: GameState, tokenId: Int): EngineOutcome {
        if (state.isGameOver || state.phase != TurnPhase.WAIT_FOR_MOVE) {
            return EngineOutcome(state, emptyList())
        }
        val dice = state.lastDiceValue ?: return EngineOutcome(state, emptyList())
        if (dice !in 1..6 || tokenId !in state.validMoveTokenIds) {
            return EngineOutcome(state, emptyList())
        }

        val playerIdx = state.currentPlayerIndex
        val mutablePlayers = state.players.toMutableList()
        val player = mutablePlayers.getOrNull(playerIdx) ?: return EngineOutcome(state, emptyList())
        val token = player.tokens.getOrNull(tokenId) ?: return EngineOutcome(state, emptyList())
        if (token.isFinished) return EngineOutcome(state, emptyList())

        val fromProgress = token.progress
        val toProgress = if (token.isInHome) 0 else fromProgress + dice

        // Double-check legality
        if (token.isInHome && dice != 6) return EngineOutcome(state, emptyList())
        if (toProgress > LudoConstants.FINISH_PROGRESS) return EngineOutcome(state, emptyList())

        val events = mutableListOf<GameEvent>()
        val historyAdditions = mutableListOf<MoveHistoryEntry>()

        events += GameEvent.TokenSelected(playerIdx, tokenId, player.color)
        historyAdditions += MoveHistoryEntry(
            turnNumber = state.turnNumber,
            playerIndex = playerIdx,
            playerName = player.name,
            playerColor = player.color,
            type = MoveHistoryType.TOKEN_SELECTED,
            diceValue = dice,
            tokenId = tokenId,
            description = "${player.name} selected token #${tokenId + 1}",
        )

        val newTokens = player.tokens.toMutableList()
        newTokens[tokenId] = token.copy(progress = toProgress)

        var capturesDelta = 0
        var capturedAny = false
        var landedOnSafe = false
        var finishedToken = false

        if (fromProgress == -1 && toProgress == 0) {
            events += GameEvent.TokenReleased(playerIdx, tokenId, player.color)
            historyAdditions += MoveHistoryEntry(
                turnNumber = state.turnNumber,
                playerIndex = playerIdx,
                playerName = player.name,
                playerColor = player.color,
                type = MoveHistoryType.TOKEN_RELEASED,
                diceValue = dice,
                tokenId = tokenId,
                description = "${player.name} released token #${tokenId + 1} onto start square",
            )
            landedOnSafe = true
        } else if (toProgress == LudoConstants.FINISH_PROGRESS) {
            finishedToken = true
            events += GameEvent.TokenMoved(playerIdx, tokenId, player.color, fromProgress, toProgress, true)
            events += GameEvent.TokenFinished(playerIdx, tokenId, player.color)
            historyAdditions += MoveHistoryEntry(
                turnNumber = state.turnNumber,
                playerIndex = playerIdx,
                playerName = player.name,
                playerColor = player.color,
                type = MoveHistoryType.TOKEN_FINISHED,
                diceValue = dice,
                tokenId = tokenId,
                description = "${player.name}'s token #${tokenId + 1} reached Home!",
            )
        } else {
            val globalIdx = LudoBoardGeometry.toGlobalIndex(player.color, toProgress)
            landedOnSafe = globalIdx == null || globalIdx in LudoConstants.SAFE_GLOBAL_INDICES
            events += GameEvent.TokenMoved(playerIdx, tokenId, player.color, fromProgress, toProgress, landedOnSafe)
            historyAdditions += MoveHistoryEntry(
                turnNumber = state.turnNumber,
                playerIndex = playerIdx,
                playerName = player.name,
                playerColor = player.color,
                type = MoveHistoryType.TOKEN_MOVED,
                diceValue = dice,
                tokenId = tokenId,
                description = "${player.name} moved token #${tokenId + 1} from $fromProgress to $toProgress",
            )

            if (fromProgress <= LudoConstants.MAX_MAIN_TRACK_PROGRESS && toProgress in 51..55) {
                val laneStep = toProgress - LudoConstants.MAX_MAIN_TRACK_PROGRESS
                events += GameEvent.EnteredHomeLane(
                    playerIndex = playerIdx,
                    tokenId = tokenId,
                    color = player.color,
                    laneStep = laneStep,
                )
                historyAdditions += MoveHistoryEntry(
                    turnNumber = state.turnNumber,
                    playerIndex = playerIdx,
                    playerName = player.name,
                    playerColor = player.color,
                    type = MoveHistoryType.ENTERED_HOME_LANE,
                    diceValue = dice,
                    tokenId = tokenId,
                    description = "${player.name}'s token #${tokenId + 1} entered Home Lane step $laneStep",
                )
            }

            // Capture opponent token(s) on non-safe main-track squares (never own tokens)
            if (globalIdx != null && globalIdx !in LudoConstants.SAFE_GLOBAL_INDICES) {
                for (oppIdx in mutablePlayers.indices) {
                    if (oppIdx == playerIdx) continue
                    val opp = mutablePlayers[oppIdx]
                    val oppTokens = opp.tokens.toMutableList()
                    var oppModified = false
                    var oppCapturesTaken = 0
                    for (tIdx in oppTokens.indices) {
                        val ot = oppTokens[tIdx]
                        if (ot.isOnMainTrack) {
                            val oppGlobal = LudoBoardGeometry.toGlobalIndex(opp.color, ot.progress)
                            if (oppGlobal == globalIdx) {
                                oppTokens[tIdx] = ot.copy(progress = -1)
                                oppModified = true
                                oppCapturesTaken++
                                capturesDelta++
                                capturedAny = true
                                events += GameEvent.TokenCaptured(
                                    attackerIndex = playerIdx,
                                    victimIndex = oppIdx,
                                    victimTokenId = ot.id,
                                    victimColor = opp.color,
                                    globalCellIndex = globalIdx,
                                )
                                historyAdditions += MoveHistoryEntry(
                                    turnNumber = state.turnNumber,
                                    playerIndex = playerIdx,
                                    playerName = player.name,
                                    playerColor = player.color,
                                    type = MoveHistoryType.TOKEN_CAPTURED,
                                    diceValue = dice,
                                    tokenId = tokenId,
                                    description = "${player.name} captured ${opp.name}'s token #${ot.id + 1}",
                                )
                            }
                        }
                    }
                    if (oppModified) {
                        mutablePlayers[oppIdx] = opp.copy(
                            tokens = oppTokens,
                            timesCaptured = opp.timesCaptured + oppCapturesTaken,
                        )
                    }
                }
            }
        }

        val updatedPlayer = player.copy(
            tokens = newTokens,
            captures = player.captures + capturesDelta,
            movesMade = player.movesMade + 1,
        )
        mutablePlayers[playerIdx] = updatedPlayer

        // Victory check: first player to bring all 4 tokens home wins the crown!
        if (updatedPlayer.hasWon) {
            val ranking = computeRanking(mutablePlayers, winnerIndex = playerIdx)
            val rankedPlayers = mutablePlayers.mapIndexed { idx, p ->
                p.copy(finishRank = ranking.indexOf(idx) + 1)
            }
            events += GameEvent.GameOver(playerIdx, ranking)
            historyAdditions += MoveHistoryEntry(
                turnNumber = state.turnNumber,
                playerIndex = playerIdx,
                playerName = updatedPlayer.name,
                playerColor = updatedPlayer.color,
                type = MoveHistoryType.WINNER_DECLARED,
                diceValue = dice,
                tokenId = tokenId,
                description = "${updatedPlayer.name} won the match!",
            )
            val overState = state.copy(
                players = rankedPlayers,
                phase = TurnPhase.GAME_OVER,
                matchStatus = MatchStatus.FINISHED,
                validMoveTokenIds = emptyList(),
                extraTurnGranted = false,
                winnerIndex = playerIdx,
                rankingOrder = ranking,
                statusBanner = "${updatedPlayer.name} wins the Royal Crown!",
                moveHistory = appendHistory(state.moveHistory, historyAdditions),
                updatedAtMillis = System.currentTimeMillis(),
            )
            return EngineOutcome(overState, events)
        }

        // Determine whether an extra turn is awarded
        val extraReason: ExtraTurnReason? = when {
            finishedToken -> ExtraTurnReason.TOKEN_FINISHED
            capturedAny -> ExtraTurnReason.CAPTURED_OPPONENT
            dice == 6 -> ExtraTurnReason.ROLLED_SIX
            else -> null
        }

        if (extraReason != null) {
            events += GameEvent.ExtraTurn(playerIdx, extraReason)
            val banner = when (extraReason) {
                ExtraTurnReason.TOKEN_FINISHED -> "Token Home! Extra turn for ${updatedPlayer.name}!"
                ExtraTurnReason.CAPTURED_OPPONENT -> "Captured! Extra turn for ${updatedPlayer.name}!"
                ExtraTurnReason.ROLLED_SIX -> "Rolled a 6! Roll again, ${updatedPlayer.name}!"
            }
            historyAdditions += MoveHistoryEntry(
                turnNumber = state.turnNumber,
                playerIndex = playerIdx,
                playerName = updatedPlayer.name,
                playerColor = updatedPlayer.color,
                type = MoveHistoryType.EXTRA_TURN,
                diceValue = dice,
                description = "${updatedPlayer.name} earned an extra turn ($extraReason)",
            )
            val nextConsecutiveSixes = if (dice == 6) state.consecutiveSixes else 0
            val nextState = state.copy(
                players = mutablePlayers,
                phase = TurnPhase.WAIT_FOR_ROLL,
                validMoveTokenIds = emptyList(),
                consecutiveSixes = nextConsecutiveSixes,
                extraTurnGranted = true,
                statusBanner = banner,
                moveHistory = appendHistory(state.moveHistory, historyAdditions),
                updatedAtMillis = System.currentTimeMillis(),
            )
            return EngineOutcome(nextState, events)
        }

        val nextIdx = nextActivePlayerIndex(mutablePlayers, playerIdx)
        events += GameEvent.TurnChanged(playerIdx, nextIdx)
        val nextState = state.copy(
            players = mutablePlayers,
            currentPlayerIndex = nextIdx,
            phase = TurnPhase.WAIT_FOR_ROLL,
            consecutiveSixes = 0,
            validMoveTokenIds = emptyList(),
            turnNumber = state.turnNumber + 1,
            extraTurnGranted = false,
            statusBanner = "${mutablePlayers[nextIdx].name}'s turn — Roll the dice!",
            moveHistory = appendHistory(state.moveHistory, historyAdditions),
            updatedAtMillis = System.currentTimeMillis(),
        )
        return EngineOutcome(nextState, events)
    }

    /**
     * Computes a side-effect-free [MovePreview] describing exact destination, captures,
     * safe-cell landing, home-lane entry, finish status, and animation path.
     * Returns null if the move is not currently legal.
     */
    fun previewMove(state: GameState, tokenId: Int): MovePreview? {
        if (state.phase != TurnPhase.WAIT_FOR_MOVE) return null
        val dice = state.lastDiceValue ?: return null
        if (tokenId !in state.validMoveTokenIds) return null

        val playerIdx = state.currentPlayerIndex
        val player = state.players[playerIdx]
        val token = player.tokens.getOrNull(tokenId) ?: return null
        val fromProgress = token.progress
        val toProgress = if (token.isInHome) 0 else fromProgress + dice
        if (token.isInHome && dice != 6) return null
        if (toProgress > LudoConstants.FINISH_PROGRESS) return null

        val releases = fromProgress == -1 && toProgress == 0
        val entersLane = fromProgress <= LudoConstants.MAX_MAIN_TRACK_PROGRESS && toProgress in 51..55
        val finishes = toProgress == LudoConstants.FINISH_PROGRESS
        val destGlobal = LudoBoardGeometry.toGlobalIndex(player.color, toProgress)
        val landsSafe = releases || finishes || destGlobal == null || destGlobal in LudoConstants.SAFE_GLOBAL_INDICES

        val captures = mutableListOf<Pair<Int, Int>>()
        if (!releases && !finishes && destGlobal != null && destGlobal !in LudoConstants.SAFE_GLOBAL_INDICES) {
            state.players.forEachIndexed { oppIdx, opp ->
                if (oppIdx != playerIdx) {
                    opp.tokens.forEach { ot ->
                        if (ot.isOnMainTrack && LudoBoardGeometry.toGlobalIndex(opp.color, ot.progress) == destGlobal) {
                            captures += (oppIdx to ot.id)
                        }
                    }
                }
            }
        }

        val extraTurn = finishes || captures.isNotEmpty() || dice == 6
        val path = LudoBoardGeometry.getStepPath(player.color, tokenId, fromProgress, toProgress)

        return MovePreview(
            playerIndex = playerIdx,
            tokenId = tokenId,
            fromProgress = fromProgress,
            toProgress = toProgress,
            releasesFromHome = releases,
            entersHomeLane = entersLane,
            finishesToken = finishes,
            landsOnSafeCell = landsSafe,
            capturedTargets = captures,
            grantsExtraTurn = extraTurn,
            stepPath = path,
        )
    }

    /** Returns previews for all currently valid token moves in order. */
    fun previewAllValidMoves(state: GameState): List<MovePreview> =
        state.validMoveTokenIds.mapNotNull { previewMove(state, it) }

    /** Compute final ranking order (indices of players), placing winner first then by finished tokens & progress. */
    fun computeRanking(players: List<PlayerState>, winnerIndex: Int): List<Int> {
        val others = players.indices.filter { it != winnerIndex }
            .sortedWith(
                compareByDescending<Int> { players[it].finishedCount }
                    .thenByDescending { players[it].totalProgressScore }
                    .thenByDescending { players[it].captures }
            )
        return listOf(winnerIndex) + others
    }

    private fun nextActivePlayerIndex(players: List<PlayerState>, currentIdx: Int): Int {
        if (players.size <= 1) return currentIdx
        for (offset in 1..players.size) {
            val candidate = (currentIdx + offset) % players.size
            if (!players[candidate].hasWon) return candidate
        }
        return currentIdx
    }

    private fun appendHistory(
        existing: List<MoveHistoryEntry>,
        additions: List<MoveHistoryEntry>,
    ): List<MoveHistoryEntry> = (existing + additions).takeLast(LudoConstants.MAX_MOVE_HISTORY)
}
