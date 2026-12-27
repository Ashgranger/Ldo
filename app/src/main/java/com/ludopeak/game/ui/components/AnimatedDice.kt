package com.ludopeak.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ludopeak.game.data.DiceStyle
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile 3D-styled animated Ludo Die with tumbling bounce physics, crisp recessed pips,
 * pulsing golden halo when ready to roll, and celebratory sparkle burst when rolling a 6.
 */
@Composable
fun AnimatedDice(
    value: Int,
    ownerColor: PlayerColor,
    isRolling: Boolean,
    isReadyToRoll: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    testTag: String = "dice_button",
    celebrateSix: Boolean = false,
    diceStyle: DiceStyle = DiceStyle.CLASSIC_IVORY,
    animationsEnabled: Boolean = true,
) {
    val infinite = rememberInfiniteTransition(label = "dice_anim")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dice_spin",
    )
    val wobble by infinite.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 140, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dice_wobble",
    )
    val bounceY by infinite.animateFloat(
        initialValue = 0f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 160, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dice_bounce_y",
    )
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dice_pulse",
    )
    val sparklePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dice_sparkle",
    )
    val scale by animateFloatAsState(
        targetValue = when {
            isRolling -> 1.18f
            celebrateSix -> 1.14f
            isReadyToRoll -> pulse
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "dice_scale",
    )

    val palette = ownerColor.palette()
    val borderColor = when {
        celebrateSix -> RoyalGoldBright
        isReadyToRoll -> RoyalGoldBright
        diceStyle.borderOverrideColor != null -> Color(diceStyle.borderOverrideColor)
        else -> palette.primary
    }
    val touchBoxSize = maxOf(size + 10.dp, 48.dp)
    val corner = (size * 0.24f).coerceAtLeast(8.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(touchBoxSize)
            .semantics {
                contentDescription = "Dice for ${ownerColor.displayName} showing $value. ${
                    if (enabled) "Tap to roll" else ""
                }"
            }
            .testTag(testTag)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        // Golden sparkle burst when rolling a 6
        if (celebrateSix) {
            Canvas(modifier = Modifier.size(touchBoxSize + 10.dp)) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseR = this.size.minDimension * 0.42f
                val burstR = baseR * (1.0f + sparklePhase * 0.24f)
                for (i in 0 until 8) {
                    val angle = (i * 45.0) * (PI / 180.0)
                    val inner = Offset(
                        center.x + (cos(angle) * baseR * 0.78f).toFloat(),
                        center.y + (sin(angle) * baseR * 0.78f).toFloat(),
                    )
                    val outer = Offset(
                        center.x + (cos(angle) * burstR).toFloat(),
                        center.y + (sin(angle) * burstR).toFloat(),
                    )
                    drawLine(
                        color = if (i % 2 == 0) RoyalGoldBright else Color.White,
                        start = inner,
                        end = outer,
                        strokeWidth = 3f,
                    )
                    drawCircle(
                        color = RoyalGoldBright.copy(alpha = 0.85f),
                        radius = 3.2f,
                        center = outer,
                    )
                }
            }
        }

        // Pulsing halo ring when ready for the active human player to roll
        if (isReadyToRoll && !celebrateSix) {
            Box(
                modifier = Modifier
                    .size(size + 8.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(corner + 4.dp))
                    .background(RoyalGoldBright.copy(alpha = 0.24f))
                    .border(2.dp, RoyalGoldBright.copy(alpha = 0.9f), RoundedCornerShape(corner + 4.dp)),
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .offset(y = if (isRolling && animationsEnabled) bounceY.dp else 0.dp)
                .scale(if (animationsEnabled) scale else if (isReadyToRoll) 1.04f else 1f)
                .rotate(
                    if (!animationsEnabled) 0f
                    else if (isRolling) spin + wobble
                    else if (celebrateSix) wobble * 0.35f
                    else 0f,
                )
                .shadow(if (isRolling) 14.dp else 8.dp, RoundedCornerShape(corner))
                .clip(RoundedCornerShape(corner))
                .background(
                    Brush.linearGradient(
                        if (celebrateSix) {
                            listOf(Color(0xFFFFFDF0), Color(0xFFFFF3C4), Color(0xFFFDE68A))
                        } else {
                            diceStyle.bodyColors.map { Color(it) }
                        },
                    ),
                )
                .border(
                    width = if (celebrateSix) 3.dp else (size * 0.045f).coerceIn(2.dp, 3.dp),
                    color = borderColor,
                    shape = RoundedCornerShape(corner),
                )
                .padding((size * 0.11f).coerceAtLeast(4.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val r = w * 0.115f
                val left = w * 0.22f
                val midX = w * 0.50f
                val right = w * 0.78f
                val top = h * 0.22f
                val midY = h * 0.50f
                val bottom = h * 0.78f

                val pips = when (value.coerceIn(1, 6)) {
                    1 -> listOf(Offset(midX, midY))
                    2 -> listOf(Offset(left, top), Offset(right, bottom))
                    3 -> listOf(Offset(left, top), Offset(midX, midY), Offset(right, bottom))
                    4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
                    5 -> listOf(
                        Offset(left, top), Offset(right, top), Offset(midX, midY),
                        Offset(left, bottom), Offset(right, bottom),
                    )
                    else -> listOf(
                        Offset(left, top), Offset(right, top),
                        Offset(left, midY), Offset(right, midY),
                        Offset(left, bottom), Offset(right, bottom),
                    )
                }

                val pipColor = if (value == 6) {
                    Color(diceStyle.sixPipColor)
                } else {
                    diceStyle.pipOverrideColor?.let { Color(it) } ?: palette.dark
                }
                pips.forEach { pt ->
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.22f),
                        radius = r * 1.06f,
                        center = Offset(pt.x, pt.y + 1.5f),
                    )
                    drawCircle(
                        color = pipColor,
                        radius = r,
                        center = pt,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.34f),
                        radius = r * 0.30f,
                        center = Offset(pt.x - r * 0.25f, pt.y - r * 0.25f),
                    )
                }
            }
        }
    }
}
