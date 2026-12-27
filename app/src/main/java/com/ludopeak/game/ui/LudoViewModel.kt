package com.ludopeak.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ludopeak.game.audio.SoundManager
import com.ludopeak.game.data.AchievementsCatalog
import com.ludopeak.game.data.AnimationSpeed
import com.ludopeak.game.data.GameSessionRepository
import com.ludopeak.game.data.GameSettings
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.data.LocalGuestRepository
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameConfig
import com.ludopeak.game.game.GameEvent
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.GridPoint
import com.ludopeak.game.game.LudoAiEngine
import com.ludopeak.game.game.LudoBoardGeometry
import com.ludopeak.game.game.LudoEngine
import com.ludopeak.game.game.MatchPlayerResult
import com.ludopeak.game.game.MatchSummary
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.game.TurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/** All 10 required screens in Ludo Kingdom Stage 1. */
enum class LudoScreen {
    SPLASH,
    HOME,
    MODE_SELECT,
    PLAYER_SETUP,
    BOARD,
    REWARDS,
    PROFILE,
    RULES,
    SETTINGS,
    STATS,
    RESULT,
}

data class ActiveTokenAnimation(
    val playerIndex: Int,
    val tokenId: Int,
    val point: GridPoint,
    val scale: Float = 1.18f,
)

data class CaptureBurstEffect(
    val id: Long,
    val point: GridPoint,
    val color: PlayerColor,
)

data class SetupValidationResult(
    val isValid: Boolean,
    val issues: List<String> = emptyList(),
    val playerNameErrors: Map<Int, String> = emptyMap(),
)

data class SetupDraft(
    val mode: GameMode = GameMode.COMPUTER,
    val playerCount: Int = 2,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val players: List<PlayerSetupConfig> = defaultPlayers(
        GameMode.COMPUTER,
        2,
        AiDifficulty.MEDIUM,
        GuestProfile.DEFAULT_NICKNAME,
        0,
        PlayerColor.RED,
    ),
) {
    /** Validates all lobby player configurations before allowing a match to start. */
    fun validate(): SetupValidationResult {
        val issues = mutableListOf<String>()
        val nameErrors = mutableMapOf<Int, String>()

        if (players.size !in 2..4 || players.size != playerCount) {
            issues += "Select between 2 and 4 players."
        }

        val humanCount = players.count { !it.isAi }
        if (humanCount == 0) {
            issues += "At least one player must be Human."
        }

        val seenNames = mutableMapOf<String, Int>()
        players.forEachIndexed { idx, player ->
            val trimmed = player.name.trim()
            when {
                trimmed.isEmpty() -> {
                    val msg = "Enter a nickname"
                    nameErrors[idx] = msg
                    if ("All players need a nickname." !in issues) {
                        issues += "All players need a nickname."
                    }
                }
                else -> {
                    val key = trimmed.lowercase()
                    val prevIdx = seenNames[key]
                    if (prevIdx != null) {
                        nameErrors[prevIdx] = "Duplicate name"
                        nameErrors[idx] = "Duplicate name"
                        if ("Player nicknames must be unique." !in issues) {
                            issues += "Player nicknames must be unique."
                        }
                    } else {
                        seenNames[key] = idx
                    }
                }
            }
        }

        val distinctColors = players.map { it.color }.toSet()
        if (distinctColors.size != players.size) {
            issues += "Each player must have a unique color."
        }

        return SetupValidationResult(
            isValid = issues.isEmpty() && nameErrors.isEmpty(),
            issues = issues,
            playerNameErrors = nameErrors,
        )
    }

    val humanCount: Int get() = players.count { !it.isAi }
    val aiCount: Int get() = players.count { it.isAi }

    companion object {
        fun defaultPlayers(
            mode: GameMode,
            count: Int,
            difficulty: AiDifficulty,
            guestName: String,
            guestAvatarId: Int,
            preferredColor: PlayerColor = PlayerColor.RED,
        ): List<PlayerSetupConfig> {
            val baseColors = when (count) {
                2 -> mutableListOf(PlayerColor.RED, PlayerColor.YELLOW)
                3 -> mutableListOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
                else -> mutableListOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
            }
            val existingIdx = baseColors.indexOf(preferredColor)
            if (existingIdx > 0) {
                val tmp = baseColors[0]
                baseColors[0] = preferredColor
                baseColors[existingIdx] = tmp
            } else if (existingIdx == -1) {
                baseColors[0] = preferredColor
            }
            return baseColors.mapIndexed { idx, color ->
                val isHuman = idx == 0 || mode == GameMode.LOCAL
                val name = when {
                    idx == 0 -> guestName.ifBlank { GuestProfile.DEFAULT_NICKNAME }
                    isHuman -> "Player ${idx + 1}"
                    else -> AI_NAMES[(idx - 1) % AI_NAMES.size]
                }
                PlayerSetupConfig(
                    color = color,
                    name = name,
                    avatarId = if (idx == 0) guestAvatarId else (guestAvatarId + idx + 1) % com.ludopeak.game.ui.components.AVATAR_PRESETS.size,
                    isAi = !isHuman,
                    aiDifficulty = difficulty,
                )
            }
        }

        val AI_NAMES = listOf("Bot Arya", "Bot Kabir", "Bot Maya")
    }
}

