package com.ludopeak.game

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ludopeak.game.ads.AdManager
import com.ludopeak.game.cloud.attemptAutoSignIn
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.ui.LudoScreen
import com.ludopeak.game.ui.LudoUiState
import com.ludopeak.game.ui.LudoViewModel
import com.ludopeak.game.ui.animations.LudoMotion
import com.ludopeak.game.ui.components.AudioControlsDialog
import com.ludopeak.game.ui.components.ComingSoonDialog
import com.ludopeak.game.ui.components.ConfirmActionDialog
import com.ludopeak.game.ui.components.DailyRewardDialog
import com.ludopeak.game.ui.components.LudoAdaptiveNavShell
import com.ludopeak.game.ui.components.MatchDetailsDialog
import com.ludopeak.game.ui.components.MoveHistorySheetDialog
import com.ludopeak.game.ui.components.PauseMenuDialog
import com.ludopeak.game.ui.components.ProfileEditorDialog
import com.ludopeak.game.ui.components.RoyalErrorView
import com.ludopeak.game.ui.components.RoyalLoadingView
import com.ludopeak.game.ui.components.SCREENS_WITH_NAV
import com.ludopeak.game.ui.components.UiLoadState
import com.ludopeak.game.ui.screens.GameBoardScreen
import com.ludopeak.game.ui.screens.HomeScreen
import com.ludopeak.game.ui.screens.ModeSelectScreen
import com.ludopeak.game.ui.screens.PlayerSetupScreen
import com.ludopeak.game.ui.screens.ProfileScreen
import com.ludopeak.game.ui.screens.ResultScreen
import com.ludopeak.game.ui.screens.RewardsScreen
import com.ludopeak.game.ui.screens.RulesScreen
import com.ludopeak.game.ui.screens.SettingsScreen
import com.ludopeak.game.ui.screens.SplashScreen
import com.ludopeak.game.ui.screens.StatsScreen
import com.ludopeak.game.ui.theme.LudoKingdomTheme

class MainActivity : ComponentActivity() {
    private val adManager = AdManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LudoKingdomRoot(adManager = adManager)
        }
    }
}

@Composable
fun LudoKingdomRoot(
    vm: LudoViewModel = viewModel(),
    adManager: AdManager = remember { AdManager() },
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    LudoKingdomTheme(themeMode = state.settings.themeMode) {
        when (val load = state.loadState) {
            UiLoadState.Loading -> RoyalLoadingView()
            is UiLoadState.Error -> RoyalErrorView(
                message = load.message,
                onRetry = vm::loadLocalData,
            )
            UiLoadState.Ready -> LudoKingdomApp(vm = vm, state = state, adManager = adManager)
        }
    }
}

