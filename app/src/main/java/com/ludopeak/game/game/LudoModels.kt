package com.ludopeak.game.game

import com.squareup.moshi.JsonClass

/**
 * Clockwise player colors matching the classic Ludo board layout:
 * - RED: bottom-left yard (start index 0)
 * - GREEN: top-left yard (start index 13)
 * - YELLOW: top-right yard (start index 26)
 * - BLUE: bottom-right yard (start index 39)
 */
enum class PlayerColor(
    val displayName: String,
    val startIndex: Int,
    val entryIndex: Int,
    val turnOrder: Int,
) {
    RED("Red", startIndex = 0, entryIndex = 50, turnOrder = 0),
    GREEN("Green", startIndex = 13, entryIndex = 11, turnOrder = 1),
    YELLOW("Yellow", startIndex = 26, entryIndex = 24, turnOrder = 2),
    BLUE("Blue", startIndex = 39, entryIndex = 37, turnOrder = 3),
}

enum class GameMode(val label: String) {
    COMPUTER("Computer Mode"),
    LOCAL("Local Multiplayer"),
    QUICK_PLAY("Quick Play"),
}

enum class AiDifficulty(val label: String, val description: String, val winCoins: Int) {
    EASY("Easy", "Relaxed & friendly", 80),
    MEDIUM("Medium", "Balanced tactics", 140),
    HARD("Hard", "Sharp royal strategist", 220),
}

enum class TurnPhase {
    WAIT_FOR_ROLL,
    WAIT_FOR_MOVE,
    GAME_OVER,
}

/** Explicit lifecycle position of a Ludo token, independent of screen coordinates. */
enum class TokenZone {
    HOME,
    START_SQUARE,
    SHARED_TRACK,
    HOME_LANE,
    FINISHED,
}

enum class MatchStatus {
    IN_PROGRESS,
    FINISHED,
}

enum class MoveHistoryType {
    DICE_ROLLED,
    TOKEN_SELECTED,
    TOKEN_RELEASED,
    TOKEN_MOVED,
    ENTERED_HOME_LANE,
    TOKEN_CAPTURED,
    TOKEN_FINISHED,
    EXTRA_TURN,
    PLAYER_SKIPPED,
    TURN_FORFEITED,
    WINNER_DECLARED,
}

