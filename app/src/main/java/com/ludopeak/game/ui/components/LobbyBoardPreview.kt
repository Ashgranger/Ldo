package com.ludopeak.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.game.LudoBoardGeometry
import com.ludopeak.game.game.LudoConstants
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.ui.theme.BoardAlabaster
import com.ludopeak.game.ui.theme.BoardGridStroke
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyDark
import com.ludopeak.game.ui.theme.SafeStarGold
import com.ludopeak.game.ui.theme.palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Live animated miniature Ludo board for the Setup Lobby.
 * Dynamically reflects the selected [BoardTheme], active participant colors, and player avatars.
 */
@Composable
fun LobbyBoardPreview(
    players: List<PlayerSetupConfig>,
    boardTheme: BoardTheme,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "lobby_board_fx")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "yard_pulse",
    )
    val trackProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = LudoConstants.MAIN_TRACK_LENGTH.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "track_patrol",
    )

    val frameColors = remember(boardTheme) { boardTheme.frameColors.map { Color(it) } }
    val borderColors = remember(boardTheme) { boardTheme.borderColors.map { Color(it) } }
    val playersByColor = remember(players) { players.associateBy { it.color } }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(14.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(frameColors))
            .border(2.5.dp, Brush.linearGradient(borderColors), RoundedCornerShape(20.dp))
            .padding(7.dp)
            .testTag("lobby_board_preview"),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(BoardAlabaster),
        ) {
            val cell = size.width / LudoConstants.BOARD_SIZE.toFloat()

            // Base grid lines
            for (r in 0 until 15) {
                for (c in 0 until 15) {
                    val inYard = (r < 6 && c < 6) || (r < 6 && c >= 9) || (r >= 9 && c < 6) || (r >= 9 && c >= 9)
                    val inCenter = r in 6..8 && c in 6..8
                    if (!inYard && !inCenter) {
                        drawRect(
                            color = BoardAlabaster,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell),
                        )
                        drawRect(
                            color = BoardGridStroke.copy(alpha = 0.65f),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell),
                            style = Stroke(width = 0.7f),
                        )
                    }
                }
            }

            // 5-cell colored home lanes
            LudoBoardGeometry.HOME_LANES.forEach { (color, cells) ->
                val pal = color.palette()
                val isActive = color in playersByColor
                cells.forEach { gc ->
                    drawRect(
                        color = if (isActive) pal.primary else pal.primary.copy(alpha = 0.28f),
                        topLeft = Offset(gc.col * cell, gc.row * cell),
                        size = Size(cell, cell),
                    )
                    drawRect(
                        color = BoardGridStroke.copy(alpha = 0.5f),
                        topLeft = Offset(gc.col * cell, gc.row * cell),
                        size = Size(cell, cell),
                        style = Stroke(width = 0.6f),
                    )
                }
            }

            // Colored start cells + safe stars
            PlayerColor.entries.forEach { color ->
                val gc = LudoBoardGeometry.MAIN_TRACK[color.startIndex]
                val isActive = color in playersByColor
                drawRect(
                    color = if (isActive) color.palette().primary else color.palette().primary.copy(alpha = 0.30f),
                    topLeft = Offset(gc.col * cell, gc.row * cell),
                    size = Size(cell, cell),
                )
            }
            LudoConstants.STAR_GLOBAL_INDICES.forEach { idx ->
                val gc = LudoBoardGeometry.MAIN_TRACK[idx]
                drawMiniStar(
                    center = Offset((gc.col + 0.5f) * cell, (gc.row + 0.5f) * cell),
                    outerR = cell * 0.36f,
                    color = SafeStarGold,
                )
            }

            // Four corner home yards
            drawPreviewYard(PlayerColor.GREEN, 0, 0, cell, PlayerColor.GREEN in playersByColor, pulse)
            drawPreviewYard(PlayerColor.YELLOW, 0, 9, cell, PlayerColor.YELLOW in playersByColor, pulse)
            drawPreviewYard(PlayerColor.RED, 9, 0, cell, PlayerColor.RED in playersByColor, pulse)
            drawPreviewYard(PlayerColor.BLUE, 9, 9, cell, PlayerColor.BLUE in playersByColor, pulse)

            // Center royal finish triangles
            val cx = 7.5f * cell
            val cy = 7.5f * cell
            val left = 6f * cell
            val right = 9f * cell
            val top = 6f * cell
            val bottom = 9f * cell
            drawTriangle(Offset(left, top), Offset(left, bottom), Offset(cx, cy), PlayerColor.GREEN.palette().primary)
            drawTriangle(Offset(left, top), Offset(right, top), Offset(cx, cy), PlayerColor.YELLOW.palette().primary)
            drawTriangle(Offset(right, top), Offset(right, bottom), Offset(cx, cy), PlayerColor.BLUE.palette().primary)
            drawTriangle(Offset(left, bottom), Offset(right, bottom), Offset(cx, cy), PlayerColor.RED.palette().primary)

            // Pulsing center jewel
            drawCircle(
                color = RoyalGoldBright.copy(alpha = 0.45f + pulse * 0.4f),
                radius = cell * (0.58f + pulse * 0.14f),
                center = Offset(cx, cy),
            )
            drawCircle(
                color = RoyalNavyDark,
                radius = cell * 0.34f,
                center = Offset(cx, cy),
            )
            drawMiniStar(Offset(cx, cy), cell * 0.28f, RoyalGoldBright)

            // Lively orbiting patrol tokens (one per active player, spaced around the 52-cell track)
            players.forEachIndexed { idx, player ->
                val rawPos = (trackProgress + idx * (LudoConstants.MAIN_TRACK_LENGTH.toFloat() / players.size.coerceAtLeast(1))) % LudoConstants.MAIN_TRACK_LENGTH
                val i0 = floor(rawPos).toInt() % LudoConstants.MAIN_TRACK_LENGTH
                val i1 = (i0 + 1) % LudoConstants.MAIN_TRACK_LENGTH
                val frac = rawPos - floor(rawPos)
                val p0 = LudoBoardGeometry.MAIN_TRACK[i0]
                val p1 = LudoBoardGeometry.MAIN_TRACK[i1]
                val x = (p0.col + (p1.col - p0.col) * frac + 0.5f) * cell
                val y = (p0.row + (p1.row - p0.row) * frac + 0.5f) * cell
                val hopOffset = sin(frac * PI).toFloat() * cell * 0.20f
                val pal = player.color.palette()
                drawCircle(
                    color = Color.Black.copy(alpha = 0.26f),
                    radius = cell * 0.33f,
                    center = Offset(x, y + cell * 0.10f),
                )
                drawCircle(
                    color = pal.dark,
                    radius = cell * 0.34f,
                    center = Offset(x, y - hopOffset),
                )
                drawCircle(
                    color = pal.primary,
                    radius = cell * 0.26f,
                    center = Offset(x, y - hopOffset),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f),
                    radius = cell * 0.09f,
                    center = Offset(x - cell * 0.07f, y - hopOffset - cell * 0.07f),
                )
            }
        }

        // Overlay miniature player avatars in each active yard center
        SeatBadgeOverlay(playersByColor[PlayerColor.GREEN], Alignment.TopStart)
        SeatBadgeOverlay(playersByColor[PlayerColor.YELLOW], Alignment.TopEnd)
        SeatBadgeOverlay(playersByColor[PlayerColor.RED], Alignment.BottomStart)
        SeatBadgeOverlay(playersByColor[PlayerColor.BLUE], Alignment.BottomEnd)
    }
}

