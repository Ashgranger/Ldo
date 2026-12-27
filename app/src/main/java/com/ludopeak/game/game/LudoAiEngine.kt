package com.ludopeak.game.game

import com.ludopeak.game.data.AnimationSpeed
import kotlin.random.Random

/** Scored evaluation of one legal candidate move for debugging, testing, and AI personality cues. */
data class AiMoveEvaluation(
    val tokenId: Int,
    val score: Double,
    val preview: MovePreview,
    val tag: AiDecisionTag,
)

enum class AiDecisionTag(val reaction: String?) {
    WIN_MATCH("VICTORY!"),
    FINISH_TOKEN("HOME!"),
    CAPTURE("GOTCHA!"),
    RELEASE_HOME("LET'S GO!"),
    HOME_LANE("SAFE LANE!"),
    ESCAPE_DANGER("PHEW!"),
    SAFE_SQUARE("SAFE!"),
    CHASE("HUNTING!"),
    ADVANCE(null),
    RANDOM(null),
}

/**
 * Intelligent, fair, rule-compliant AI move evaluator for Easy, Medium, and Hard difficulties.
 *
 * Uses strictly information visible in the current [GameState] (never peeks at future dice).
 * Deterministic when supplied with a seeded [Random].
 */
object LudoAiEngine {

    /** Returns the chosen legal token ID (0..3) or null if no legal move exists. */
    fun chooseMove(
        state: GameState,
        difficulty: AiDifficulty,
        random: Random = Random.Default,
    ): Int? = evaluateMoves(state, difficulty, random).maxByOrNull { it.score }?.tokenId

    /**
     * Evaluates every legal move using the authoritative [LudoEngine] rules and previews.
     * Guarantees only legal token IDs are returned.
     */
    fun evaluateMoves(
        state: GameState,
        difficulty: AiDifficulty,
        random: Random = Random.Default,
    ): List<AiMoveEvaluation> {
        if (state.isGameOver || state.phase != TurnPhase.WAIT_FOR_MOVE) return emptyList()
        val dice = state.lastDiceValue ?: return emptyList()
        if (dice !in 1..6) return emptyList()
        val playerIdx = state.currentPlayerIndex
        val player = state.players.getOrNull(playerIdx) ?: return emptyList()
        if (player.hasWon) return emptyList()

        // Cross-check legality with LudoEngine so stale/invalid IDs can never be selected
        val legalIds = LudoEngine.getValidMoves(player, dice)
            .filter { it in state.validMoveTokenIds }
            .ifEmpty { LudoEngine.getValidMoves(player, dice) }

        if (legalIds.isEmpty()) return emptyList()

        val previews = legalIds.mapNotNull { tokenId ->
            LudoEngine.previewMove(state, tokenId)
        }
        if (previews.isEmpty()) return emptyList()

        return when (difficulty) {
            AiDifficulty.EASY -> evaluateEasy(previews, random)
            AiDifficulty.MEDIUM -> previews.map { preview ->
                evaluateMedium(state, playerIdx, preview, random)
            }
            AiDifficulty.HARD -> previews.map { preview ->
                evaluateHard(state, playerIdx, preview, random)
            }
        }
    }

    /** Short, responsive personality-based thinking delays that keep AI turns lively. */
    fun thinkingDelayMs(
        difficulty: AiDifficulty,
        speed: AnimationSpeed,
        isMovePhase: Boolean,
        random: Random = Random.Default,
    ): Long {
        val base = when (difficulty) {
            AiDifficulty.EASY -> if (isMovePhase) 260L else 360L
            AiDifficulty.MEDIUM -> if (isMovePhase) 360L else 480L
            AiDifficulty.HARD -> if (isMovePhase) 460L else 560L
        }
        val scaled = if (speed == AnimationSpeed.FAST) (base * 0.55).toLong() else base
        val jitter = if (speed == AnimationSpeed.FAST) 40L else random.nextLong(0L, 160L)
        return (scaled + jitter).coerceIn(180L, 780L)
    }

