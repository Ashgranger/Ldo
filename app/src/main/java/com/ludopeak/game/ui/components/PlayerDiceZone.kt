package com.ludopeak.game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ludopeak.game.data.DiceStyle
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerState
import com.ludopeak.game.game.TurnPhase
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyDark
import com.ludopeak.game.ui.theme.RoyalNavyElevated
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.palette

/**
 * Dedicated individual dice-rolling space positioned adjacent to each player's home yard.
 * Supports both compact phone rows and expanded tablet side rails.
 */
@Composable
fun PlayerDiceZone(
    cornerColor: PlayerColor,
    player: PlayerState?,
    diceValue: Int,
    isActive: Boolean,
    isRollingThisPlayer: Boolean,
    canRollThisPlayer: Boolean,
    phase: TurnPhase,
    celebrateSix: Boolean,
    diceOnRight: Boolean,
    compact: Boolean,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAiThinking: Boolean = false,
    aiReactionLabel: String? = null,
    diceStyle: DiceStyle = DiceStyle.CLASSIC_IVORY,
    diceAnimationsEnabled: Boolean = true,
) {
    val palette = cornerColor.palette()
    val zoneTag = "dice_zone_${cornerColor.name.lowercase()}"
    val rollTag = "roll_dice_${cornerColor.name.lowercase()}"

    // Vacant corner seat placeholder for 2- and 3-player games (keeps board alignment intact)
    if (player == null) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalNavyDark.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.22f)),
            modifier = modifier
                .testTag(zoneTag)
                .alpha(0.62f)
                .heightIn(min = if (compact) 84.dp else 148.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.14f))
                        .border(1.dp, palette.primary.copy(alpha = 0.35f), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = palette.light.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = cornerColor.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.light.copy(alpha = 0.65f),
                    )
                    Text(
                        text = "Inactive",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate.copy(alpha = 0.65f),
                    )
                }
            }
        }
        return
    }

    val infinite = rememberInfiniteTransition(label = "zone_pulse_${cornerColor.name}")
    val avatarScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "avatar_pulse",
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "border_glow",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            celebrateSix -> RoyalGoldBright
            isActive -> palette.primary.copy(alpha = glowAlpha)
            else -> palette.primary.copy(alpha = 0.28f)
        },
        label = "zone_border_color",
    )

    val statusText = when {
        player.hasWon -> "FINISHED!"
        celebrateSix -> "SIX! EXTRA"
        aiReactionLabel != null -> aiReactionLabel
        isRollingThisPlayer -> "ROLLING..."
        isActive && player.isAi && isAiThinking -> "THINKING..."
        isActive && player.isAi -> "AI ${player.aiDifficulty.label.uppercase()}"
        isActive && phase == TurnPhase.WAIT_FOR_ROLL -> "YOUR TURN"
        isActive && phase == TurnPhase.WAIT_FOR_MOVE -> "MOVE TOKEN"
        player.isAi -> "AI ${player.aiDifficulty.label.uppercase()}"
        else -> "WAITING"
    }

    val statusChipBg = when {
        celebrateSix -> RoyalGoldBright
        aiReactionLabel != null -> palette.primary
        player.hasWon -> RoyalGold
        canRollThisPlayer -> palette.primary
        isAiThinking && isActive -> RoyalGold.copy(alpha = 0.28f)
        isActive -> palette.primary.copy(alpha = 0.35f)
        else -> RoyalNavySurface.copy(alpha = 0.85f)
    }
    val statusChipFg = when {
        celebrateSix || player.hasWon -> Color(0xFF281A00)
        aiReactionLabel != null -> palette.onPrimary
        canRollThisPlayer -> palette.onPrimary
        isAiThinking && isActive -> RoyalGoldBright
        isActive -> IvoryText
        else -> MutedSlate
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) RoyalNavyElevated else RoyalNavyDark.copy(alpha = 0.78f),
        border = BorderStroke(
            width = when {
                celebrateSix -> 2.8.dp
                isActive -> 2.2.dp
                else -> 1.dp
            },
            color = if (celebrateSix) RoyalGoldBright else if (isActive) borderColor else palette.primary.copy(alpha = 0.26f),
        ),
        shadowElevation = if (isActive || celebrateSix) 10.dp else 1.dp,
        modifier = modifier
            .testTag(zoneTag)
            .alpha(if (isActive || celebrateSix || player.hasWon) 1f else 0.72f)
            .semantics {
                contentDescription = "${player.name}, ${cornerColor.displayName}, " +
                    "${player.finishedCount} of 4 finished, last dice $diceValue, $statusText"
            },
    ) {
        val bgBrush = when {
            celebrateSix -> Brush.linearGradient(
                listOf(RoyalGold.copy(alpha = 0.34f), palette.primary.copy(alpha = 0.22f)),
            )
            isActive -> Brush.horizontalGradient(
                if (diceOnRight) {
                    listOf(palette.primary.copy(alpha = 0.28f), RoyalNavyElevated.copy(alpha = 0.4f))
                } else {
                    listOf(RoyalNavyElevated.copy(alpha = 0.4f), palette.primary.copy(alpha = 0.28f))
                },
            )
            else -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        }

        if (compact) {
            CompactDiceZoneContent(
                player = player,
                cornerColor = cornerColor,
                diceValue = diceValue,
                isActive = isActive,
                isRolling = isRollingThisPlayer,
                canRoll = canRollThisPlayer,
                celebrateSix = celebrateSix,
                statusText = statusText,
                statusChipBg = statusChipBg,
                statusChipFg = statusChipFg,
                diceOnRight = diceOnRight,
                avatarScale = if (isActive && !player.hasWon) avatarScale else 1f,
                bgBrush = bgBrush,
                rollTag = rollTag,
                onRollClick = onRollClick,
                diceStyle = diceStyle,
                diceAnimationsEnabled = diceAnimationsEnabled,
            )
        } else {
            ExpandedDiceZoneContent(
                player = player,
                cornerColor = cornerColor,
                diceValue = diceValue,
                isActive = isActive,
                isRolling = isRollingThisPlayer,
                canRoll = canRollThisPlayer,
                celebrateSix = celebrateSix,
                statusText = statusText,
                statusChipBg = statusChipBg,
                statusChipFg = statusChipFg,
                avatarScale = if (isActive && !player.hasWon) avatarScale else 1f,
                bgBrush = bgBrush,
                rollTag = rollTag,
                onRollClick = onRollClick,
                diceStyle = diceStyle,
                diceAnimationsEnabled = diceAnimationsEnabled,
            )
        }
    }
}