@JsonClass(generateAdapter = true)
data class MoveHistoryEntry(
    val turnNumber: Int,
    val playerIndex: Int,
    val playerName: String,
    val playerColor: PlayerColor,
    val type: MoveHistoryType,
    val diceValue: Int? = null,
    val tokenId: Int? = null,
    val description: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class TokenState(
    val id: Int, // 0..3
    /**
     * -1 = inside home yard (requires a 6 to leave)
     * 0 = on player's colored starting square (safe)
     * 1..50 = on the 52-cell main outer shared track (relative to player's startIndex)
     * 51..55 = inside the 5-cell colored home lane (safe from captures)
     * 56 = finished in the center triangle
     */
    val progress: Int = -1,
) {
    val zone: TokenZone
        get() = when {
            progress == -1 -> TokenZone.HOME
            progress == 0 -> TokenZone.START_SQUARE
            progress in 1..LudoConstants.MAX_MAIN_TRACK_PROGRESS -> TokenZone.SHARED_TRACK
            progress in 51..55 -> TokenZone.HOME_LANE
            else -> TokenZone.FINISHED
        }

    val isInHome: Boolean get() = progress == -1
    val isOnStartSquare: Boolean get() = progress == 0
    val isOnMainTrack: Boolean get() = progress in 0..LudoConstants.MAX_MAIN_TRACK_PROGRESS
    val isInHomeLane: Boolean get() = progress in 51..55
    val isFinished: Boolean get() = progress == LudoConstants.FINISH_PROGRESS
}

@JsonClass(generateAdapter = true)
data class PlayerSetupConfig(
    val color: PlayerColor,
    val name: String,
    val avatarId: Int = 0,
    val isAi: Boolean = false,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
)

@JsonClass(generateAdapter = true)
data class GameConfig(
    val mode: GameMode,
    val players: List<PlayerSetupConfig>,
)

@JsonClass(generateAdapter = true)
data class PlayerState(
    val color: PlayerColor,
    val name: String,
    val avatarId: Int = 0,
    val isAi: Boolean = false,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val tokens: List<TokenState> = List(4) { TokenState(id = it, progress = -1) },
    val captures: Int = 0,
    val timesCaptured: Int = 0,
    val sixesRolled: Int = 0,
    val movesMade: Int = 0,
    val finishRank: Int? = null,
) {
    val finishedCount: Int get() = tokens.count { it.isFinished }
    val homeCount: Int get() = tokens.count { it.isInHome }
    val hasWon: Boolean get() = finishedCount == LudoConstants.TOKENS_PER_PLAYER
    val totalProgressScore: Int get() = tokens.sumOf { if (it.progress < 0) 0 else it.progress + 1 }
}

@JsonClass(generateAdapter = true)
data class GameState(
    val gameId: String,
    val mode: GameMode,
    val players: List<PlayerState>,
    val currentPlayerIndex: Int = 0,
    val phase: TurnPhase = TurnPhase.WAIT_FOR_ROLL,
    val lastDiceValue: Int? = null,
    val consecutiveSixes: Int = 0,
    val validMoveTokenIds: List<Int> = emptyList(),
    val turnNumber: Int = 1,
    val extraTurnGranted: Boolean = false,
    val winnerIndex: Int? = null,
    val rankingOrder: List<Int> = emptyList(),
    val statusBanner: String = "Roll the dice to begin!",
    val matchStatus: MatchStatus = MatchStatus.IN_PROGRESS,
    val moveHistory: List<MoveHistoryEntry> = emptyList(),
    val startedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val currentPlayer: PlayerState get() = players[currentPlayerIndex]
    val isGameOver: Boolean get() = phase == TurnPhase.GAME_OVER || matchStatus == MatchStatus.FINISHED
}

/**
 * Strongly-typed events emitted by the game engine so UI animations, sound effects,
 * haptic feedback, and future multiplayer network layers can all react cleanly.
 */
sealed interface GameEvent {
    data class DiceRolled(
        val playerIndex: Int,
        val value: Int,
        val consecutiveSixes: Int,
    ) : GameEvent

    data class TurnForfeitedThreeSixes(val playerIndex: Int) : GameEvent

    data class TurnSkippedNoMove(
        val playerIndex: Int,
        val diceValue: Int,
    ) : GameEvent

    data class TokenSelected(
        val playerIndex: Int,
        val tokenId: Int,
        val color: PlayerColor,
    ) : GameEvent

    data class TokenReleased(
        val playerIndex: Int,
        val tokenId: Int,
        val color: PlayerColor,
    ) : GameEvent

    data class TokenMoved(
        val playerIndex: Int,
        val tokenId: Int,
        val color: PlayerColor,
        val fromProgress: Int,
        val toProgress: Int,
        val landedOnSafeCell: Boolean,
    ) : GameEvent

    data class EnteredHomeLane(
        val playerIndex: Int,
        val tokenId: Int,
        val color: PlayerColor,
        val laneStep: Int, // 1..5 inside the colored home path
    ) : GameEvent

    data class TokenCaptured(
        val attackerIndex: Int,
        val victimIndex: Int,
        val victimTokenId: Int,
        val victimColor: PlayerColor,
        val globalCellIndex: Int,
    ) : GameEvent

    data class TokenFinished(
        val playerIndex: Int,
        val tokenId: Int,
        val color: PlayerColor,
    ) : GameEvent

    data class ExtraTurn(
        val playerIndex: Int,
        val reason: ExtraTurnReason,
    ) : GameEvent

    data class TurnChanged(
        val fromPlayerIndex: Int,
        val toPlayerIndex: Int,
    ) : GameEvent

    data class GameOver(
        val winnerIndex: Int,
        val rankingOrder: List<Int>,
    ) : GameEvent
}

enum class ExtraTurnReason {
    ROLLED_SIX,
    CAPTURED_OPPONENT,
    TOKEN_FINISHED,
}

data class EngineOutcome(
    val state: GameState,
    val events: List<GameEvent>,
)

/**
 * Rich, side-effect-free preview of a legal move — used by AI, UI hints,
 * and future server-side move validation.
 */
data class MovePreview(
    val playerIndex: Int,
    val tokenId: Int,
    val fromProgress: Int,
    val toProgress: Int,
    val releasesFromHome: Boolean,
    val entersHomeLane: Boolean,
    val finishesToken: Boolean,
    val landsOnSafeCell: Boolean,
    val capturedTargets: List<Pair<Int, Int>>, // (victimPlayerIndex, victimTokenId)
    val grantsExtraTurn: Boolean,
    val stepPath: List<GridPoint>,
)

/** Strongly-typed actions accepted by [LudoGameController]. */
sealed interface GameAction {
    data class StartGame(val config: GameConfig) : GameAction
    data class RestoreGame(val state: GameState) : GameAction
    data class RollDice(val forcedValue: Int? = null) : GameAction
    data class MoveToken(val tokenId: Int) : GameAction
    data object Reset : GameAction
}

object LudoConstants {
    const val BOARD_SIZE = 15
    const val MAIN_TRACK_LENGTH = 52
    const val HOME_LANE_LENGTH = 5
    const val MAX_MAIN_TRACK_PROGRESS = 50
    const val FINISH_PROGRESS = 56
    const val TOKENS_PER_PLAYER = 4
    const val MAX_CONSECUTIVE_SIXES = 3
    const val MAX_MOVE_HISTORY = 150

    /** All 8 safe squares on the 52-cell main track (4 starts + 4 stars). */
    val SAFE_GLOBAL_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    /** Star squares (subset of SAFE_GLOBAL_INDICES that are not colored start squares). */
    val STAR_GLOBAL_INDICES: Set<Int> = setOf(8, 21, 34, 47)

    /** Colored start squares. */
    val START_GLOBAL_INDICES: Set<Int> = setOf(0, 13, 26, 39)
}

@JsonClass(generateAdapter = true)
data class MatchPlayerResult(
    val name: String,
    val color: PlayerColor,
    val isAi: Boolean,
    val aiDifficulty: AiDifficulty?,
    val rank: Int,
    val finishedTokens: Int,
    val captures: Int,
    val sixesRolled: Int,
    val avatarId: Int = 0,
    val timesCaptured: Int = 0,
)

@JsonClass(generateAdapter = true)
data class MatchSummary(
    val matchId: String,
    val mode: GameMode,
    val winnerName: String,
    val winnerColor: PlayerColor,
    val humanWon: Boolean,
    val aiDifficulty: AiDifficulty?,
    val totalTurns: Int,
    val coinsEarned: Int,
    val timestampMillis: Long,
    val players: List<MatchPlayerResult>,
    val winnerAvatarId: Int = 0,
    val durationSeconds: Long = 0L,
    val xpEarned: Int = 0,
    val achievementCoinsEarned: Int = 0,
    val achievementXpEarned: Int = 0,
    val levelBefore: Int = 1,
    val levelAfter: Int = 1,
    val isLocalMatch: Boolean = false,
) {
    val leveledUp: Boolean get() = levelAfter > levelBefore
    val totalCoinsAwarded: Int get() = coinsEarned + achievementCoinsEarned
    val totalXpAwarded: Int get() = xpEarned + achievementXpEarned
    val resultLabel: String
        get() = when {
            isLocalMatch -> "LOCAL MATCH"
            humanWon -> "VICTORY"
            else -> "DEFEAT"
        }
}

fun formatMatchDuration(durationSeconds: Long): String {
    val safe = durationSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return when {
        mins >= 60L -> {
            val hrs = mins / 60L
            val remMins = mins % 60L
            "%dh %02dm".format(hrs, remMins)
        }
        mins > 0L -> "%dm %02ds".format(mins, secs)
        else -> "${secs}s"
    }
}