    /** Short personality reaction label displayed inside the AI's own dice zone. */
    fun reactionForOutcome(
        difficulty: AiDifficulty,
        rolledSix: Boolean = false,
        captured: Boolean = false,
        finished: Boolean = false,
        enteredHomeLane: Boolean = false,
        landedSafe: Boolean = false,
        skipped: Boolean = false,
        forfeitedThreeSixes: Boolean = false,
    ): String? {
        return when {
            forfeitedThreeSixes -> "OOPS! 3×6"
            finished -> when (difficulty) {
                AiDifficulty.EASY -> "YAY HOME!"
                AiDifficulty.MEDIUM -> "HOME!"
                AiDifficulty.HARD -> "LOCKED IN!"
            }
            captured -> when (difficulty) {
                AiDifficulty.EASY -> "OH!"
                AiDifficulty.MEDIUM -> "GOTCHA!"
                AiDifficulty.HARD -> "STRIKE!"
            }
            enteredHomeLane -> when (difficulty) {
                AiDifficulty.EASY -> "CLOSE!"
                AiDifficulty.MEDIUM -> "SAFE LANE"
                AiDifficulty.HARD -> "ENDGAME"
            }
            rolledSix -> when (difficulty) {
                AiDifficulty.EASY -> "LUCKY 6!"
                AiDifficulty.MEDIUM -> "SIX!"
                AiDifficulty.HARD -> "BONUS 6"
            }
            skipped -> when (difficulty) {
                AiDifficulty.EASY -> "NO MOVE"
                AiDifficulty.MEDIUM -> "PASS"
                AiDifficulty.HARD -> "STALLED"
            }
            landedSafe -> when (difficulty) {
                AiDifficulty.HARD -> "SHIELDED"
                AiDifficulty.MEDIUM -> "SAFE"
                else -> null
            }
            else -> null
        }
    }

    // -------------------------------------------------------------------------
    // EASY AI — Relaxed, simple, unpredictable, beginner-friendly
    // -------------------------------------------------------------------------
    private fun evaluateEasy(
        previews: List<MovePreview>,
        random: Random,
    ): List<AiMoveEvaluation> {
        val preferHomeRelease = random.nextDouble() < 0.45
        return previews.map { preview ->
            var score = random.nextDouble(0.0, 100.0)
            val tag = when {
                preview.finishesToken -> AiDecisionTag.FINISH_TOKEN
                preview.releasesFromHome -> AiDecisionTag.RELEASE_HOME
                preview.capturedTargets.isNotEmpty() -> AiDecisionTag.CAPTURE
                else -> AiDecisionTag.RANDOM
            }
            // Gently encourage beginners' style: sometimes bring out a token, slightly nudge forward
            if (preferHomeRelease && preview.releasesFromHome) {
                score += 40.0
            }
            if (!preview.releasesFromHome) {
                score += preview.toProgress * 0.18
            }
            AiMoveEvaluation(preview.tokenId, score, preview, tag)
        }
    }

