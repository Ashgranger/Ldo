package com.ludopeak.game.services

import com.ludopeak.game.game.GameConfig
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.PlayerColor
import kotlinx.coroutines.flow.Flow

/**
 * Architectural contracts prepared for Stage 2 online multiplayer,
 * private rooms, matchmaking, and leaderboards.
 *
 * Stage 1 runs strictly offline with local guest sessions — no fake online
 * implementations are registered or exposed to the UI.
 */

enum class ConnectionState {
    OFFLINE_LOCAL,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    DISCONNECTED,
}

data class RoomPlayerSlot(
    val sessionId: String,
    val nickname: String,
    val avatarId: Int,
    val color: PlayerColor,
    val isHost: Boolean,
    val isReady: Boolean,
)

data class RoomSnapshot(
    val roomCode: String,
    val hostSessionId: String,
    val maxPlayers: Int,
    val players: List<RoomPlayerSlot>,
    val gameStarted: Boolean,
)

data class LeaderboardEntry(
    val rank: Int,
    val sessionId: String,
    val nickname: String,
    val avatarId: Int,
    val wins: Int,
    val winRatePercent: Int,
)

interface OnlineRoomService {
    val connectionState: Flow<ConnectionState>
    suspend fun createPrivateRoom(config: GameConfig): Result<RoomSnapshot>
    suspend fun joinPrivateRoom(roomCode: String): Result<RoomSnapshot>
    suspend fun leaveRoom(roomCode: String): Result<Unit>
    fun observeRoom(roomCode: String): Flow<RoomSnapshot>
    fun observeGameState(roomCode: String): Flow<GameState>
    suspend fun submitRollAction(roomCode: String): Result<Unit>
    suspend fun submitMoveAction(roomCode: String, tokenId: Int): Result<Unit>
}

interface MatchmakingService {
    suspend fun findQuickMatch(playerCount: Int): Result<RoomSnapshot>
    suspend fun cancelSearch(): Result<Unit>
}

interface LeaderboardService {
    suspend fun fetchTopPlayers(limit: Int = 50): Result<List<LeaderboardEntry>>
}
