package com.ludopeak.game.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.WifiOff
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.data.DiceStyle
import com.ludopeak.game.data.TokenStyle
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.TurnPhase
import com.ludopeak.game.ui.ActiveTokenAnimation
import com.ludopeak.game.ui.CaptureBurstEffect
import com.ludopeak.game.ui.components.LudoBoardCanvas
import com.ludopeak.game.ui.components.PlayerDiceZone
import com.ludopeak.game.ui.components.RoyalBackdrop
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyDark
import com.ludopeak.game.ui.theme.RoyalNavyElevated
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.palette

@Composable
fun GameBoardScreen(
    gameState: GameState,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    highlightValidMoves: Boolean,
    isRollingDice: Boolean,
    rollingPlayerColor: PlayerColor?,
    playerDiceValues: Map<PlayerColor, Int>,
    sixCelebrationColor: PlayerColor?,
    aiThinkingColor: PlayerColor? = null,
    aiReactionColor: PlayerColor? = null,
    aiReactionLabel: String? = null,
    isAnimatingMove: Boolean,
    activeTokenAnim: ActiveTokenAnimation?,
    returningTokenAnims: List<ActiveTokenAnimation>,
    captureBurst: CaptureBurstEffect?,
    showVictoryOverlay: Boolean,
    toastMessage: String?,
    onPause: () -> Unit,
    onOpenAudioControls: () -> Unit,
    onOpenMoveHistory: () -> Unit,
    onOpenRules: () -> Unit,
    onDiceClick: (PlayerColor) -> Unit,
    onTokenTap: (playerIndex: Int, tokenId: Int) -> Unit,
    boardTheme: BoardTheme = BoardTheme.CLASSIC_ROYAL,
    diceStyle: DiceStyle = DiceStyle.CLASSIC_IVORY,
    tokenStyle: TokenStyle = TokenStyle.ROYAL_JEWEL,
    diceAnimationsEnabled: Boolean = true,
    tokenAnimationsEnabled: Boolean = true,
    isOnline: Boolean = true,
) {
    val activePlayer = gameState.currentPlayer
    val activePalette = activePlayer.color.palette()
    val audioOn = soundEnabled || musicEnabled

    // Match each player's dedicated dice zone directly to its home yard corner on the board
    val greenPlayer = gameState.players.firstOrNull { it.color == PlayerColor.GREEN }   // Top-Left
    val yellowPlayer = gameState.players.firstOrNull { it.color == PlayerColor.YELLOW } // Top-Right
    val redPlayer = gameState.players.firstOrNull { it.color == PlayerColor.RED }       // Bottom-Left
    val bluePlayer = gameState.players.firstOrNull { it.color == PlayerColor.BLUE }     // Bottom-Right

    fun isPlayerActive(color: PlayerColor): Boolean =
        !gameState.isGameOver && activePlayer.color == color

    fun canPlayerRoll(color: PlayerColor): Boolean {
        val p = gameState.players.firstOrNull { it.color == color } ?: return false
        return !gameState.isGameOver &&
            !isRollingDice &&
            !isAnimatingMove &&
            !p.isAi &&
            activePlayer.color == color &&
            gameState.phase == TurnPhase.WAIT_FOR_ROLL
    }

    val latestEventText = gameState.moveHistory.lastOrNull()?.description ?: gameState.statusBanner

    RoyalBackdrop(useVelvetImage = true) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isWideScreen = maxWidth >= 700.dp
            val isShortLandscape = isWideScreen && maxHeight < 500.dp
            val railWidth = if (isShortLandscape) 168.dp else 208.dp

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isWideScreen) 1140.dp else 640.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                // Top Gameplay HUD Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .testTag("pause_button")
                            .clip(CircleShape)
                            .background(RoyalNavyElevated.copy(alpha = 0.92f)),
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause game", tint = IvoryText)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = gameState.mode.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Turn #${gameState.turnNumber} • ${if (gameState.isGameOver) "Finished" else "${activePlayer.name}'s turn"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!isOnline) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF78350F).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("board_offline_badge"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = "Playing offline",
                                    tint = RoyalGoldBright,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldBright,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(
                        onClick = onOpenMoveHistory,
                        modifier = Modifier
                            .testTag("move_history_button")
                            .clip(CircleShape)
                            .background(RoyalNavyElevated.copy(alpha = 0.85f)),
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = "Move history",
                            tint = RoyalGoldBright,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onOpenRules,
                        modifier = Modifier
                            .testTag("board_rules_button")
                            .clip(CircleShape)
                            .background(RoyalNavyElevated.copy(alpha = 0.85f)),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = "Game rules",
                            tint = RoyalGoldBright,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onOpenAudioControls,
                        modifier = Modifier
                            .testTag("audio_controls_button")
                            .clip(CircleShape)
                            .background(RoyalNavyElevated.copy(alpha = 0.85f)),
                    ) {
                        Icon(
                            imageVector = if (audioOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Audio controls",
                            tint = if (audioOn) RoyalGoldBright else MutedSlate,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (isWideScreen) {
                    // Expanded / Tablet 3-column layout: [GREEN/RED] | BOARD | [YELLOW/BLUE]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .width(railWidth)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                        ) {
                            PlayerDiceZone(
                                cornerColor = PlayerColor.GREEN,
                                player = greenPlayer,
                                diceValue = playerDiceValues[PlayerColor.GREEN] ?: 1,
                                isActive = isPlayerActive(PlayerColor.GREEN),
                                isRollingThisPlayer = isRollingDice && rollingPlayerColor == PlayerColor.GREEN,
                                canRollThisPlayer = canPlayerRoll(PlayerColor.GREEN),
                                phase = gameState.phase,
                                celebrateSix = sixCelebrationColor == PlayerColor.GREEN,
                                diceOnRight = true,
                                compact = isShortLandscape,
                                onRollClick = { onDiceClick(PlayerColor.GREEN) },
                                isAiThinking = aiThinkingColor == PlayerColor.GREEN,
                                aiReactionLabel = if (aiReactionColor == PlayerColor.GREEN) aiReactionLabel else null,
                                diceStyle = diceStyle,
                                diceAnimationsEnabled = diceAnimationsEnabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(if (isShortLandscape) 10.dp else 16.dp))
                            PlayerDiceZone(
                                cornerColor = PlayerColor.RED,
                                player = redPlayer,
                                diceValue = playerDiceValues[PlayerColor.RED] ?: 1,
                                isActive = isPlayerActive(PlayerColor.RED),
                                isRollingThisPlayer = isRollingDice && rollingPlayerColor == PlayerColor.RED,
                                canRollThisPlayer = canPlayerRoll(PlayerColor.RED),
                                phase = gameState.phase,
                                celebrateSix = sixCelebrationColor == PlayerColor.RED,
                                diceOnRight = true,
                                compact = isShortLandscape,
                                onRollClick = { onDiceClick(PlayerColor.RED) },
                                isAiThinking = aiThinkingColor == PlayerColor.RED,
                                aiReactionLabel = if (aiReactionColor == PlayerColor.RED) aiReactionLabel else null,
                                diceStyle = diceStyle,
                                diceAnimationsEnabled = diceAnimationsEnabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        BoardCenterStage(
                            gameState = gameState,
                            highlightValidMoves = highlightValidMoves,
                            activeTokenAnim = activeTokenAnim,
                            returningTokenAnims = returningTokenAnims,
                            captureBurst = captureBurst,
                            sixCelebrationColor = sixCelebrationColor,
                            showVictoryOverlay = showVictoryOverlay,
                            toastMessage = toastMessage,
                            boardTheme = boardTheme,
                            tokenStyle = tokenStyle,
                            tokenAnimationsEnabled = tokenAnimationsEnabled,
                            onTokenTap = onTokenTap,
                            modifier = Modifier.weight(1f),
                        )

                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .width(railWidth)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                        ) {
                            PlayerDiceZone(
                                cornerColor = PlayerColor.YELLOW,
                                player = yellowPlayer,
                                diceValue = playerDiceValues[PlayerColor.YELLOW] ?: 1,
                                isActive = isPlayerActive(PlayerColor.YELLOW),
                                isRollingThisPlayer = isRollingDice && rollingPlayerColor == PlayerColor.YELLOW,
                                canRollThisPlayer = canPlayerRoll(PlayerColor.YELLOW),
                                phase = gameState.phase,
                                celebrateSix = sixCelebrationColor == PlayerColor.YELLOW,
                                diceOnRight = false,
                                compact = isShortLandscape,
                                onRollClick = { onDiceClick(PlayerColor.YELLOW) },
                                isAiThinking = aiThinkingColor == PlayerColor.YELLOW,
                                aiReactionLabel = if (aiReactionColor == PlayerColor.YELLOW) aiReactionLabel else null,
                                diceStyle = diceStyle,
                                diceAnimationsEnabled = diceAnimationsEnabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(if (isShortLandscape) 10.dp else 16.dp))
                            PlayerDiceZone(
                                cornerColor = PlayerColor.BLUE,
                                player = bluePlayer,
                                diceValue = playerDiceValues[PlayerColor.BLUE] ?: 1,
                                isActive = isPlayerActive(PlayerColor.BLUE),
                                isRollingThisPlayer = isRollingDice && rollingPlayerColor == PlayerColor.BLUE,
                                canRollThisPlayer = canPlayerRoll(PlayerColor.BLUE),
                                phase = gameState.phase,
                                celebrateSix = sixCelebrationColor == PlayerColor.BLUE,
                                diceOnRight = false,
                                compact = isShortLandscape,
                                onRollClick = { onDiceClick(PlayerColor.BLUE) },
                                isAiThinking = aiThinkingColor == PlayerColor.BLUE,
                                aiReactionLabel = if (aiReactionColor == PlayerColor.BLUE) aiReactionLabel else null,
                                diceStyle = diceStyle,
                                diceAnimationsEnabled = diceAnimationsEnabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    // Phone / Compact layout: Top corner dice pair -> Maximized centered board -> Bottom corner dice pair
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PlayerDiceZone(
                            cornerColor = PlayerColor.GREEN,
                            player = greenPlayer,
                            diceValue = playerDiceValues[PlayerColor.GREEN] ?: 1,
                            isActive = isPlayerActive(PlayerColor.GREEN),
                            isRollingThisPlayer = isRollingDice && rollingPlayerColor == PlayerColor.GREEN,
                            canRollThisPlayer = canPlayerRoll(PlayerColor.GREEN),
                            phase = gameState.phase,
                            celebrateSix = sixCelebrationColor == PlayerColor.GREEN,
                            diceOnRight = true,
                            compact = true,
                            onRollClick = { onDiceClick(PlayerColor.GREEN) },
                            isAiThinking = aiThinkingColor == PlayerColor.GREEN,
                            aiReactionLabel = if (aiReactionColor == PlayerColor.GREEN) aiReactionLabel else null,
                            diceStyle = diceStyle,
                            diceAnimationsEnabled = diceAnimationsEnabled,
                            modifier = Modifier.weight(1f),
                        )
                        PlayerDiceZone(
                            cornerColor = PlayerColor.YELLOW,
                            player = yellowPlayer,
                            diceValue = playerDiceValues[PlayerColor.YELLOW] ?: 1,
                            isActive = isPlayerActive(PlayerColor.YELLOW),
                            isRollingThisPlayer = isRollingDice && rollingPlayerColor == PlayerColor.YELLOW,
                            canRollThisPlayer = canPlayerRoll(PlayerColor.YELLOW),
                            phase = gameState.phase,
                            celebrateSix = sixCelebrationColor == PlayerColor.YELLOW,
                            diceOnRight = false,
                            compact = true,
                            onRollClick = { onDiceClick(PlayerColor.YELLOW) },
                            isAiThinking = aiThinkingColor == PlayerColor.YELLOW,
                            aiReactionLabel = if (aiReactionColor == PlayerColor.YELLOW) aiReactionLabel else null,
                            diceStyle = diceStyle,
                            diceAnimationsEnabled = diceAnimationsEnabled,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    BoardCenterStage(
                        gameState = gameState,
                        highlightValidMoves = highlightValidMoves,
                        activeTokenAnim = activeTokenAnim,
                        returningTokenAnims = returningTokenAnims,
                        captureBurst = captureBurst,
                        sixCelebrationColor = sixCelebrationColor,
                        showVictoryOverlay = showVictoryOverlay,
                        toastMessage = toastMessage,
                        boardTheme = boardTheme,
                        tokenStyle = tokenStyle,
                        tokenAnimationsEnabled = tokenAnimationsEnabled,
                        onTokenTap = onTokenTap,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PlayerDiceZone(
                            cornerColor = PlayerColor.RED,
                            player = redPlayer,
                            diceValue = playerDiceValues[PlayerColor.RED] ?: 1,
                            isActive = isPlayerActive(PlayerColor.RED),
                            isRollingThisPlayer = isRollingDice && rollingPlayerColor == PlayerColor.RED,
                            canRollThisPlayer = canPlayerRoll(PlayerColor.RED),
                            phase = gameState.phase,
                            celebrateSix = sixCelebrationColor == PlayerColor.RED,
                            diceOnRight = true,
                            compact = true,
                            onRollClick = { onDiceClick(PlayerColor.RED) },
                            isAiThinking = aiThinkingColor == PlayerColor.RED,
                            aiReactionLabel = if (aiReactionColor == PlayerColor.RED) aiReactionLabel else null,
                            diceStyle = diceStyle,
                            diceAnimationsEnabled = diceAnimationsEnabled,
                            modifier = Modifier.weight(1f),
                        )
                        PlayerDiceZone(
                            cornerColor = PlayerColor.BLUE,
                            player = bluePlayer,
                            diceValue = playerDiceValues[PlayerColor.BLUE] ?: 1,
                            isActive = isPlayerActive(PlayerColor.BLUE),
                            isRollingThisPlayer = isRollingDice && rollingPlayerColor == PlayerColor.BLUE,
                            canRollThisPlayer = canPlayerRoll(PlayerColor.BLUE),
                            phase = gameState.phase,
                            celebrateSix = sixCelebrationColor == PlayerColor.BLUE,
                            diceOnRight = false,
                            compact = true,
                            onRollClick = { onDiceClick(PlayerColor.BLUE) },
                            isAiThinking = aiThinkingColor == PlayerColor.BLUE,
                            aiReactionLabel = if (aiReactionColor == PlayerColor.BLUE) aiReactionLabel else null,
                            diceStyle = diceStyle,
                            diceAnimationsEnabled = diceAnimationsEnabled,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Compact Bottom Status & Move History Strip (NO shared dice dock!)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalNavyElevated.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, activePalette.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenMoveHistory() }
                        .testTag("game_event_strip"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(activePalette.primary.copy(alpha = 0.16f), Color.Transparent),
                                ),
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(activePalette.primary)
                                .border(1.2.dp, Color.White, CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                isRollingDice && rollingPlayerColor != null ->
                                    "${gameState.players.firstOrNull { it.color == rollingPlayerColor }?.name ?: ""} is rolling..."
                                isAnimatingMove -> "Moving token..."
                                activePlayer.isAi && gameState.phase == TurnPhase.WAIT_FOR_ROLL ->
                                    "${activePlayer.name} (AI) thinking..."
                                activePlayer.isAi && gameState.phase == TurnPhase.WAIT_FOR_MOVE ->
                                    "${activePlayer.name} (AI) choosing move..."
                                !activePlayer.isAi && gameState.phase == TurnPhase.WAIT_FOR_MOVE ->
                                    "${activePlayer.name}: tap a glowing token!"
                                else -> latestEventText
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = RoyalNavySurface,
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = RoyalGoldBright,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${gameState.moveHistory.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldBright,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun BoardCenterStage(
    gameState: GameState,
    highlightValidMoves: Boolean,
    activeTokenAnim: ActiveTokenAnimation?,
    returningTokenAnims: List<ActiveTokenAnimation>,
    captureBurst: CaptureBurstEffect?,
    sixCelebrationColor: PlayerColor?,
    showVictoryOverlay: Boolean,
    toastMessage: String?,
    boardTheme: BoardTheme,
    tokenStyle: TokenStyle,
    tokenAnimationsEnabled: Boolean,
    onTokenTap: (playerIndex: Int, tokenId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        LudoBoardCanvas(
            gameState = gameState,
            highlightValidMoves = highlightValidMoves,
            activeTokenAnim = activeTokenAnim,
            returningTokenAnims = returningTokenAnims,
            captureBurst = captureBurst,
            onTokenTap = onTokenTap,
            boardTheme = boardTheme,
            tokenStyle = tokenStyle,
            tokenAnimationsEnabled = tokenAnimationsEnabled,
            modifier = Modifier.padding(2.dp),
        )

        // Special golden celebration chip when a player rolls a 6
        AnimatedVisibility(
            visible = sixCelebrationColor != null,
            enter = fadeIn() + scaleIn(initialScale = 0.72f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            if (sixCelebrationColor != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF281A00).copy(alpha = 0.94f),
                    border = BorderStroke(2.dp, RoyalGoldBright),
                    shadowElevation = 12.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = RoyalGoldBright,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "SIX! EXTRA TURN",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGoldBright,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }

        // Transient gameplay notification (captures, home lane, no valid moves, three sixes)
        AnimatedVisibility(
            visible = toastMessage != null && !showVictoryOverlay,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
        ) {
            if (toastMessage != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RoyalNavyDark.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, RoyalGoldBright),
                    shadowElevation = 8.dp,
                ) {
                    Text(
                        text = toastMessage,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalGoldBright,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Brief victory celebration crest before transitioning into ResultScreen
        AnimatedVisibility(
            visible = showVictoryOverlay,
            enter = fadeIn() + scaleIn(initialScale = 0.65f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val winner = gameState.winnerIndex?.let { gameState.players.getOrNull(it) }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RoyalNavyDark.copy(alpha = 0.96f),
                border = BorderStroke(2.5.dp, RoyalGoldBright),
                shadowElevation = 18.dp,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Winner",
                        tint = RoyalGoldBright,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "WINNER!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = RoyalGoldBright,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (winner != null) {
                        Text(
                            text = winner.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText,
                        )
                    }
                }
            }
        }
    }
}