    // -------------------------------------------------------------------------
    // MEDIUM AI — Balanced, strategic, occasionally aggressive
    // -------------------------------------------------------------------------
    private fun evaluateMedium(
        state: GameState,
        playerIdx: Int,
        preview: MovePreview,
        random: Random,
    ): AiMoveEvaluation {
        val player = state.players[playerIdx]
        val fromGlobal = LudoBoardGeometry.toGlobalIndex(player.color, preview.fromProgress)
        val destGlobal = LudoBoardGeometry.toGlobalIndex(player.color, preview.toProgress)

        var score = 0.0
        var tag = AiDecisionTag.ADVANCE

        // 1. Capture opportunity (strong priority, scaled modestly by opponent progress)
        if (preview.capturedTargets.isNotEmpty()) {
            val capturedCount = preview.capturedTargets.size
            val capturedProgress = sumCapturedProgress(state, preview.capturedTargets)
            score += 135.0 * capturedCount + capturedProgress * 0.7
            tag = AiDecisionTag.CAPTURE
        }

        // 2. Finish a token (or win outright!)
        if (preview.finishesToken) {
            val wouldWin = player.finishedCount + 1 >= LudoConstants.TOKENS_PER_PLAYER
            score += if (wouldWin) 500.0 else 125.0
            tag = if (wouldWin) AiDecisionTag.WIN_MATCH else AiDecisionTag.FINISH_TOKEN
        }

        // 3. Release token from home
        if (preview.releasesFromHome) {
            val activeCount = player.tokens.count { !it.isInHome && !it.isFinished }
            score += if (activeCount == 0) 110.0 else 72.0
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.RELEASE_HOME
        }

        // 4. Advance closer to finishing lane / enter safe home lane
        if (preview.entersHomeLane) {
            score += 58.0
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.HOME_LANE
        }
        if (!preview.releasesFromHome) {
            score += preview.toProgress * 0.55
        }

        // 5. Prefer safe squares
        if (destGlobal != null && destGlobal in LudoConstants.SAFE_GLOBAL_INDICES) {
            score += 32.0
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.SAFE_SQUARE
        }

        // 6. Avoid exposing vulnerable tokens
        val currentThreat = if (fromGlobal != null && fromGlobal !in LudoConstants.SAFE_GLOBAL_INDICES) {
            threatProbability(state, playerIdx, fromGlobal)
        } else 0.0
        val destThreat = if (destGlobal != null && destGlobal !in LudoConstants.SAFE_GLOBAL_INDICES) {
            threatProbability(state, playerIdx, destGlobal)
        } else 0.0

        if (currentThreat > 0.0 && destThreat < currentThreat) {
            score += (26.0 + preview.fromProgress * 0.45) * currentThreat
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.ESCAPE_DANGER
        }
        if (destThreat > 0.0) {
            score -= (28.0 + preview.toProgress * 0.45) * destThreat
        }

        // 7. Gently balance movement across available tokens
        val otherActiveAvg = player.tokens
            .filter { it.id != preview.tokenId && !it.isInHome && !it.isFinished }
            .map { it.progress }
            .takeIf { it.isNotEmpty() }
            ?.average()
        if (otherActiveAvg != null && !preview.releasesFromHome && preview.fromProgress < otherActiveAvg) {
            score += 8.0
        }

        // Small jitter so Medium feels natural and occasionally aggressive rather than rigid
        score += random.nextDouble(0.0, 4.5)
        return AiMoveEvaluation(preview.tokenId, score, preview, tag)
    }