@Composable
fun LudoKingdomApp(
    vm: LudoViewModel,
    state: LudoUiState,
    adManager: AdManager = remember { AdManager() },
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    val isRewardedAdReady by adManager.isRewardedReady.collectAsStateWithLifecycle()
    val isRewardedInterstitialReady by adManager.isRewardedInterstitialReady.collectAsStateWithLifecycle()

    DisposableEffect(vm) {
        val auth = try { Firebase.auth } catch (_: Throwable) { null }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            vm.onCloudAuthChanged(firebaseAuth.currentUser?.email)
        }
        auth?.addAuthStateListener(listener)
        onDispose {
            auth?.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(state.isOnline, state.currentScreen != LudoScreen.SPLASH) {
        if (state.isOnline && state.currentScreen != LudoScreen.SPLASH) {
            adManager.preloadAds(context, isOnline = true)
            val cm = runCatching { CredentialManager.create(context) }.getOrNull()
            if (cm != null && state.cloudUserEmail == null) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = cm,
                    scope = coroutineScope,
                    onAuthSuccess = {
                        vm.onCloudAuthChanged(runCatching { Firebase.auth.currentUser?.email }.getOrNull())
                    },
                    onUnauthenticated = {},
                )
            }
        }
    }

    LaunchedEffect(state.lastMatchSummary?.matchId) {
        state.lastMatchSummary?.matchId?.let { matchId ->
            adManager.recordMatchCompleted(matchId)
            if (!state.cloudUserEmail.isNullOrBlank() && state.isOnline) {
                vm.syncWithCloud()
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                vm.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = state.currentScreen != LudoScreen.HOME && state.currentScreen != LudoScreen.SPLASH) {
        vm.navigateBack()
    }

    val showNav = state.currentScreen in SCREENS_WITH_NAV

    LudoAdaptiveNavShell(
        currentScreen = state.currentScreen,
        showNavigation = showNav,
        canClaimDaily = state.canClaimDaily,
        onSelectTab = { target ->
            if (target != state.currentScreen) {
                vm.navigateTo(target, clearStack = target == LudoScreen.HOME)
            }
        },
    ) {
        Crossfade(
            targetState = state.currentScreen,
            animationSpec = tween(durationMillis = LudoMotion.SCREEN_FADE_MS),
            label = "screen_transition",
        ) { screen ->
            when (screen) {
                LudoScreen.SPLASH -> SplashScreen(
                    onPlayIntro = { vm.soundManager.playIntroFanfare() },
                    onFinished = vm::completeSplash,
                )

                LudoScreen.HOME -> HomeScreen(
                    profile = state.profile,
                    stats = state.stats,
                    boardTheme = state.settings.boardTheme,
                    savedGame = state.savedGame,
                    canClaimDaily = state.canClaimDaily,
                    isOnline = state.isOnline,
                    onEditProfile = { vm.navigateTo(LudoScreen.PROFILE) },
                    onOpenDailyReward = { vm.navigateTo(LudoScreen.REWARDS) },
                    onPlayClick = { vm.navigateTo(LudoScreen.MODE_SELECT) },
                    onQuickPlayClick = vm::startQuickPlay,
                    onComputerModeClick = { vm.selectModeForSetup(GameMode.COMPUTER) },
                    onLocalMultiplayerClick = { vm.selectModeForSetup(GameMode.LOCAL) },
                    onFriendsClick = vm::openComingSoon,
                    onResumeGame = vm::resumeSavedGame,
                    onSelectBoardTheme = vm::setBoardTheme,
                    onOpenRules = { vm.navigateTo(LudoScreen.RULES) },
                    onOpenStats = { vm.navigateTo(LudoScreen.STATS) },
                    onOpenMatchDetail = vm::openMatchDetail,
                    onOpenSettings = { vm.navigateTo(LudoScreen.SETTINGS) },
                )

                LudoScreen.MODE_SELECT -> ModeSelectScreen(
                    onBack = vm::navigateBack,
                    onSelectComputer = { vm.selectModeForSetup(GameMode.COMPUTER) },
                    onSelectLocal = { vm.selectModeForSetup(GameMode.LOCAL) },
                    onQuickPlay = vm::startQuickPlay,
                    onSelectFriends = vm::openComingSoon,
                )

                LudoScreen.PLAYER_SETUP -> PlayerSetupScreen(
                    draft = state.setupDraft,
                    settings = state.settings,
                    onBack = vm::navigateBack,
                    onModeChange = vm::setSetupMode,
                    onPlayerCountChange = vm::setSetupPlayerCount,
                    onDifficultyChange = vm::setSetupDifficulty,
                    onPlayerNameChange = vm::updateSetupPlayerName,
                    onPlayerAvatarChange = vm::updateSetupPlayerAvatar,
                    onPlayerColorChange = vm::updateSetupPlayerColor,
                    onTogglePlayerAi = vm::toggleSetupPlayerIsAi,
                    onPlayerDifficultyChange = vm::updateSetupPlayerDifficulty,
                    onSelectBoardTheme = vm::setBoardTheme,
                    onSetAnimationSpeed = vm::setAnimationSpeed,
                    onToggleHighlightValidMoves = vm::toggleHighlightValidMoves,
                    onToggleSound = vm::toggleSound,
                    onToggleVibration = vm::toggleVibration,
                    onStartMatch = vm::startConfiguredGame,
                )

                LudoScreen.REWARDS -> RewardsScreen(
                    profile = state.profile,
                    stats = state.stats,
                    canClaimDaily = state.canClaimDaily,
                    lastClaimedCoins = state.lastDailyClaimedCoins,
                    isOnline = state.isOnline,
                    isRewardedAdReady = isRewardedAdReady,
                    onWatchRewardedAd = {
                        adManager.showRewardedAd(
                            activity = activity,
                            isOnline = state.isOnline,
                            onRewardEarned = { coins ->
                                vm.grantRewardedAdCoins(coins)
                                Toast.makeText(
                                    context,
                                    "+$coins Bonus Coins earned!",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onUnavailable = { reason ->
                                Toast.makeText(context, reason, Toast.LENGTH_SHORT).show()
                            },
                        )
                    },
                    onClaimDaily = vm::claimDailyReward,
                    onBack = vm::navigateBack,
                )

                LudoScreen.PROFILE -> ProfileScreen(
                    profile = state.profile,
                    stats = state.stats,
                    themeMode = state.settings.themeMode,
                    isOnline = state.isOnline,
                    cloudUserEmail = state.cloudUserEmail,
                    isCloudSyncing = state.isCloudSyncing,
                    cloudSyncMessage = state.cloudSyncMessage,
                    onCloudAuthChanged = {
                        vm.onCloudAuthChanged(runCatching { Firebase.auth.currentUser?.email }.getOrNull())
                    },
                    onCloudSyncNow = vm::syncWithCloud,
                    onCloudAuthError = vm::onCloudAuthError,
                    onSaveProfile = vm::updateProfile,
                    onSelectTheme = vm::setThemeMode,
                    onOpenStats = { vm.navigateTo(LudoScreen.STATS) },
                    onOpenRewards = { vm.navigateTo(LudoScreen.REWARDS) },
                    onResetAllProgress = vm::resetAllProgress,
                    onBack = vm::navigateBack,
                )

                LudoScreen.BOARD -> {
                    val gs = state.gameState
                    if (gs != null) {
                        GameBoardScreen(
                            gameState = gs,
                            soundEnabled = state.settings.soundEnabled,
                            musicEnabled = state.settings.musicEnabled,
                            highlightValidMoves = state.settings.highlightValidMoves,
                            isRollingDice = state.isRollingDice,
                            rollingPlayerColor = state.rollingPlayerColor,
                            playerDiceValues = state.playerDiceValues,
                            sixCelebrationColor = state.sixCelebrationColor,
                            aiThinkingColor = state.aiThinkingColor,
                            aiReactionColor = state.aiReactionColor,
                            aiReactionLabel = state.aiReactionLabel,
                            isAnimatingMove = state.isAnimatingMove,
                            activeTokenAnim = state.activeTokenAnim,
                            returningTokenAnims = state.returningTokenAnims,
                            captureBurst = state.captureBurst,
                            showVictoryOverlay = state.showVictoryOverlay,
                            toastMessage = state.toastMessage,
                            onPause = vm::pauseGame,
                            onOpenAudioControls = vm::openAudioControls,
                            onOpenMoveHistory = vm::openMoveHistory,
                            onOpenRules = { vm.navigateTo(LudoScreen.RULES) },
                            onDiceClick = { color -> vm.onDiceClicked(color) },
                            onTokenTap = vm::onTokenClicked,
                            boardTheme = state.settings.boardTheme,
                            diceStyle = state.settings.diceStyle,
                            tokenStyle = state.settings.tokenStyle,
                            diceAnimationsEnabled = state.settings.diceAnimationEnabled,
                            tokenAnimationsEnabled = state.settings.tokenAnimationEnabled,
                            isOnline = state.isOnline,
                        )
                    } else {
                        RoyalErrorView(
                            message = "No active match found. Return home to start a new game.",
                            onRetry = { vm.navigateTo(LudoScreen.HOME, clearStack = true) },
                        )
                    }
                }

                LudoScreen.RESULT -> {
                    val summary = state.lastMatchSummary
                    if (summary != null) {
                        ResultScreen(
                            summary = summary,
                            stats = state.stats,
                            unlockedAchievements = state.lastUnlockedAchievements,
                            isOnline = state.isOnline,
                            showBonusAdOffer = isRewardedInterstitialReady &&
                                adManager.canClaimRewardedInterstitialForMatch(summary.matchId),
                            onWatchBonusAd = {
                                adManager.showRewardedInterstitialForMatch(
                                    activity = activity,
                                    matchId = summary.matchId,
                                    isOnline = state.isOnline,
                                    onRewardEarned = { coins ->
                                        vm.grantRewardedAdCoins(coins)
                                        Toast.makeText(
                                            context,
                                            "+$coins Bonus Coins earned!",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                    onUnavailable = { reason ->
                                        Toast.makeText(context, reason, Toast.LENGTH_SHORT).show()
                                    },
                                )
                            },
                            onViewMatchDetails = { vm.openMatchDetail(summary) },
                            onPlayAgain = {
                                adManager.showInterstitialIfEligible(
                                    activity = activity,
                                    isOnline = state.isOnline,
                                    onContinue = vm::playAgain,
                                )
                            },
                            onGoHome = {
                                adManager.showInterstitialIfEligible(
                                    activity = activity,
                                    isOnline = state.isOnline,
                                    onContinue = {
                                        vm.navigateTo(LudoScreen.HOME, clearStack = true)
                                    },
                                )
                            },
                        )
                    } else {
                        RoyalErrorView(
                            message = "Match results are not available yet.",
                            onRetry = { vm.navigateTo(LudoScreen.HOME, clearStack = true) },
                        )
                    }
                }

                LudoScreen.RULES -> RulesScreen(
                    onBack = vm::navigateBack,
                )

                LudoScreen.SETTINGS -> SettingsScreen(
                    profile = state.profile,
                    stats = state.stats,
                    settings = state.settings,
                    isOnline = state.isOnline,
                    onBack = vm::navigateBack,
                    onReturnHome = { vm.navigateTo(LudoScreen.HOME, clearStack = true) },
                    onEditProfile = { vm.navigateTo(LudoScreen.PROFILE) },
                    onUpdateAvatar = { avatarId ->
                        vm.updateProfile(state.profile.nickname, avatarId)
                    },
                    onSelectTheme = vm::setThemeMode,
                    onSelectBoardTheme = vm::setBoardTheme,
                    onSelectDiceStyle = vm::setDiceStyle,
                    onSelectTokenStyle = vm::setTokenStyle,
                    onSelectDefaultMode = vm::setDefaultGameMode,
                    onSelectDefaultDifficulty = vm::setDefaultAiDifficulty,
                    onMasterVolumeChange = vm::setMasterVolume,
                    onToggleSound = vm::toggleSound,
                    onToggleMusic = vm::toggleMusic,
                    onMusicVolumeChange = vm::setMusicVolume,
                    onSfxVolumeChange = vm::setSfxVolume,
                    onToggleVibration = vm::toggleVibration,
                    onToggleDiceAnimation = vm::toggleDiceAnimation,
                    onToggleTokenAnimation = vm::toggleTokenAnimation,
                    onSetSpeed = vm::setAnimationSpeed,
                    onToggleHighlight = vm::toggleHighlightValidMoves,
                    onToggleConfirmRestart = vm::toggleConfirmRestart,
                    onResetStats = vm::resetAllStats,
                    onResetAllProgress = vm::resetAllProgress,
                )

                LudoScreen.STATS -> StatsScreen(
                    profile = state.profile,
                    stats = state.stats,
                    isOnline = state.isOnline,
                    onOpenMatchDetail = vm::openMatchDetail,
                    onBack = vm::navigateBack,
                )
            }
        }
    }

    if (state.isPaused && state.currentScreen == LudoScreen.BOARD) {
        PauseMenuDialog(
            soundEnabled = state.settings.soundEnabled,
            musicEnabled = state.settings.musicEnabled,
            vibrationEnabled = state.settings.vibrationEnabled,
            onResume = vm::resumeGame,
            onToggleSound = vm::toggleSound,
            onToggleMusic = vm::toggleMusic,
            onToggleVibration = vm::toggleVibration,
            onOpenAudioControls = vm::openAudioControls,
            onRestart = vm::requestRestart,
            onOpenRules = { vm.navigateTo(LudoScreen.RULES) },
            onExitHome = vm::goHomeFromBoard,
        )
    }

    if (state.showAudioControlsDialog) {
        AudioControlsDialog(
            settings = state.settings,
            onToggleMusic = vm::toggleMusic,
            onMusicVolumeChange = vm::setMusicVolume,
            onToggleSound = vm::toggleSound,
            onSfxVolumeChange = vm::setSfxVolume,
            onToggleVibration = vm::toggleVibration,
            onDismiss = vm::dismissAudioControls,
        )
    }

    if (state.showMoveHistorySheet && state.gameState != null) {
        MoveHistorySheetDialog(
            entries = state.gameState.moveHistory,
            onDismiss = vm::dismissMoveHistory,
        )
    }

    if (state.showRestartConfirmDialog) {
        ConfirmActionDialog(
            title = "Restart Match?",
            message = "Current board progress will be lost and a fresh match will start with the same players.",
            confirmText = "Restart",
            onConfirm = vm::confirmRestart,
            onDismiss = vm::dismissRestartConfirm,
            isDestructive = true,
        )
    }

    if (state.showProfileEditorDialog) {
        ProfileEditorDialog(
            profile = state.profile,
            onDismiss = vm::dismissProfileEditor,
            onSave = { name, avatarId -> vm.updateProfile(name, avatarId) },
        )
    }

    if (state.showDailyRewardDialog) {
        DailyRewardDialog(
            profile = state.profile,
            canClaim = state.canClaimDaily,
            lastClaimedCoins = state.lastDailyClaimedCoins,
            onClaim = vm::claimDailyReward,
            onDismiss = vm::dismissDailyReward,
        )
    }

    if (state.showComingSoonDialog) {
        ComingSoonDialog(onDismiss = vm::dismissComingSoon)
    }

    state.selectedMatchDetail?.let { detail ->
        MatchDetailsDialog(
            summary = detail,
            onDismiss = vm::dismissMatchDetail,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