data class LudoUiState(
    val currentScreen: LudoScreen = LudoScreen.SPLASH,
    val backStack: List<LudoScreen> = emptyList(),
    val profile: GuestProfile = GuestProfile(),
    val settings: GameSettings = GameSettings(),
    val stats: PlayerStats = PlayerStats(),
    val savedGame: GameState? = null,
    val setupDraft: SetupDraft = SetupDraft(),
    val gameState: GameState? = null,
    val isPaused: Boolean = false,
    val isRollingDice: Boolean = false,
    val rollingPlayerColor: PlayerColor? = null,
    val displayingDiceFace: Int = 1,
    val playerDiceValues: Map<PlayerColor, Int> = emptyMap(),
    val sixCelebrationColor: PlayerColor? = null,
    val aiThinkingColor: PlayerColor? = null,
    val aiReactionColor: PlayerColor? = null,
    val aiReactionLabel: String? = null,
    val isAnimatingMove: Boolean = false,
    val activeTokenAnim: ActiveTokenAnimation? = null,
    val returningTokenAnims: List<ActiveTokenAnimation> = emptyList(),
    val captureBurst: CaptureBurstEffect? = null,
    val showVictoryOverlay: Boolean = false,
    val toastMessage: String? = null,
    val lastMatchSummary: MatchSummary? = null,
    val lastUnlockedAchievements: List<String> = emptyList(),
    val showComingSoonDialog: Boolean = false,
    val showDailyRewardDialog: Boolean = false,
    val showProfileEditorDialog: Boolean = false,
    val showRestartConfirmDialog: Boolean = false,
    val showMoveHistorySheet: Boolean = false,
    val showAudioControlsDialog: Boolean = false,
    val selectedMatchDetail: MatchSummary? = null,
    val isOnline: Boolean = true,
    val cloudUserEmail: String? = null,
    val isCloudSyncing: Boolean = false,
    val cloudSyncMessage: String? = null,
    val loadState: com.ludopeak.game.ui.components.UiLoadState = com.ludopeak.game.ui.components.UiLoadState.Loading,
    val lastDailyClaimedCoins: Int? = null,
) {
    val todayEpochDay: Long
        get() = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())

    val canClaimDaily: Boolean
        get() = profile.canClaimDailyReward(todayEpochDay)
}

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GameSessionRepository = LocalGuestRepository(application)
    private val cloudSyncRepository = com.ludopeak.game.cloud.CloudSyncRepository(application)
    val gameController = com.ludopeak.game.game.LudoGameController()
    val soundManager = SoundManager(application)
    private val networkMonitor = com.ludopeak.game.network.NetworkStatusMonitor(application)

    private val _uiState = MutableStateFlow(LudoUiState())
    val uiState: StateFlow<LudoUiState> = _uiState.asStateFlow()

    private var turnActionJob: Job? = null
    private var toastJob: Job? = null
    private var sixCelebrationJob: Job? = null
    private var aiReactionJob: Job? = null
    private var lastConfig: GameConfig? = null

    init {
        networkMonitor.start()
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
        loadLocalData()
    }

    fun loadLocalData() {
        _uiState.update { it.copy(loadState = com.ludopeak.game.ui.components.UiLoadState.Loading) }
        runCatching {
            val profile = repository.loadProfile()
            val settings = repository.loadSettings()
            val stats = repository.loadStats()
            val (saved, recoveredInvalid) = repository.loadSavedGameWithRecovery()
            Triple(profile, settings, stats) to (saved to recoveredInvalid)
        }.onSuccess { (triple, savedPair) ->
            val (profile, settings, stats) = triple
            val (saved, recoveredInvalid) = savedPair
            soundManager.masterVolume = settings.masterVolume
            soundManager.soundEnabled = settings.soundEnabled
            soundManager.musicEnabled = settings.musicEnabled
            soundManager.musicVolume = settings.musicVolume
            soundManager.sfxVolume = settings.sfxVolume
            soundManager.vibrationEnabled = settings.vibrationEnabled
            val initialMode = if (settings.defaultGameMode == GameMode.QUICK_PLAY) {
                GameMode.COMPUTER
            } else {
                settings.defaultGameMode
            }
            _uiState.update {
                it.copy(
                    loadState = com.ludopeak.game.ui.components.UiLoadState.Ready,
                    profile = profile,
                    settings = settings,
                    stats = stats,
                    savedGame = saved,
                    isOnline = networkMonitor.isOnline.value,
                    setupDraft = SetupDraft(
                        mode = initialMode,
                        playerCount = 2,
                        aiDifficulty = settings.defaultAiDifficulty,
                        players = SetupDraft.defaultPlayers(
                            mode = initialMode,
                            count = 2,
                            difficulty = settings.defaultAiDifficulty,
                            guestName = profile.nickname,
                            guestAvatarId = profile.avatarId,
                            preferredColor = profile.favoriteColor,
                        ),
                    ),
                )
            }
            if (recoveredInvalid) {
                showToast("Previous unfinished match could not be restored.")
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    loadState = com.ludopeak.game.ui.components.UiLoadState.Error(
                        err.message ?: "Unable to read local guest data.",
                    ),
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Navigation
    // -------------------------------------------------------------------------

    fun completeSplash() {
        if (_uiState.value.currentScreen == LudoScreen.SPLASH) {
            _uiState.update { it.copy(currentScreen = LudoScreen.HOME, backStack = emptyList()) }
        }
    }

    fun navigateTo(screen: LudoScreen, clearStack: Boolean = false) {
        soundManager.playTap()
        _uiState.update { current ->
            val nextStack = if (clearStack) {
                emptyList()
            } else {
                current.backStack + current.currentScreen
            }
            current.copy(
                currentScreen = screen,
                backStack = nextStack,
                isPaused = false,
                showRestartConfirmDialog = false,
                showMoveHistorySheet = false,
                showAudioControlsDialog = false,
            )
        }
        syncMusicPlayback()
    }

    fun navigateBack() {
        val state = _uiState.value
        if (state.showComingSoonDialog) {
            dismissComingSoon()
            return
        }
        if (state.showDailyRewardDialog) {
            dismissDailyReward()
            return
        }
        if (state.showProfileEditorDialog) {
            dismissProfileEditor()
            return
        }
        if (state.showAudioControlsDialog) {
            dismissAudioControls()
            return
        }
        if (state.showMoveHistorySheet) {
            dismissMoveHistory()
            return
        }
        if (state.selectedMatchDetail != null) {
            dismissMatchDetail()
            return
        }
        if (state.showRestartConfirmDialog) {
            dismissRestartConfirm()
            return
        }
        if (state.currentScreen == LudoScreen.BOARD) {
            if (state.isPaused) {
                resumeGame()
            } else {
                pauseGame()
            }
            return
        }
        val stack = state.backStack
        if (stack.isNotEmpty()) {
            soundManager.playTap()
            _uiState.update {
                it.copy(
                    currentScreen = stack.last(),
                    backStack = stack.dropLast(1),
                )
            }
            syncMusicPlayback()
        } else if (state.currentScreen != LudoScreen.HOME && state.currentScreen != LudoScreen.SPLASH) {
            _uiState.update { it.copy(currentScreen = LudoScreen.HOME, backStack = emptyList()) }
            syncMusicPlayback()
        }
    }

    fun goHomeFromBoard() {
        soundManager.playTap()
        cancelTurnJobs()
        val current = gameController.state.value ?: _uiState.value.gameState
        if (current != null && !current.isGameOver) {
            repository.saveGame(current)
        } else if (current != null && current.isGameOver) {
            repository.clearSavedGame()
            recordCompletedMatch(current)
        }
        _uiState.update {
            it.copy(
                currentScreen = LudoScreen.HOME,
                backStack = emptyList(),
                isPaused = false,
                showRestartConfirmDialog = false,
                showMoveHistorySheet = false,
                showAudioControlsDialog = false,
                showVictoryOverlay = false,
                gameState = current ?: it.gameState,
                savedGame = current?.takeIf { gs -> !gs.isGameOver },
                isRollingDice = false,
                rollingPlayerColor = null,
                sixCelebrationColor = null,
                isAnimatingMove = false,
                activeTokenAnim = null,
                returningTokenAnims = emptyList(),
            )
        }
        syncMusicPlayback()
    }

    fun exitMatchWithoutSaving() {
        soundManager.playTap()
        cancelTurnJobs()
        gameController.reset()
        repository.clearSavedGame()
        lastConfig = null
        _uiState.update {
            it.copy(
                currentScreen = LudoScreen.HOME,
                backStack = emptyList(),
                isPaused = false,
                showRestartConfirmDialog = false,
                showMoveHistorySheet = false,
                showAudioControlsDialog = false,
                showVictoryOverlay = false,
                gameState = null,
                savedGame = null,
                isRollingDice = false,
                rollingPlayerColor = null,
                sixCelebrationColor = null,
                isAnimatingMove = false,
                activeTokenAnim = null,
                returningTokenAnims = emptyList(),
            )
        }
        syncMusicPlayback()
    }

    // -------------------------------------------------------------------------
    // Dialogs & Profile
    // -------------------------------------------------------------------------

    fun openComingSoon() {
        soundManager.playTap()
        _uiState.update { it.copy(showComingSoonDialog = true) }
    }

    fun dismissComingSoon() = _uiState.update { it.copy(showComingSoonDialog = false) }

    fun openDailyReward() {
        soundManager.playTap()
        _uiState.update { it.copy(showDailyRewardDialog = true, lastDailyClaimedCoins = null) }
    }

    fun dismissDailyReward() = _uiState.update { it.copy(showDailyRewardDialog = false) }

    fun claimDailyReward() {
        val state = _uiState.value
        val today = state.todayEpochDay
        if (!state.profile.canClaimDailyReward(today)) return

        val isConsecutive = state.profile.lastDailyClaimDayEpoch == today - 1
        val nextStreak = if (isConsecutive) state.profile.dailyStreak + 1 else 1
        val reward = GuestProfile.DAILY_REWARDS[((nextStreak - 1) % GuestProfile.DAILY_REWARDS.size)]

        var updatedProfile = state.profile.copy(
            coins = state.profile.coins + reward,
            lastDailyClaimDayEpoch = today,
            dailyStreak = nextStreak,
            totalDailyClaims = state.profile.totalDailyClaims + 1,
        )
        var updatedStats = state.stats.copy(totalCoinsEarned = state.stats.totalCoinsEarned + reward)
        val achResult = evaluateAchievements(updatedStats, updatedProfile)
        updatedStats = achResult.stats
        updatedProfile = achResult.profile

        repository.saveProfile(updatedProfile)
        repository.saveStats(updatedStats)
        soundManager.playCoin()
        com.ludopeak.game.analytics.AnalyticsTracker.logDailyRewardClaimed(
            context = getApplication(),
            coins = reward,
            streak = nextStreak,
        )

        _uiState.update {
            it.copy(
                profile = updatedProfile,
                stats = updatedStats,
                lastDailyClaimedCoins = reward,
            )
        }
        if (achResult.unlockedNames.isNotEmpty()) {
            showToast("Achievement unlocked: ${achResult.unlockedNames.first()}!")
        }
    }

    /**
     * Awards bonus virtual coins strictly after AdMob confirms the user earned the reward.
     * Guards against non-positive values and persists atomically to local storage.
     */
    fun grantRewardedAdCoins(
        amount: Int = com.ludopeak.game.ads.AdFrequencyController.REWARDED_AD_COINS,
        placement: String = "rewards_screen",
    ) {
        if (amount <= 0) return
        val state = _uiState.value
        var updatedProfile = state.profile.copy(
            coins = state.profile.coins + amount,
        )
        var updatedStats = state.stats.copy(
            totalCoinsEarned = state.stats.totalCoinsEarned + amount,
        )
        val achResult = evaluateAchievements(updatedStats, updatedProfile)
        updatedStats = achResult.stats
        updatedProfile = achResult.profile

        repository.saveProfile(updatedProfile)
        repository.saveStats(updatedStats)
        soundManager.playCoin()
        com.ludopeak.game.analytics.AnalyticsTracker.logAdRewardEarned(
            context = getApplication(),
            placement = placement,
            coins = amount,
        )

        _uiState.update {
            it.copy(
                profile = updatedProfile,
                stats = updatedStats,
            )
        }
        if (achResult.unlockedNames.isNotEmpty()) {
            showToast("+$amount Coins! Achievement: ${achResult.unlockedNames.first()}!")
        } else {
            showToast("+$amount Bonus Coins earned!")
        }
    }

    fun onCloudAuthChanged(email: String?) {
        _uiState.update {
            it.copy(
                cloudUserEmail = email,
                cloudSyncMessage = if (email.isNullOrBlank()) null else "Signed in • Ready to sync",
            )
        }
        if (!email.isNullOrBlank()) {
            syncWithCloud()
        }
    }

    fun onCloudAuthError(message: String) {
        _uiState.update { it.copy(cloudSyncMessage = "Sign-in error: $message") }
    }

    fun syncWithCloud() {
        val state = _uiState.value
        if (!state.isOnline) {
            _uiState.update { it.copy(cloudSyncMessage = "Offline — connect to sync.") }
            return
        }
        if (state.cloudUserEmail.isNullOrBlank() || state.isCloudSyncing) return

        _uiState.update { it.copy(isCloudSyncing = true, cloudSyncMessage = "Syncing with Firebase...") }
        viewModelScope.launch {
            val remoteResult = cloudSyncRepository.fetchProfile()
            if (remoteResult.isFailure) {
                val msg = remoteResult.exceptionOrNull()?.localizedMessage ?: "Cloud sync failed."
                _uiState.update { it.copy(isCloudSyncing = false, cloudSyncMessage = "Sync failed: $msg") }
                return@launch
            }

            // Merge non-destructively: keep the higher coin balance & match count when restoring
            val remote = remoteResult.getOrNull()
            var profileToPush = _uiState.value.profile
            val statsToPush = _uiState.value.stats
            if (remote != null && remote.coins > profileToPush.coins.toLong()) {
                profileToPush = profileToPush.copy(coins = remote.coins.toInt())
                repository.saveProfile(profileToPush)
                _uiState.update { it.copy(profile = profileToPush) }
            }

            val pushProfileRes = cloudSyncRepository.pushProfile(profileToPush, statsToPush)
            if (pushProfileRes.isFailure) {
                val msg = pushProfileRes.exceptionOrNull()?.localizedMessage ?: "Upload failed."
                _uiState.update { it.copy(isCloudSyncing = false, cloudSyncMessage = "Sync failed: $msg") }
                return@launch
            }

            statsToPush.recentMatches.take(5).forEach { match ->
                cloudSyncRepository.pushMatchSummary(match)
            }

            _uiState.update {
                it.copy(
                    isCloudSyncing = false,
                    cloudSyncMessage = "Synced to Firebase just now",
                )
            }
        }
    }

    fun openMatchDetail(match: MatchSummary) {
        soundManager.playTap()
        _uiState.update { it.copy(selectedMatchDetail = match) }
    }

    fun dismissMatchDetail() {
        _uiState.update { it.copy(selectedMatchDetail = null) }
    }

    fun openProfileEditor() {
        soundManager.playTap()
        _uiState.update { it.copy(showProfileEditorDialog = true) }
    }

    fun dismissProfileEditor() = _uiState.update { it.copy(showProfileEditorDialog = false) }

    fun updateProfile(
        nickname: String,
        avatarId: Int,
        bio: String = _uiState.value.profile.bio,
        accentFrameId: Int = _uiState.value.profile.accentFrameId,
        favoriteColor: PlayerColor = _uiState.value.profile.favoriteColor,
    ) {
        val cleanName = nickname.trim().take(18).ifBlank { GuestProfile.DEFAULT_NICKNAME }
        val cleanBio = bio.trim().take(48).ifBlank { GuestProfile.DEFAULT_BIO }
        val updated = _uiState.value.profile.copy(
            nickname = cleanName,
            avatarId = avatarId.coerceIn(0, com.ludopeak.game.ui.components.AVATAR_PRESETS.lastIndex),
            bio = cleanBio,
            accentFrameId = accentFrameId.coerceIn(0, com.ludopeak.game.ui.components.PROFILE_FRAME_PRESETS.lastIndex),
            favoriteColor = favoriteColor,
        )
        repository.saveProfile(updated)
        soundManager.playTap()
        _uiState.update { state ->
            val updatedPlayers = SetupDraft.defaultPlayers(
                mode = state.setupDraft.mode,
                count = state.setupDraft.playerCount,
                difficulty = state.setupDraft.aiDifficulty,
                guestName = updated.nickname,
                guestAvatarId = updated.avatarId,
                preferredColor = updated.favoriteColor,
            ).mapIndexed { idx, def ->
                val existing = state.setupDraft.players.getOrNull(idx)
                if (idx == 0 || existing == null) def else existing.copy(color = def.color)
            }
            state.copy(
                profile = updated,
                showProfileEditorDialog = false,
                setupDraft = state.setupDraft.copy(players = updatedPlayers),
            )
        }
        showToast("Profile saved locally!")
    }

    // -------------------------------------------------------------------------
    // Settings
    // -------------------------------------------------------------------------

    fun setThemeMode(mode: com.ludopeak.game.data.ThemeMode) {
        soundManager.playTap()
        updateSettings { it.copy(themeMode = mode) }
    }

    fun setBoardTheme(boardTheme: com.ludopeak.game.data.BoardTheme) {
        soundManager.playTap()
        updateSettings { it.copy(boardTheme = boardTheme) }
        showToast("Board theme: ${boardTheme.label}")
    }

    fun toggleSound() {
        val next = !_uiState.value.settings.soundEnabled
        updateSettings { it.copy(soundEnabled = next) }
        soundManager.soundEnabled = next
        if (next) soundManager.playTap()
    }

    fun toggleMusic() {
        val next = !_uiState.value.settings.musicEnabled
        updateSettings { it.copy(musicEnabled = next) }
        soundManager.musicEnabled = next
        syncMusicPlayback()
        soundManager.playTap()
    }

    fun setMasterVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        updateSettings { it.copy(masterVolume = clamped) }
        soundManager.applyMasterVolume(clamped)
        syncMusicPlayback()
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        updateSettings { it.copy(musicVolume = clamped) }
        soundManager.applyMusicVolume(clamped)
        syncMusicPlayback()
    }

    fun setSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        updateSettings { it.copy(sfxVolume = clamped) }
        soundManager.sfxVolume = clamped
    }

    fun setDiceStyle(style: com.ludopeak.game.data.DiceStyle) {
        soundManager.playTap()
        updateSettings { it.copy(diceStyle = style) }
        showToast("Dice style: ${style.label}")
    }

    fun setTokenStyle(style: com.ludopeak.game.data.TokenStyle) {
        soundManager.playTap()
        updateSettings { it.copy(tokenStyle = style) }
        showToast("Token style: ${style.label}")
    }

    fun setDefaultGameMode(mode: GameMode) {
        soundManager.playTap()
        updateSettings { it.copy(defaultGameMode = mode) }
        val setupMode = if (mode == GameMode.QUICK_PLAY) GameMode.COMPUTER else mode
        _uiState.update { state ->
            state.copy(
                setupDraft = state.setupDraft.copy(
                    mode = setupMode,
                    players = SetupDraft.defaultPlayers(
                        mode = setupMode,
                        count = state.setupDraft.playerCount,
                        difficulty = state.settings.defaultAiDifficulty,
                        guestName = state.profile.nickname,
                        guestAvatarId = state.profile.avatarId,
                        preferredColor = state.profile.favoriteColor,
                    ),
                ),
            )
        }
    }

    fun setDefaultAiDifficulty(difficulty: AiDifficulty) {
        soundManager.playTap()
        updateSettings { it.copy(defaultAiDifficulty = difficulty) }
        _uiState.update { state ->
            val updatedPlayers = state.setupDraft.players.map {
                if (it.isAi) it.copy(aiDifficulty = difficulty) else it
            }
            state.copy(
                setupDraft = state.setupDraft.copy(
                    aiDifficulty = difficulty,
                    players = updatedPlayers,
                ),
            )
        }
    }

    fun toggleDiceAnimation() {
        soundManager.playTap()
        updateSettings { it.copy(diceAnimationEnabled = !it.diceAnimationEnabled) }
    }

    fun toggleTokenAnimation() {
        soundManager.playTap()
        updateSettings { it.copy(tokenAnimationEnabled = !it.tokenAnimationEnabled) }
    }

    fun setNetworkOnlineForTest(online: Boolean) {
        _uiState.update { it.copy(isOnline = online) }
    }

    /** Safely saves any active unfinished match when app goes to background or closes unexpectedly. */
    fun onAppBackgrounded() {
        soundManager.stopBackgroundMusic()
        val active = gameController.state.value ?: _uiState.value.gameState
        if (active != null && !active.isGameOver) {
            repository.saveGame(active)
            _uiState.update { it.copy(gameState = active, savedGame = active) }
        } else if (active != null && active.isGameOver) {
            repository.clearSavedGame()
            recordCompletedMatch(active)
            _uiState.update { it.copy(gameState = active, savedGame = null) }
        }
        cancelTurnJobs()
    }

    fun toggleVibration() {
        val next = !_uiState.value.settings.vibrationEnabled
        updateSettings { it.copy(vibrationEnabled = next) }
        soundManager.vibrationEnabled = next
        if (next) soundManager.playTap()
    }

    fun openAudioControls() {
        soundManager.playTap()
        _uiState.update { it.copy(showAudioControlsDialog = true) }
    }

    fun dismissAudioControls() {
        _uiState.update { it.copy(showAudioControlsDialog = false) }
    }

    fun openMoveHistory() {
        soundManager.playTap()
        _uiState.update { it.copy(showMoveHistorySheet = true) }
    }

    fun dismissMoveHistory() {
        _uiState.update { it.copy(showMoveHistorySheet = false) }
    }

    private fun syncMusicPlayback() {
        val state = _uiState.value
        val shouldPlay = state.currentScreen == LudoScreen.BOARD &&
            !state.isPaused &&
            state.settings.musicEnabled &&
            (state.settings.masterVolume * state.settings.musicVolume) > 0.01f
        soundManager.updateMusicState(shouldPlay)
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        soundManager.playTap()
        updateSettings { it.copy(animationSpeed = speed) }
    }

    fun toggleHighlightValidMoves() {
        soundManager.playTap()
        updateSettings { it.copy(highlightValidMoves = !it.highlightValidMoves) }
    }

    fun toggleConfirmRestart() {
        soundManager.playTap()
        updateSettings { it.copy(confirmRestart = !it.confirmRestart) }
    }

    fun resetAllStats() {
        soundManager.playTap()
        val fresh = repository.resetStats()
        _uiState.update { it.copy(stats = fresh) }
        showToast("Statistics reset.")
    }

    fun resetAllProgress() {
        soundManager.playTap()
        cancelTurnJobs()
        val (freshProfile, freshStats) = repository.resetAllProgress()
        lastConfig = null
        _uiState.update { state ->
            state.copy(
                profile = freshProfile,
                stats = freshStats,
                savedGame = null,
                gameState = null,
                isPaused = false,
                isRollingDice = false,
                rollingPlayerColor = null,
                playerDiceValues = emptyMap(),
                sixCelebrationColor = null,
                aiThinkingColor = null,
                aiReactionColor = null,
                aiReactionLabel = null,
                isAnimatingMove = false,
                activeTokenAnim = null,
                returningTokenAnims = emptyList(),
                captureBurst = null,
                showVictoryOverlay = false,
                lastMatchSummary = null,
                lastUnlockedAchievements = emptyList(),
                lastDailyClaimedCoins = null,
                showDailyRewardDialog = false,
                showProfileEditorDialog = false,
                showRestartConfirmDialog = false,
                showMoveHistorySheet = false,
                showAudioControlsDialog = false,
                selectedMatchDetail = null,
                setupDraft = SetupDraft(
                    mode = GameMode.COMPUTER,
                    playerCount = 2,
                    aiDifficulty = AiDifficulty.MEDIUM,
                    players = SetupDraft.defaultPlayers(
                        mode = GameMode.COMPUTER,
                        count = 2,
                        difficulty = AiDifficulty.MEDIUM,
                        guestName = freshProfile.nickname,
                        guestAvatarId = freshProfile.avatarId,
                        preferredColor = freshProfile.favoriteColor,
                    ),
                ),
            )
        }
        syncMusicPlayback()
        showToast("All local progress reset.")
    }

    private fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val updated = transform(_uiState.value.settings)
        repository.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    // -------------------------------------------------------------------------
    // Game Setup & Launch
    // -------------------------------------------------------------------------

    fun selectModeForSetup(mode: GameMode) {
        val state = _uiState.value
        val draft = SetupDraft(
            mode = mode,
            playerCount = 2,
            aiDifficulty = state.setupDraft.aiDifficulty,
            players = SetupDraft.defaultPlayers(
                mode = mode,
                count = 2,
                difficulty = state.setupDraft.aiDifficulty,
                guestName = state.profile.nickname,
                guestAvatarId = state.profile.avatarId,
                preferredColor = state.profile.favoriteColor,
            ),
        )
        _uiState.update { it.copy(setupDraft = draft) }
        navigateTo(LudoScreen.PLAYER_SETUP)
    }

    fun setSetupMode(mode: GameMode) {
        soundManager.playTap()
        val state = _uiState.value
        val draft = state.setupDraft
        if (draft.mode == mode) return
        val updatedPlayers = draft.players.mapIndexed { idx, p ->
            val shouldBeAi = mode != GameMode.LOCAL && idx > 0
            val defaultName = if (shouldBeAi) {
                SetupDraft.AI_NAMES[(idx - 1) % SetupDraft.AI_NAMES.size]
            } else if (idx == 0) {
                p.name.ifBlank { state.profile.nickname }
            } else {
                if (p.isAi) "Player ${idx + 1}" else p.name.ifBlank { "Player ${idx + 1}" }
            }
            p.copy(
                isAi = shouldBeAi,
                name = defaultName,
                aiDifficulty = draft.aiDifficulty,
            )
        }
        _uiState.update {
            it.copy(setupDraft = draft.copy(mode = mode, players = updatedPlayers))
        }
    }

    fun setSetupPlayerCount(count: Int) {
        soundManager.playTap()
        val clamped = count.coerceIn(2, 4)
        val state = _uiState.value
        val draft = state.setupDraft
        val defaults = SetupDraft.defaultPlayers(
            mode = draft.mode,
            count = clamped,
            difficulty = draft.aiDifficulty,
            guestName = state.profile.nickname,
            guestAvatarId = state.profile.avatarId,
            preferredColor = state.profile.favoriteColor,
        )
        // Preserve already-customized names/avatars/AI flags for kept seats while keeping colors unique.
        val usedColors = mutableSetOf<PlayerColor>()
        val newPlayers = defaults.mapIndexed { idx, def ->
            val existing = draft.players.getOrNull(idx)
            val chosenColor = when {
                existing != null && existing.color !in usedColors -> existing.color
                def.color !in usedColors -> def.color
                else -> PlayerColor.entries.first { it !in usedColors }
            }
            usedColors += chosenColor
            existing?.copy(color = chosenColor) ?: def.copy(color = chosenColor)
        }
        _uiState.update {
            it.copy(setupDraft = draft.copy(playerCount = clamped, players = newPlayers))
        }
    }

    fun setSetupDifficulty(difficulty: AiDifficulty) {
        soundManager.playTap()
        _uiState.update { state ->
            val draft = state.setupDraft
            val updatedPlayers = draft.players.map {
                if (it.isAi) it.copy(aiDifficulty = difficulty) else it
            }
            state.copy(setupDraft = draft.copy(aiDifficulty = difficulty, players = updatedPlayers))
        }
    }

    fun updateSetupPlayerName(index: Int, name: String) {
        _uiState.update { state ->
            val list = state.setupDraft.players.toMutableList()
            if (index in list.indices) {
                list[index] = list[index].copy(name = name.take(18))
            }
            state.copy(setupDraft = state.setupDraft.copy(players = list))
        }
    }

    fun updateSetupPlayerAvatar(index: Int, avatarId: Int) {
        soundManager.playTap()
        _uiState.update { state ->
            val list = state.setupDraft.players.toMutableList()
            if (index in list.indices) {
                list[index] = list[index].copy(
                    avatarId = avatarId.coerceIn(0, com.ludopeak.game.ui.components.AVATAR_PRESETS.lastIndex),
                )
            }
            state.copy(setupDraft = state.setupDraft.copy(players = list))
        }
    }

    fun toggleSetupPlayerIsAi(index: Int) {
        soundManager.playTap()
        val state = _uiState.value
        val list = state.setupDraft.players.toMutableList()
        if (index !in list.indices) return
        val target = list[index]
        val nextIsAi = !target.isAi
        if (nextIsAi && list.count { !it.isAi } <= 1) {
            showToast("At least one Human player is required.")
            return
        }
        val nextName = if (nextIsAi && target.name.startsWith("Player ")) {
            SetupDraft.AI_NAMES[(index - 1).coerceAtLeast(0) % SetupDraft.AI_NAMES.size]
        } else if (!nextIsAi && target.name.startsWith("Bot ")) {
            if (index == 0) state.profile.nickname else "Player ${index + 1}"
        } else {
            target.name
        }
        list[index] = target.copy(isAi = nextIsAi, name = nextName)
        val effectiveMode = if (list.any { it.isAi }) GameMode.COMPUTER else GameMode.LOCAL
        _uiState.update {
            it.copy(setupDraft = it.setupDraft.copy(mode = effectiveMode, players = list))
        }
    }

    fun updateSetupPlayerDifficulty(index: Int, difficulty: AiDifficulty) {
        soundManager.playTap()
        _uiState.update { state ->
            val list = state.setupDraft.players.toMutableList()
            if (index in list.indices && list[index].isAi) {
                list[index] = list[index].copy(aiDifficulty = difficulty)
            }
            state.copy(setupDraft = state.setupDraft.copy(players = list))
        }
    }

    /** Assign a board color to player [index]; swaps cleanly if another player already uses it. */
    fun updateSetupPlayerColor(index: Int, color: PlayerColor) {
        soundManager.playTap()
        _uiState.update { state ->
            val list = state.setupDraft.players.toMutableList()
            if (index !in list.indices) return@update state
            val oldColor = list[index].color
            if (oldColor == color) return@update state
            val conflictIdx = list.indexOfFirst { it.color == color }
            list[index] = list[index].copy(color = color)
            if (conflictIdx >= 0 && conflictIdx != index) {
                list[conflictIdx] = list[conflictIdx].copy(color = oldColor)
            }
            state.copy(setupDraft = state.setupDraft.copy(players = list))
        }
    }

    fun startQuickPlay() {
        soundManager.playTap()
        val state = _uiState.value
        val profile = state.profile
        val defaultDiff = state.settings.defaultAiDifficulty
        val config = GameConfig(
            mode = GameMode.QUICK_PLAY,
            players = SetupDraft.defaultPlayers(
                mode = GameMode.COMPUTER,
                count = 2,
                difficulty = defaultDiff,
                guestName = profile.nickname,
                guestAvatarId = profile.avatarId,
                preferredColor = profile.favoriteColor,
            ),
        )
        startGame(config)
    }

    fun startConfiguredGame() {
        soundManager.playTap()
        val draft = _uiState.value.setupDraft
        val validation = draft.validate()
        if (!validation.isValid) {
            showToast(validation.issues.firstOrNull() ?: "Please fix player settings first.")
            return
        }
        val cleaned = draft.players.map { p -> p.copy(name = p.name.trim()) }
        val effectiveMode = if (cleaned.any { it.isAi }) GameMode.COMPUTER else GameMode.LOCAL
        startGame(GameConfig(mode = effectiveMode, players = cleaned))
    }

    fun startGame(config: GameConfig) {
        cancelTurnJobs()
        lastConfig = config
        gameController.dispatch(com.ludopeak.game.game.GameAction.StartGame(config))
        val fresh = gameController.state.value ?: return
        repository.saveGame(fresh)
        val initialDice = fresh.players.associate { it.color to 1 }
        _uiState.update {
            it.copy(
                gameState = fresh,
                savedGame = fresh,
                currentScreen = LudoScreen.BOARD,
                backStack = listOf(LudoScreen.HOME),
                isPaused = false,
                isRollingDice = false,
                rollingPlayerColor = null,
                isAnimatingMove = false,
                displayingDiceFace = 1,
                playerDiceValues = initialDice,
                sixCelebrationColor = null,
                aiThinkingColor = null,
                aiReactionColor = null,
                aiReactionLabel = null,
                activeTokenAnim = null,
                returningTokenAnims = emptyList(),
                captureBurst = null,
                showVictoryOverlay = false,
                lastMatchSummary = null,
                lastUnlockedAchievements = emptyList(),
                showRestartConfirmDialog = false,
                showMoveHistorySheet = false,
                showAudioControlsDialog = false,
            )
        }
        syncMusicPlayback()
        com.ludopeak.game.analytics.AnalyticsTracker.logMatchStarted(
            context = getApplication(),
            mode = config.mode,
            playerCount = config.players.size,
        )
        scheduleAiTurnIfNeeded()
    }

    fun resumeSavedGame() {
        soundManager.playTap()
        val saved = _uiState.value.savedGame ?: return
        cancelTurnJobs()
        lastConfig = GameConfig(
            mode = saved.mode,
            players = saved.players.map {
                PlayerSetupConfig(it.color, it.name, it.avatarId, it.isAi, it.aiDifficulty)
            },
        )
        gameController.dispatch(com.ludopeak.game.game.GameAction.RestoreGame(saved))
        val restored = gameController.state.value ?: return
        val restoredDice = restored.players.associate { player ->
            val lastForPlayer = restored.moveHistory.lastOrNull {
                it.playerColor == player.color && it.diceValue != null
            }?.diceValue ?: 1
            player.color to lastForPlayer
        }
        _uiState.update {
            it.copy(
                gameState = restored,
                currentScreen = LudoScreen.BOARD,
                backStack = listOf(LudoScreen.HOME),
                isPaused = false,
                isRollingDice = false,
                rollingPlayerColor = null,
                isAnimatingMove = false,
                displayingDiceFace = saved.lastDiceValue ?: 1,
                playerDiceValues = restoredDice,
                sixCelebrationColor = null,
                aiThinkingColor = null,
                aiReactionColor = null,
                aiReactionLabel = null,
                activeTokenAnim = null,
                returningTokenAnims = emptyList(),
                captureBurst = null,
                showVictoryOverlay = false,
                showMoveHistorySheet = false,
                showAudioControlsDialog = false,
            )
        }
        syncMusicPlayback()
        scheduleAiTurnIfNeeded()
    }

    fun playAgain() {
        soundManager.playTap()
        val cfg = lastConfig ?: _uiState.value.gameState?.let { gs ->
            GameConfig(
                mode = gs.mode,
                players = gs.players.map {
                    PlayerSetupConfig(it.color, it.name, it.avatarId, it.isAi, it.aiDifficulty)
                },
            )
        }
        if (cfg != null) {
            startGame(cfg)
        } else {
            navigateTo(LudoScreen.MODE_SELECT, clearStack = true)
        }
    }

    // -------------------------------------------------------------------------
    // Pause & Restart
    // -------------------------------------------------------------------------

    fun pauseGame() {
        soundManager.playTap()
        cancelTurnJobs()
        val synced = gameController.state.value ?: _uiState.value.gameState
        if (synced != null && !synced.isGameOver) {
            repository.saveGame(synced)
        }
        _uiState.update {
            it.copy(
                gameState = synced ?: it.gameState,
                savedGame = synced?.takeIf { gs -> !gs.isGameOver } ?: it.savedGame,
                isPaused = true,
                isRollingDice = false,
                rollingPlayerColor = null,
                isAnimatingMove = false,
                activeTokenAnim = null,
                returningTokenAnims = emptyList(),
                aiThinkingColor = null,
            )
        }
        syncMusicPlayback()
    }

    fun resumeGame() {
        soundManager.playTap()
        _uiState.update {
            it.copy(
                isPaused = false,
                showRestartConfirmDialog = false,
                showAudioControlsDialog = false,
            )
        }
        syncMusicPlayback()
        scheduleAiTurnIfNeeded()
    }

    fun requestRestart() {
        soundManager.playTap()
        if (_uiState.value.settings.confirmRestart) {
            _uiState.update { it.copy(showRestartConfirmDialog = true) }
        } else {
            confirmRestart()
        }
    }

    fun dismissRestartConfirm() = _uiState.update { it.copy(showRestartConfirmDialog = false) }

    fun confirmRestart() {
        _uiState.update { it.copy(showRestartConfirmDialog = false, isPaused = false) }
        playAgain()
    }

    // -------------------------------------------------------------------------
    // Active Gameplay (Human + AI)
    // -------------------------------------------------------------------------

    /**
     * Rolls strictly for the active human player when tapping their own dedicated dice zone.
     * Tapping any inactive player's zone or AI player's zone is ignored completely.
     */
    fun onDiceClicked(playerColor: PlayerColor? = null) {
        val state = _uiState.value
        val gs = state.gameState ?: return
        if (state.isPaused || state.isRollingDice || state.isAnimatingMove || gs.isGameOver) return
        if (gs.phase != TurnPhase.WAIT_FOR_ROLL || gs.currentPlayer.isAi) return
        if (playerColor != null && playerColor != gs.currentPlayer.color) return
        performDiceRoll()
    }

    fun onTokenClicked(playerIndex: Int, tokenId: Int) {
        val state = _uiState.value
        val gs = state.gameState ?: return
        if (state.isPaused || state.isRollingDice || state.isAnimatingMove || gs.isGameOver) return
        if (gs.phase != TurnPhase.WAIT_FOR_MOVE) return
        if (gs.currentPlayerIndex != playerIndex || gs.currentPlayer.isAi) return
        if (tokenId !in gs.validMoveTokenIds) {
            showToast("Choose a glowing highlighted token!")
            return
        }
        performTokenMove(tokenId)
    }

    private fun performDiceRoll() {
        turnActionJob?.cancel()
        turnActionJob = viewModelScope.launch {
            val gs = _uiState.value.gameState ?: return@launch
            if (gs.isGameOver || gs.phase != TurnPhase.WAIT_FOR_ROLL) return@launch
            val rollingPlayer = gs.currentPlayer
            val rollingColor = rollingPlayer.color
            val speed = _uiState.value.settings.animationSpeed
            val animateDice = _uiState.value.settings.diceAnimationEnabled

            _uiState.update {
                it.copy(
                    isRollingDice = animateDice,
                    rollingPlayerColor = if (animateDice) rollingColor else null,
                    aiThinkingColor = null,
                    sixCelebrationColor = null,
                )
            }
            soundManager.playDiceRoll()

            if (animateDice) {
                val rollTicks = if (speed == AnimationSpeed.FAST) 6 else 9
                repeat(rollTicks) { tick ->
                    val face = Random.nextInt(1, 7)
                    _uiState.update { state ->
                        state.copy(
                            displayingDiceFace = face,
                            playerDiceValues = state.playerDiceValues + (rollingColor to face),
                        )
                    }
                    // Subtle deceleration near the end of the roll for realistic feel
                    val extraDelay = if (tick >= rollTicks - 2) (tick - (rollTicks - 3)) * 38L else 0L
                    delay(speed.diceTickMs + extraDelay)
                }
            }

            if (_uiState.value.isPaused || _uiState.value.currentScreen != LudoScreen.BOARD) {
                _uiState.update { it.copy(isRollingDice = false, rollingPlayerColor = null) }
                return@launch
            }

            val events = gameController.dispatch(com.ludopeak.game.game.GameAction.RollDice())
            val nextState = gameController.state.value ?: return@launch
            val rolledVal = nextState.lastDiceValue ?: 1
            soundManager.playDiceLand(rolledVal)

            _uiState.update { state ->
                state.copy(
                    isRollingDice = false,
                    rollingPlayerColor = null,
                    displayingDiceFace = rolledVal,
                    playerDiceValues = state.playerDiceValues + (rollingColor to rolledVal),
                    gameState = nextState,
                    savedGame = if (nextState.isGameOver) null else nextState,
                )
            }
            repository.saveGame(nextState)

            if (rolledVal == 6) {
                triggerSixCelebration(rollingColor)
                soundManager.playSixCelebration()
                if (rollingPlayer.isAi) {
                    triggerAiReaction(
                        rollingColor,
                        LudoAiEngine.reactionForOutcome(rollingPlayer.aiDifficulty, rolledSix = true),
                    )
                }
            }

            var turnChanged = false
            events.forEach { ev ->
                when (ev) {
                    is GameEvent.TurnForfeitedThreeSixes -> {
                        soundManager.playSkip()
                        if (rollingPlayer.isAi) {
                            triggerAiReaction(
                                rollingColor,
                                LudoAiEngine.reactionForOutcome(rollingPlayer.aiDifficulty, forfeitedThreeSixes = true),
                            )
                        }
                        showToast("THREE 6s! Turn forfeited.")
                        delay(650L)
                    }
                    is GameEvent.TurnSkippedNoMove -> {
                        soundManager.playSkip()
                        if (rollingPlayer.isAi) {
                            triggerAiReaction(
                                rollingColor,
                                LudoAiEngine.reactionForOutcome(rollingPlayer.aiDifficulty, skipped = true),
                            )
                        }
                        showToast("NO VALID MOVES")
                        delay(650L)
                    }
                    is GameEvent.TurnChanged -> {
                        turnChanged = true
                    }
                    else -> Unit
                }
            }
            if (turnChanged) {
                soundManager.playTurnChange()
            }

            scheduleAiTurnIfNeeded()
        }
    }

    private fun performTokenMove(tokenId: Int) {
        turnActionJob?.cancel()
        turnActionJob = viewModelScope.launch {
            val movingPlayer = gameController.state.value?.currentPlayer
            val preview = gameController.previewMove(tokenId) ?: run {
                scheduleAiTurnIfNeeded()
                return@launch
            }
            soundManager.playTokenSelect()
            val events = gameController.dispatch(com.ludopeak.game.game.GameAction.MoveToken(tokenId))
            if (events.isEmpty()) return@launch
            val nextState = gameController.state.value ?: return@launch

            // Immediately persist the authoritative post-move snapshot so pause/exit mid-animation never loses the move.
            if (nextState.isGameOver) {
                repository.clearSavedGame()
            } else {
                repository.saveGame(nextState)
            }

            val speed = _uiState.value.settings.animationSpeed
            val animateTokens = _uiState.value.settings.tokenAnimationEnabled
            _uiState.update { it.copy(isAnimatingMove = animateTokens, aiThinkingColor = null) }

            // Animate cell-by-cell hop along the authoritative path from MovePreview
            if (!animateTokens) {
                if (preview.releasesFromHome) soundManager.playRelease() else soundManager.playTokenLand()
            } else if (preview.releasesFromHome) {
                soundManager.playRelease()
                _uiState.update {
                    it.copy(
                        activeTokenAnim = ActiveTokenAnimation(
                            preview.playerIndex,
                            tokenId,
                            preview.stepPath.first(),
                            scale = 1.34f,
                        ),
                    )
                }
                delay(speed.stepDelayMs + 80L)
            } else {
                preview.stepPath.forEachIndexed { stepIdx, point ->
                    soundManager.playHop(stepIdx)
                    _uiState.update {
                        it.copy(
                            activeTokenAnim = ActiveTokenAnimation(
                                playerIndex = preview.playerIndex,
                                tokenId = tokenId,
                                point = point,
                                scale = if (stepIdx % 2 == 0) 1.24f else 1.12f,
                            ),
                        )
                    }
                    delay(speed.stepDelayMs)
                }
                soundManager.playTokenLand()
            }

            // Process side effects strictly from engine events
            var burst: CaptureBurstEffect? = null
            val capturedEvents = events.filterIsInstance<GameEvent.TokenCaptured>()
            var extraTurnEarned = false
            var turnChanged = false
            var enteredLane = false
            var finishedToken = false
            var landedSafe = false
            events.forEach { ev ->
                when (ev) {
                    is GameEvent.TokenCaptured -> {
                        soundManager.playCapture()
                        val cellPoint = LudoBoardGeometry.MAIN_TRACK[ev.globalCellIndex].toCenterPoint()
                        burst = CaptureBurstEffect(System.nanoTime(), cellPoint, ev.victimColor)
                        showToast("CAPTURED! ${nextState.players[ev.victimIndex].name} sent home!")
                    }
                    is GameEvent.EnteredHomeLane -> {
                        enteredLane = true
                        soundManager.playHomeEntry()
                        showToast("Entered safe Home Path!")
                    }
                    is GameEvent.TokenFinished -> {
                        finishedToken = true
                        soundManager.playTokenFinish()
                        showToast("TOKEN HOME! 🎉")
                    }
                    is GameEvent.TokenMoved -> {
                        if (ev.landedOnSafeCell && ev.toProgress in 0..50 && burst == null) {
                            landedSafe = true
                            soundManager.playSafeStar()
                        }
                    }
                    is GameEvent.ExtraTurn -> extraTurnEarned = true
                    is GameEvent.TurnChanged -> turnChanged = true
                    else -> Unit
                }
            }

            if (movingPlayer != null && movingPlayer.isAi) {
                val reaction = LudoAiEngine.reactionForOutcome(
                    difficulty = movingPlayer.aiDifficulty,
                    captured = capturedEvents.isNotEmpty(),
                    finished = finishedToken,
                    enteredHomeLane = enteredLane,
                    landedSafe = landedSafe,
                )
                triggerAiReaction(movingPlayer.color, reaction)
            }

            _uiState.update {
                it.copy(
                    gameState = nextState,
                    savedGame = if (nextState.isGameOver) null else nextState,
                    activeTokenAnim = null,
                    captureBurst = burst,
                )
            }

            // Smoothly animate captured opponent token(s) flying back to their home yard
            if (capturedEvents.isNotEmpty() && animateTokens) {
                val frames = if (speed == AnimationSpeed.FAST) 6 else 10
                val frameMs = if (speed == AnimationSpeed.FAST) 26L else 32L
                for (frame in 0..frames) {
                    val t = frame.toFloat() / frames.toFloat()
                    // Ease-in-out cubic interpolation back to each victim's exact home slot
                    val eased = if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).let { it * it * it } / 2f
                    val anims = capturedEvents.map { cap ->
                        val from = LudoBoardGeometry.MAIN_TRACK[cap.globalCellIndex].toCenterPoint()
                        val to = LudoBoardGeometry.getHomeSlotCenter(cap.victimColor, cap.victimTokenId)
                        ActiveTokenAnimation(
                            playerIndex = cap.victimIndex,
                            tokenId = cap.victimTokenId,
                            point = GridPoint(
                                row = from.row + (to.row - from.row) * eased,
                                col = from.col + (to.col - from.col) * eased,
                            ),
                            scale = 1.2f - (0.28f * t),
                        )
                    }
                    _uiState.update { it.copy(returningTokenAnims = anims) }
                    delay(frameMs)
                }
                _uiState.update { it.copy(returningTokenAnims = emptyList(), captureBurst = null) }
            } else if (burst != null) {
                delay(420L)
                _uiState.update { it.copy(captureBurst = null) }
            }

            _uiState.update { it.copy(isAnimatingMove = false) }

            if (extraTurnEarned && !nextState.isGameOver) {
                soundManager.playExtraTurn()
            } else if (turnChanged && !nextState.isGameOver) {
                soundManager.playTurnChange()
            }

            if (nextState.isGameOver) {
                repository.clearSavedGame()
                handleGameOver(nextState)
            } else {
                repository.saveGame(nextState)
                scheduleAiTurnIfNeeded()
            }
        }
    }

    private fun scheduleAiTurnIfNeeded() {
        val state = _uiState.value
        val gs = state.gameState ?: return
        if (state.isPaused || state.currentScreen != LudoScreen.BOARD || gs.isGameOver) {
            _uiState.update { it.copy(aiThinkingColor = null) }
            return
        }
        val active = gs.currentPlayer
        if (!active.isAi || active.hasWon) {
            _uiState.update { it.copy(aiThinkingColor = null) }
            return
        }

        turnActionJob?.cancel()
        turnActionJob = viewModelScope.launch {
            val isMovePhase = gs.phase == TurnPhase.WAIT_FOR_MOVE
            val thinkMs = LudoAiEngine.thinkingDelayMs(
                difficulty = active.aiDifficulty,
                speed = _uiState.value.settings.animationSpeed,
                isMovePhase = isMovePhase,
            )
            _uiState.update { it.copy(aiThinkingColor = active.color) }
            delay(thinkMs)

            val latest = _uiState.value
            val lgs = latest.gameState ?: run {
                _uiState.update { it.copy(aiThinkingColor = null) }
                return@launch
            }
            if (latest.isPaused || latest.currentScreen != LudoScreen.BOARD || lgs.isGameOver || !lgs.currentPlayer.isAi) {
                _uiState.update { it.copy(aiThinkingColor = null) }
                return@launch
            }
            if (latest.isRollingDice || latest.isAnimatingMove) return@launch

            when (lgs.phase) {
                TurnPhase.WAIT_FOR_ROLL -> performDiceRoll()
                TurnPhase.WAIT_FOR_MOVE -> {
                    val chosen = LudoAiEngine.chooseMove(lgs, lgs.currentPlayer.aiDifficulty)
                    if (chosen != null && chosen in lgs.validMoveTokenIds) {
                        performTokenMove(chosen)
                    } else {
                        // Defensive safeguard against stale/empty valid moves — never stall or loop
                        _uiState.update { it.copy(aiThinkingColor = null) }
                    }
                }
                TurnPhase.GAME_OVER -> _uiState.update { it.copy(aiThinkingColor = null) }
            }
        }
    }

    private suspend fun handleGameOver(finalState: GameState) {
        if (!finalState.isGameOver || finalState.winnerIndex == null) return
        val winnerIdx = finalState.winnerIndex
        val winner = finalState.players.getOrNull(winnerIdx) ?: return
        val isLocalMode = finalState.mode == GameMode.LOCAL
        val humanWon = !winner.isAi

        if (isLocalMode || humanWon) {
            soundManager.playVictory()
        } else {
            soundManager.playDefeat()
        }
        _uiState.update { it.copy(showVictoryOverlay = true) }
        delay(950L)
        _uiState.update { it.copy(showVictoryOverlay = false) }

        val result = recordCompletedMatch(finalState) ?: return
        _uiState.update {
            it.copy(
                lastMatchSummary = result.first,
                lastUnlockedAchievements = result.second,
                currentScreen = LudoScreen.RESULT,
                backStack = listOf(LudoScreen.HOME),
                savedGame = null,
            )
        }
    }

    /**
     * Authoritatively records a finished match, awards virtual coins & XP, evaluates achievements,
     * and persists to local storage while strictly preventing duplicate awards for the same matchId.
     *
     * Returns null if the match is not finished or has no confirmed winner.
     */
    internal fun recordCompletedMatch(
        finalState: GameState,
        nowMillis: Long = System.currentTimeMillis(),
    ): Pair<MatchSummary, List<String>>? {
        if (!finalState.isGameOver) return null
        val winnerIdx = finalState.winnerIndex ?: return null
        val winner = finalState.players.getOrNull(winnerIdx) ?: return null

        val prevStats = _uiState.value.stats
        // Strict duplicate reward guard: never double-award coins, XP, wins, or history for the same gameId
        if (finalState.gameId in prevStats.processedMatchIds) {
            val existing = prevStats.recentMatches.firstOrNull { it.matchId == finalState.gameId }
            return existing?.let { it to emptyList() }
        }

        val isLocalMode = finalState.mode == GameMode.LOCAL
        val primaryPlayer = finalState.players.firstOrNull { !it.isAi } ?: winner
        val humanWon = !winner.isAi
        val aiOpponents = finalState.players.filter { it.isAi }
        val aiDiff = aiOpponents.maxByOrNull { it.aiDifficulty.ordinal }?.aiDifficulty
        val durationSeconds = ((nowMillis - finalState.startedAtMillis) / 1000L).coerceAtLeast(1L)

        val baseCoinsEarned = when {
            isLocalMode -> 60
            humanWon && aiDiff != null -> aiDiff.winCoins + if (aiOpponents.size >= 2) (aiOpponents.size - 1) * 35 else 0
            else -> 25
        }

        val rankingIndices = if (finalState.rankingOrder.size == finalState.players.size) {
            finalState.rankingOrder
        } else {
            LudoEngine.computeRanking(finalState.players, winnerIdx)
        }

        val playerResults = rankingIndices.mapIndexed { pos, pIdx ->
            val p = finalState.players[pIdx]
            MatchPlayerResult(
                name = p.name,
                color = p.color,
                isAi = p.isAi,
                aiDifficulty = if (p.isAi) p.aiDifficulty else null,
                rank = pos + 1,
                finishedTokens = p.finishedCount,
                captures = p.captures,
                sixesRolled = p.sixesRolled,
                avatarId = p.avatarId,
                timesCaptured = p.timesCaptured,
            )
        }

        val levelBefore = prevStats.level
        val xpBefore = prevStats.totalXp
        val newWinStreak = if (!isLocalMode && humanWon) {
            prevStats.currentWinStreak + 1
        } else if (!isLocalMode) {
            0
        } else {
            prevStats.currentWinStreak
        }
        val bestStreak = maxOf(prevStats.bestWinStreak, newWinStreak)
        val isFlawlessWin = !isLocalMode && humanWon && primaryPlayer.timesCaptured == 0
        val finishedAllFour = primaryPlayer.finishedCount == com.ludopeak.game.game.LudoConstants.TOKENS_PER_PLAYER
        val defeatedMultiAi = !isLocalMode && humanWon && aiOpponents.size >= 2

        val preAchStats = prevStats.copy(
            gamesPlayed = prevStats.gamesPlayed + 1,
            gamesWon = prevStats.gamesWon + if (!isLocalMode && humanWon) 1 else 0,
            gamesLost = prevStats.gamesLost + if (!isLocalMode && !humanWon) 1 else 0,
            tokensCaptured = prevStats.tokensCaptured + primaryPlayer.captures,
            tokensFinished = prevStats.tokensFinished + primaryPlayer.finishedCount,
            sixesRolled = prevStats.sixesRolled + primaryPlayer.sixesRolled,
            aiWinsEasy = prevStats.aiWinsEasy + if (!isLocalMode && humanWon && aiDiff == AiDifficulty.EASY) 1 else 0,
            aiWinsMedium = prevStats.aiWinsMedium + if (!isLocalMode && humanWon && aiDiff == AiDifficulty.MEDIUM) 1 else 0,
            aiWinsHard = prevStats.aiWinsHard + if (!isLocalMode && humanWon && aiDiff == AiDifficulty.HARD) 1 else 0,
            localGamesPlayed = prevStats.localGamesPlayed + if (isLocalMode) 1 else 0,
            computerGamesPlayed = prevStats.computerGamesPlayed + if (finalState.mode == GameMode.COMPUTER) 1 else 0,
            quickPlayGamesPlayed = prevStats.quickPlayGamesPlayed + if (finalState.mode == GameMode.QUICK_PLAY) 1 else 0,
            flawlessWins = prevStats.flawlessWins + if (isFlawlessWin) 1 else 0,
            fourTokenFinishes = prevStats.fourTokenFinishes + if (finishedAllFour) 1 else 0,
            multiAiWins = prevStats.multiAiWins + if (defeatedMultiAi) 1 else 0,
            currentWinStreak = newWinStreak,
            bestWinStreak = bestStreak,
            totalCoinsEarned = prevStats.totalCoinsEarned + baseCoinsEarned,
        )
        val matchXpEarned = (preAchStats.totalXp - xpBefore).coerceAtLeast(0)

        val preAchProfile = _uiState.value.profile.copy(
            coins = _uiState.value.profile.coins + baseCoinsEarned,
        )

        val achResult = evaluateAchievements(preAchStats, preAchProfile)
        val levelAfter = achResult.stats.level

        val summary = MatchSummary(
            matchId = finalState.gameId,
            mode = finalState.mode,
            winnerName = winner.name,
            winnerColor = winner.color,
            winnerAvatarId = winner.avatarId,
            humanWon = humanWon,
            aiDifficulty = aiDiff,
            totalTurns = finalState.turnNumber,
            coinsEarned = baseCoinsEarned,
            timestampMillis = nowMillis,
            players = playerResults,
            durationSeconds = durationSeconds,
            xpEarned = matchXpEarned,
            achievementCoinsEarned = achResult.bonusCoins,
            achievementXpEarned = achResult.bonusXp,
            levelBefore = levelBefore,
            levelAfter = levelAfter,
            isLocalMatch = isLocalMode,
        )

        val finalStats = achResult.stats.copy(
            recentMatches = (listOf(summary) + prevStats.recentMatches.filterNot { it.matchId == summary.matchId }).take(50),
            processedMatchIds = (prevStats.processedMatchIds + finalState.gameId).distinct().takeLast(200),
        )
        val finalProfile = achResult.profile

        repository.saveStats(finalStats)
        repository.saveProfile(finalProfile)

        _uiState.update {
            it.copy(
                profile = finalProfile,
                stats = finalStats,
                lastMatchSummary = summary,
                lastUnlockedAchievements = achResult.unlockedNames,
                savedGame = null,
            )
        }
        com.ludopeak.game.analytics.AnalyticsTracker.logMatchCompleted(
            context = getApplication(),
            mode = summary.mode,
            humanWon = summary.humanWon,
            durationSeconds = summary.durationSeconds,
            totalTurns = summary.totalTurns,
        )
        return summary to achResult.unlockedNames
    }

    private data class AchievementEvalResult(
        val stats: PlayerStats,
        val profile: GuestProfile,
        val unlockedNames: List<String>,
        val bonusCoins: Int,
        val bonusXp: Int,
    )

    private fun evaluateAchievements(
        stats: PlayerStats,
        profile: GuestProfile,
    ): AchievementEvalResult {
        val unlockedIds = stats.unlockedAchievementIds.toMutableSet()
        val newlyUnlockedNames = mutableListOf<String>()
        var bonusCoins = 0
        var bonusXp = 0

        for (ach in AchievementsCatalog.ALL) {
            if (ach.id in unlockedIds) continue
            val progress = ach.progressProvider(stats, profile)
            if (progress >= ach.target) {
                unlockedIds += ach.id
                newlyUnlockedNames += ach.title
                bonusCoins += ach.rewardCoins
                bonusXp += ach.rewardXp
            }
        }

        val updatedStats = stats.copy(
            unlockedAchievementIds = unlockedIds.toList(),
            totalCoinsEarned = stats.totalCoinsEarned + bonusCoins,
            bonusXp = stats.bonusXp + bonusXp,
        )
        val updatedProfile = profile.copy(coins = profile.coins + bonusCoins)
        return AchievementEvalResult(updatedStats, updatedProfile, newlyUnlockedNames, bonusCoins, bonusXp)
    }

    private fun triggerSixCelebration(color: PlayerColor) {
        sixCelebrationJob?.cancel()
        sixCelebrationJob = viewModelScope.launch {
            _uiState.update { it.copy(sixCelebrationColor = color) }
            delay(1050L)
            _uiState.update { it.copy(sixCelebrationColor = null) }
        }
    }

    private fun triggerAiReaction(color: PlayerColor, label: String?) {
        if (label == null) return
        aiReactionJob?.cancel()
        aiReactionJob = viewModelScope.launch {
            _uiState.update { it.copy(aiReactionColor = color, aiReactionLabel = label) }
            delay(1150L)
            _uiState.update { state ->
                if (state.aiReactionColor == color && state.aiReactionLabel == label) {
                    state.copy(aiReactionColor = null, aiReactionLabel = null)
                } else {
                    state
                }
            }
        }
    }

    private fun showToast(message: String) {
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            _uiState.update { it.copy(toastMessage = message) }
            delay(2300L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun cancelTurnJobs() {
        turnActionJob?.cancel()
        turnActionJob = null
        sixCelebrationJob?.cancel()
        sixCelebrationJob = null
        aiReactionJob?.cancel()
        aiReactionJob = null
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.stop()
        cancelTurnJobs()
        toastJob?.cancel()
        soundManager.release()
    }
}