@Composable
private fun CompactDiceZoneContent(
    player: PlayerState,
    cornerColor: PlayerColor,
    diceValue: Int,
    isActive: Boolean,
    isRolling: Boolean,
    canRoll: Boolean,
    celebrateSix: Boolean,
    statusText: String,
    statusChipBg: Color,
    statusChipFg: Color,
    diceOnRight: Boolean,
    avatarScale: Float,
    bgBrush: Brush,
    rollTag: String,
    onRollClick: () -> Unit,
    diceStyle: DiceStyle,
    diceAnimationsEnabled: Boolean,
) {
    val palette = cornerColor.palette()
    val infoBlock: @Composable (Modifier) -> Unit = { blockModifier ->
        Column(
            horizontalAlignment = if (diceOnRight) Alignment.Start else Alignment.End,
            modifier = blockModifier,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (diceOnRight) Arrangement.Start else Arrangement.End,
            ) {
                if (diceOnRight) {
                    PlayerAvatarBadge(
                        avatarId = player.avatarId,
                        size = 30.dp,
                        borderColor = if (isActive) RoyalGoldBright else palette.primary,
                        borderWidth = 2.dp,
                        modifier = Modifier.scale(avatarScale),
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Column(
                    horizontalAlignment = if (diceOnRight) Alignment.Start else Alignment.End,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isActive) Color.White else IvoryText.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (player.isAi) {
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                Icons.Rounded.SmartToy,
                                contentDescription = "AI Bot",
                                tint = RoyalGoldBright,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                    // 4 mini token finish pips + remaining counter
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(4) { idx ->
                            val finished = idx < player.finishedCount
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (finished) palette.primary else Color.White.copy(alpha = 0.16f))
                                    .border(0.8.dp, if (finished) Color.White else palette.primary.copy(alpha = 0.45f), CircleShape),
                            )
                        }
                        Spacer(Modifier.width(2.dp))
                        if (player.hasWon) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = "Finished",
                                tint = RoyalGoldBright,
                                modifier = Modifier.size(12.dp),
                            )
                        } else {
                            Text(
                                text = "${player.finishedCount}/4",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) RoyalGoldBright else MutedSlate,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                if (!diceOnRight) {
                    Spacer(Modifier.width(5.dp))
                    PlayerAvatarBadge(
                        avatarId = player.avatarId,
                        size = 30.dp,
                        borderColor = if (isActive) RoyalGoldBright else palette.primary,
                        borderWidth = 2.dp,
                        modifier = Modifier.scale(avatarScale),
                    )
                }
            }

            Spacer(Modifier.height(5.dp))

            // Turn/Roll action pill
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(statusChipBg)
                    .border(
                        width = if (canRoll || celebrateSix) 1.dp else 0.dp,
                        color = if (celebrateSix) Color.White else if (canRoll) RoyalGoldBright else Color.Transparent,
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canRoll) {
                        Icon(
                            Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = statusChipFg,
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(
                        text = if (canRoll) "ROLL" else statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusChipFg,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    val showDice = isActive || isRolling || celebrateSix
    val diceSlot: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(54.dp),
        ) {
            AnimatedVisibility(
                visible = showDice,
                enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.65f),
                exit = fadeOut(tween(150)) + scaleOut(tween(180), targetScale = 0.65f),
            ) {
                AnimatedDice(
                    value = diceValue,
                    ownerColor = cornerColor,
                    isRolling = isRolling,
                    isReadyToRoll = canRoll,
                    enabled = canRoll,
                    onClick = onRollClick,
                    size = 44.dp,
                    testTag = rollTag,
                    celebrateSix = celebrateSix,
                    diceStyle = diceStyle,
                    animationsEnabled = diceAnimationsEnabled,
                )
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(bgBrush)
            .padding(horizontal = 7.dp, vertical = 5.dp),
    ) {
        if (diceOnRight) {
            infoBlock(Modifier.weight(1f))
            Spacer(Modifier.width(4.dp))
            diceSlot()
        } else {
            diceSlot()
            Spacer(Modifier.width(4.dp))
            infoBlock(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ExpandedDiceZoneContent(
    player: PlayerState,
    cornerColor: PlayerColor,
    diceValue: Int,
    isActive: Boolean,
    isRolling: Boolean,
    canRoll: Boolean,
    celebrateSix: Boolean,
    statusText: String,
    statusChipBg: Color,
    statusChipFg: Color,
    avatarScale: Float,
    bgBrush: Brush,
    rollTag: String,
    onRollClick: () -> Unit,
    diceStyle: DiceStyle,
    diceAnimationsEnabled: Boolean,
) {
    val palette = cornerColor.palette()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .background(bgBrush)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            PlayerAvatarBadge(
                avatarId = player.avatarId,
                size = 40.dp,
                borderColor = if (isActive) RoyalGoldBright else palette.primary,
                borderWidth = 2.5.dp,
                modifier = Modifier.scale(avatarScale),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isActive) Color.White else IvoryText.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (player.isAi) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.SmartToy,
                            contentDescription = "AI Bot",
                            tint = RoyalGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    text = "${cornerColor.displayName} • ${4 - player.finishedCount} left",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Finish pips row
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { idx ->
                val finished = idx < player.finishedCount
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (finished) palette.primary else Color.White.copy(alpha = 0.16f))
                        .border(1.dp, if (finished) Color.White else palette.primary.copy(alpha = 0.45f), CircleShape),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "${player.finishedCount}/4",
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) RoyalGoldBright else MutedSlate,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.height(10.dp))

        val showDice = isActive || isRolling || celebrateSix
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(70.dp),
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showDice,
                enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.65f),
                exit = fadeOut(tween(150)) + scaleOut(tween(180), targetScale = 0.65f),
            ) {
                AnimatedDice(
                    value = diceValue,
                    ownerColor = cornerColor,
                    isRolling = isRolling,
                    isReadyToRoll = canRoll,
                    enabled = canRoll,
                    onClick = onRollClick,
                    size = 60.dp,
                    testTag = rollTag,
                    celebrateSix = celebrateSix,
                    diceStyle = diceStyle,
                    animationsEnabled = diceAnimationsEnabled,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = statusChipBg,
            border = if (canRoll || celebrateSix) BorderStroke(1.2.dp, RoyalGoldBright) else null,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = canRoll, onClick = onRollClick),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                Text(
                    text = if (canRoll) "ROLL DICE" else statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusChipFg,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
        }
    }
}