@Composable
private fun SeatBadgeOverlay(
    player: PlayerSetupConfig?,
    alignment: Alignment,
) {
    if (player == null) return
    val pal = player.color.palette()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        contentAlignment = alignment,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            PlayerAvatarBadge(
                avatarId = player.avatarId,
                size = 30.dp,
                borderColor = Color.White,
                borderWidth = 2.dp,
            )
            if (player.isAi) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(pal.dark)
                        .border(1.dp, Color.White, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = "AI",
                        tint = RoyalGoldBright,
                        modifier = Modifier.size(9.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawPreviewYard(
    color: PlayerColor,
    startRow: Int,
    startCol: Int,
    cell: Float,
    isActive: Boolean,
    pulse: Float,
) {
    val pal = color.palette()
    val x = startCol * cell
    val y = startRow * cell
    val yardSize = 6f * cell
    val baseColor = if (isActive) pal.primary else pal.primary.copy(alpha = 0.24f)

    drawRect(color = baseColor, topLeft = Offset(x, y), size = Size(yardSize, yardSize))
    if (isActive) {
        drawRect(
            color = Color.White.copy(alpha = 0.16f + pulse * 0.22f),
            topLeft = Offset(x + cell * 0.12f, y + cell * 0.12f),
            size = Size(yardSize - cell * 0.24f, yardSize - cell * 0.24f),
            style = Stroke(width = cell * 0.14f),
        )
    }

    val inset = cell * 0.85f
    drawRoundRect(
        color = if (isActive) BoardAlabaster else BoardAlabaster.copy(alpha = 0.5f),
        topLeft = Offset(x + inset, y + inset),
        size = Size(yardSize - inset * 2f, yardSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f),
    )

    // 4 mini token slots inside yard
    val offsets = listOf(1.9f to 1.9f, 1.9f to 4.1f, 4.1f to 1.9f, 4.1f to 4.1f)
    offsets.forEachIndexed { idx, (or, oc) ->
        val bob = if (isActive) sin(pulse * PI + idx * 0.8).toFloat() * cell * 0.08f else 0f
        val cx = x + oc * cell
        val cy = y + or * cell
        drawCircle(
            color = if (isActive) pal.primary.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.1f),
            radius = cell * 0.54f,
            center = Offset(cx, cy),
        )
        if (isActive) {
            drawCircle(
                color = pal.primary,
                radius = cell * 0.36f,
                center = Offset(cx, cy - bob),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = cell * 0.12f,
                center = Offset(cx - cell * 0.1f, cy - bob - cell * 0.1f),
            )
        }
    }
}

private fun DrawScope.drawTriangle(a: Offset, b: Offset, c: Offset, color: Color) {
    val path = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawMiniStar(center: Offset, outerR: Float, color: Color) {
    val innerR = outerR * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * PI / 5.0
        val r = if (i % 2 == 0) outerR else innerR
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color = color)
}
