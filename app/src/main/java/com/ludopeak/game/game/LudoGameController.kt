package com.ludopeak.game.game

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/**
 * Pure-Kotlin, UI-independent reactive state manager for a Ludo match.
 *
 * Exposes an immutable [StateFlow] of the current [GameState] and a [SharedFlow]
 * of strongly-typed [GameEvent]s for sound, haptics, animations, and future
 * Stage 2 online multiplayer synchronization.
 */
class LudoGameController(
    private val random: Random = Random.Default,
    private val maxHistorySize: Int = 60,
) {
    private val _state = MutableStateFlow<GameState?>(null)
    val state: StateFlow<GameState?> = _state.asStateFlow()

    private val _events = MutableSharedFlow<GameEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    private val _eventLog = MutableStateFlow<List<GameEvent>>(emptyList())
    val eventLog: StateFlow<List<GameEvent>> = _eventLog.asStateFlow()

    private val stateLock = Any()
    private val _historySnapshots = ArrayDeque<GameState>()

    /** Returns true if a previous match state snapshot can be restored. */
    val canRollback: Boolean
        get() = synchronized(stateLock) { _historySnapshots.isNotEmpty() }

    /**
     * Dispatch a strongly-typed [GameAction] through the authoritative [LudoEngine].
     * Returns the emitted [GameEvent] list (empty if the action was illegal or a no-op).
     */
    fun dispatch(action: GameAction): List<GameEvent> {
        return when (action) {
            is GameAction.StartGame -> startGame(action.config)
            is GameAction.RestoreGame -> restoreGame(action.state)
            is GameAction.RollDice -> rollDice(action.forcedValue)
            is GameAction.MoveToken -> moveToken(action.tokenId)
            GameAction.Reset -> reset()
        }
    }

    fun startGame(config: GameConfig): List<GameEvent> = synchronized(stateLock) {
        _historySnapshots.clear()
        _eventLog.value = emptyList()
        _state.value = LudoEngine.createNewGame(config)
        return emptyList()
    }

    fun restoreGame(snapshot: GameState): List<GameEvent> = synchronized(stateLock) {
        _historySnapshots.clear()
        _state.value = snapshot
        return emptyList()
    }

    fun rollDice(forcedValue: Int? = null): List<GameEvent> = synchronized(stateLock) {
        val current = _state.value ?: return emptyList()
        val outcome = LudoEngine.rollDice(current, forcedValue = forcedValue, random = random)
        if (outcome.events.isNotEmpty()) {
            pushHistory(current)
            _state.value = outcome.state
            recordAndEmit(outcome.events)
        }
        return outcome.events
    }

    fun moveToken(tokenId: Int): List<GameEvent> = synchronized(stateLock) {
        val current = _state.value ?: return emptyList()
        val outcome = LudoEngine.moveToken(current, tokenId)
        if (outcome.events.isNotEmpty()) {
            pushHistory(current)
            _state.value = outcome.state
            recordAndEmit(outcome.events)
        }
        return outcome.events
    }

    fun previewMove(tokenId: Int): MovePreview? = synchronized(stateLock) {
        val current = _state.value ?: return null
        return LudoEngine.previewMove(current, tokenId)
    }

    fun previewAllValidMoves(): List<MovePreview> = synchronized(stateLock) {
        val current = _state.value ?: return emptyList()
        return LudoEngine.previewAllValidMoves(current)
    }

    /** Rolls back to the immediately preceding game state snapshot if available. */
    fun rollbackLastAction(): GameState? = synchronized(stateLock) {
        if (_historySnapshots.isEmpty()) return null
        val previous = _historySnapshots.removeLast()
        _state.value = previous
        return previous
    }

    fun reset(): List<GameEvent> = synchronized(stateLock) {
        _historySnapshots.clear()
        _eventLog.value = emptyList()
        _state.value = null
        return emptyList()
    }

    private fun pushHistory(snapshot: GameState) {
        if (_historySnapshots.size >= maxHistorySize) {
            _historySnapshots.removeFirst()
        }
        _historySnapshots.addLast(snapshot)
    }

    private fun recordAndEmit(emitted: List<GameEvent>) {
        if (emitted.isEmpty()) return
        val combined = (_eventLog.value + emitted).takeLast(100)
        _eventLog.value = combined
        emitted.forEach { _events.tryEmit(it) }
    }
}