    // -------------------------------------------------------------------------
    // HARD AI — Calculated, defensive, competitive (still fair & beatable)
    // -------------------------------------------------------------------------
    private fun evaluateHard(
        state: GameState,
        playerIdx: Int,
        preview: MovePreview,
        random: Random,
    ): AiMoveEvaluation {
        val player = state.players[playerIdx]
        val fromProgress = preview.fromProgress
        val toProgress = preview.toProgress
        val fromGlobal = LudoBoardGeometry.toGlobalIndex(player.color, fromProgress)
        val destGlobal = LudoBoardGeometry.toGlobalIndex(player.color, toProgress)

        val activeTokens = player.tokens.count { !it.isInHome && !it.isFinished }
        val homeTokens = player.tokens.count { it.isInHome }

        var score = 0.0
        var tag = AiDecisionTag.ADVANCE

        // 1. Immediate match win / finishing token (extra turn + irreversible progress)
        if (preview.finishesToken) {
            val wouldWin = player.finishedCount + 1 >= LudoConstants.TOKENS_PER_PLAYER
            score += if (wouldWin) 1000.0 else 210.0
            tag = if (wouldWin) AiDecisionTag.WIN_MATCH else AiDecisionTag.FINISH_TOKEN
        }

        // 2. Capture opportunities — weighted by how much opponent progress gets erased + extra turn tempo
        if (preview.capturedTargets.isNotEmpty()) {
            val capturedCount = preview.capturedTargets.size
            val erasedProgress = sumCapturedProgress(state, preview.capturedTargets)
            val capturesLeadOpponent = preview.capturedTargets.any { (oppIdx, _) ->
                state.players[oppIdx].totalProgressScore >= player.totalProgressScore
            }
            score += 145.0 * capturedCount + erasedProgress * 1.65 + (if (capturesLeadOpponent) 24.0 else 0.0)
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.CAPTURE
        }

        // 3. Home lane immunity (cannot be captured anymore)
        if (preview.entersHomeLane) {
            score += 95.0
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.HOME_LANE
        }

        // 4. Strategic token release based on board presence
        if (preview.releasesFromHome) {
            score += when {
                activeTokens == 0 -> 150.0
                activeTokens == 1 -> 96.0
                activeTokens == 2 -> 64.0
                else -> 40.0
            }
            // Extra incentive if opponents have progressed and we need flexibility
            if (homeTokens >= 3) score += 14.0
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.RELEASE_HOME
        }

        // 5. Probabilistic threat analysis (exact likelihood an opponent rolls 1..6 to capture)
        val currentThreat = if (fromGlobal != null && fromGlobal !in LudoConstants.SAFE_GLOBAL_INDICES) {
            threatProbability(state, playerIdx, fromGlobal)
        } else 0.0
        val destThreat = if (destGlobal != null && destGlobal !in LudoConstants.SAFE_GLOBAL_INDICES) {
            threatProbability(state, playerIdx, destGlobal)
        } else 0.0

        if (currentThreat > 0.0 && destThreat < currentThreat) {
            // Urgently save far-progressed tokens under immediate attack
            val escapeBonus = (48.0 + fromProgress * 1.15) * (currentThreat - destThreat)
            score += escapeBonus
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.ESCAPE_DANGER
        }
        if (destThreat > 0.0) {
            // Penalize leaving high-progress tokens exposed; softer if we just captured (extra turn!)
            val riskFactor = if (preview.capturedTargets.isNotEmpty()) 0.55 else 1.0
            score -= (42.0 + toProgress * 0.95) * destThreat * riskFactor
        }

        // 6. Safe-square positioning (stars & colored starts)
        if (destGlobal != null && destGlobal in LudoConstants.SAFE_GLOBAL_INDICES && !preview.releasesFromHome) {
            score += 44.0
            if (tag == AiDecisionTag.ADVANCE) tag = AiDecisionTag.SAFE_SQUARE
        }
        // Avoid abandoning a safe square into real danger unless making a high-value play
        if (fromGlobal != null && fromGlobal in LudoConstants.SAFE_GLOBAL_INDICES && destThreat > 0.0 && preview.capturedTargets.isEmpty()) {
            score -= 22.0 + fromProgress * 0.25
        }

        // 7. Offensive pressure: bonus for landing within striking distance (1..6) behind vulnerable opponents
        if (destGlobal != null && preview.capturedTargets.isEmpty()) {
            val huntTargets = countCapturableTargetsAhead(state, playerIdx, player.color, toProgress, destGlobal)
            if (huntTargets > 0) {
                score += huntTargets * (if (destThreat == 0.0) 18.0 else 7.0)
                if (tag == AiDecisionTag.ADVANCE && destThreat == 0.0) tag = AiDecisionTag.CHASE
            }
        }

        // 8. Race progress & endgame focus
        if (!preview.releasesFromHome) {
            score += toProgress * 0.55
            if (toProgress in 45..55) {
                score += 22.0
            }
        }

        // 9. Strategic distribution: avoid clumping all progress on a single token when vulnerable
        if (!preview.releasesFromHome && activeTokens >= 2) {
            val lagBehindLeader = player.tokens
                .filter { !it.isInHome && !it.isFinished }
                .maxOf { it.progress } - fromProgress
            if (lagBehindLeader in 10..35 && destThreat <= currentThreat) {
                score += 9.0
            }
        }

        // 10. Slight bonus for extra turn tempo on non-finish moves (e.g., rolling a 6 strategically)
        if (preview.grantsExtraTurn && !preview.finishesToken && preview.capturedTargets.isEmpty()) {
            score += 6.0
        }

        // Controlled small jitter keeps Hard AI unpredictable and fun without being unfair
        score += random.nextDouble(0.0, 2.2)
        return AiMoveEvaluation(preview.tokenId, score, preview, tag)
    }

    private fun sumCapturedProgress(state: GameState, targets: List<Pair<Int, Int>>): Int {
        return targets.sumOf { (oppIdx, oppTokenId) ->
            val token = state.players.getOrNull(oppIdx)?.tokens?.getOrNull(oppTokenId)
            if (token != null) token.progress + 1 else 0
        }
    }

    /**
     * Exact probability in [0.0, 1.0] that ANY opponent can land on [targetGlobal]
     * on their next single die roll (1..6), assuming independent 1/6 rolls per opponent player.
     */
    private fun threatProbability(state: GameState, playerIdx: Int, targetGlobal: Int): Double {
        if (targetGlobal in LudoConstants.SAFE_GLOBAL_INDICES) return 0.0
        var probNoCapture = 1.0

        state.players.forEachIndexed { idx, opp ->
            if (idx == playerIdx || opp.hasWon) return@forEachIndexed
            // Distinct dice values (1..6) that allow this opponent to capture targetGlobal
            val lethalRolls = mutableSetOf<Int>()
            opp.tokens.forEach { ot ->
                if (ot.isOnMainTrack) {
                    val oppGlobal = LudoBoardGeometry.toGlobalIndex(opp.color, ot.progress) ?: return@forEach
                    val dist = (targetGlobal - oppGlobal + LudoConstants.MAIN_TRACK_LENGTH) %
                        LudoConstants.MAIN_TRACK_LENGTH
                    if (dist in 1..6 && ot.progress + dist <= LudoConstants.MAX_MAIN_TRACK_PROGRESS) {
                        lethalRolls += dist
                    }
                }
            }
            if (lethalRolls.isNotEmpty()) {
                val pHitByThisOpp = lethalRolls.size.toDouble() / 6.0
                probNoCapture *= (1.0 - pHitByThisOpp)
            }
        }
        return (1.0 - probNoCapture).coerceIn(0.0, 1.0)
    }

    /** Counts vulnerable opponent tokens located 1..6 steps ahead of our proposed landing square. */
    private fun countCapturableTargetsAhead(
        state: GameState,
        playerIdx: Int,
        myColor: PlayerColor,
        myToProgress: Int,
        myDestGlobal: Int,
    ): Int {
        var targets = 0
        state.players.forEachIndexed { idx, opp ->
            if (idx == playerIdx || opp.hasWon) return@forEachIndexed
            opp.tokens.forEach { ot ->
                if (!ot.isOnMainTrack) return@forEach
                val oppGlobal = LudoBoardGeometry.toGlobalIndex(opp.color, ot.progress) ?: return@forEach
                if (oppGlobal in LudoConstants.SAFE_GLOBAL_INDICES) return@forEach
                val dist = (oppGlobal - myDestGlobal + LudoConstants.MAIN_TRACK_LENGTH) %
                    LudoConstants.MAIN_TRACK_LENGTH
                if (dist in 1..6 && myToProgress + dist <= LudoConstants.MAX_MAIN_TRACK_PROGRESS) {
                    targets++
                }
            }
        }
        return targets
    }
}
