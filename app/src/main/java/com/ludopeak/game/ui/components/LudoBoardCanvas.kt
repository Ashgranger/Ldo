package com.ludopeak.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.GridPoint
import com.ludopeak.game.game.LudoBoardGeometry
import com.ludopeak.game.game.LudoConstants
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.TurnPhase
import com.ludopeak.game.ui.ActiveTokenAnimation
import com.ludopeak.game.ui.CaptureBurstEffect
import com.ludopeak.game.ui.theme.BoardAlabaster
import com.ludopeak.game.ui.theme.BoardGridStroke
import com.ludopeak.game.ui.theme.BoardWoodFrame
import com.ludopeak.game.ui.theme.LudoBlue
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.LudoRed
import com.ludopeak.game.ui.theme.LudoYellow
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.SafeStarGold
import com.ludopeak.game.ui.theme.palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderToken(
    val playerIndex: Int,
    val tokenId: Int,
    val color: PlayerColor,
    val point: GridPoint,
    val isValid: Boolean,
    val isActiveMoving: Boolean,
    val isReturningHome: Boolean = false,
    val isSafeProtected: Boolean = false,
    val stackSize: Int = 1,
    val scale: Float = 1f,
)

@Composable
fun LudoBoardCanvas(
    gameState: GameState,
    highlightValidMoves: Boolean,
    activeTokenAnim: ActiveTokenAnimation?,
    captureBurst: CaptureBurstEffect?,
    onTokenTap: (playerIndex: Int, tokenId: Int) -> Unit,
    modifier: Modifier = Modifier,
    boardTheme: com.ludopeak.game.data.BoardTheme = com.ludopeak.game.data.BoardTheme.CLASSIC_ROYAL,
    tokenStyle: com.ludopeak.game.data.TokenStyle = com.ludopeak.game.data.TokenStyle.ROYAL_JEWEL,
    tokenAnimationsEnabled: Boolean = true,
    returningTokenAnims: List<ActiveTokenAnimation> = emptyList(),
) {
    val infinite = rememberInfiniteTransition(label = "board_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "token_pulse",
    )

    // Precompute display tokens with clean fan-out offsets for stacked tokens on the same cell
    val renderTokens = remember(gameState, activeTokenAnim, returningTokenAnims, highlightValidMoves) {
        val showHighlights = highlightValidMoves &&
            gameState.phase == TurnPhase.WAIT_FOR_MOVE &&
            !gameState.currentPlayer.isAi

        val returningKeys = returningTokenAnims.map { it.playerIndex to it.tokenId }.toSet()

        // Group tokens sharing the same track/lane square
        val groups = mutableMapOf<String, MutableList<Pair<Int, Int>>>()
        gameState.players.forEachIndexed { pIdx, player ->
            player.tokens.forEach { token ->
                val isAnim = (activeTokenAnim != null &&
                    activeTokenAnim.playerIndex == pIdx &&
                    activeTokenAnim.tokenId == token.id) ||
                    (pIdx to token.id) in returningKeys
                if (!isAnim) {
                    val key = LudoBoardGeometry.getStackKey(player.color, token)
                    if (key != null) {
                        groups.getOrPut(key) { mutableListOf() }.add(pIdx to token.id)
                    }
                }
            }
        }

        val list = mutableListOf<RenderToken>()
        gameState.players.forEachIndexed { pIdx, player ->
            player.tokens.forEach { token ->
                val isAnim = (activeTokenAnim != null &&
                    activeTokenAnim.playerIndex == pIdx &&
                    activeTokenAnim.tokenId == token.id) ||
                    (pIdx to token.id) in returningKeys
                if (isAnim) return@forEach

                val basePoint = LudoBoardGeometry.getTokenPoint(player.color, token)
                val key = LudoBoardGeometry.getStackKey(player.color, token)
                val group = if (key != null) groups[key] else null

                var finalPoint = basePoint
                var scale = 1f
                var stackSize = 1

                if (group != null && group.size > 1) {
                    val indexInStack = group.indexOf(pIdx to token.id).coerceAtLeast(0)
                    stackSize = group.size
                    val spread = if (group.size == 2) 0.20f else 0.22f
                    val offset = stackOffset(indexInStack, group.size, spread)
                    finalPoint = GridPoint(basePoint.row + offset.first, basePoint.col + offset.second)
                    scale = if (group.size == 2) 0.80f else 0.70f
                }

                val isValid = showHighlights &&
                    pIdx == gameState.currentPlayerIndex &&
                    token.id in gameState.validMoveTokenIds

                val isSafeProtected = token.isOnMainTrack &&
                    LudoBoardGeometry.toGlobalIndex(player.color, token.progress) in LudoConstants.SAFE_GLOBAL_INDICES

                list += RenderToken(
                    playerIndex = pIdx,
                    tokenId = token.id,
                    color = player.color,
                    point = finalPoint,
                    isValid = isValid,
                    isActiveMoving = false,
                    isSafeProtected = isSafeProtected,
                    stackSize = stackSize,
                    scale = if (token.isFinished) 0.72f else scale,
                )
            }
        }

        // Put valid tokens on top so they are never obscured by opponents
        val sorted = list.sortedWith(compareBy<RenderToken> { it.isValid }.thenBy { it.playerIndex == gameState.currentPlayerIndex })

        val returningRendered = returningTokenAnims.mapNotNull { anim ->
            val victim = gameState.players.getOrNull(anim.playerIndex) ?: return@mapNotNull null
            RenderToken(
                playerIndex = anim.playerIndex,
                tokenId = anim.tokenId,
                color = victim.color,
                point = anim.point,
                isValid = false,
                isActiveMoving = true,
                isReturningHome = true,
                scale = anim.scale,
            )
        }

        val activeRendered = if (activeTokenAnim != null) {
            val animPlayer = gameState.players.getOrNull(activeTokenAnim.playerIndex)
            if (animPlayer != null) {
                listOf(
                    RenderToken(
                        playerIndex = activeTokenAnim.playerIndex,
                        tokenId = activeTokenAnim.tokenId,
                        color = animPlayer.color,
                        point = activeTokenAnim.point,
                        isValid = false,
                        isActiveMoving = true,
                        scale = activeTokenAnim.scale,
                    ),
                )
            } else {
                emptyList()
            }
        } else {
            emptyList()
        }

        sorted + returningRendered + activeRendered
    }

    // Outer royal wood & gold frame wrapping the authentic 15x15 Ludo board
    val frameColors = remember(boardTheme) { boardTheme.frameColors.map { Color(it) } }
    val borderColors = remember(boardTheme) { boardTheme.borderColors.map { Color(it) } }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(16.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(frameColors))
            .border(
                width = 3.dp,
                brush = Brush.linearGradient(borderColors),
                shape = RoundedCornerShape(20.dp),
            )
            .padding(6.dp)
            .testTag("ludo_board"),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(BoardAlabaster)
                .pointerInput(renderTokens, gameState.currentPlayerIndex, gameState.validMoveTokenIds, gameState.phase) {
                    detectTapGestures { tapOffset ->
                        if (gameState.phase != TurnPhase.WAIT_FOR_MOVE || gameState.currentPlayer.isAi) return@detectTapGestures
                        val cellPx = size.width / LudoConstants.BOARD_SIZE.toFloat()
                        val tapRow = tapOffset.y / cellPx
                        val tapCol = tapOffset.x / cellPx

                        // Match nearest valid movable token within a generous 0.95-cell touch radius
                        val candidate = renderTokens
                            .filter { it.playerIndex == gameState.currentPlayerIndex && it.tokenId in gameState.validMoveTokenIds }
                            .map { rt ->
                                val dist = hypot(tapRow - rt.point.row, tapCol - rt.point.col)
                                rt to dist
                            }
                            .filter { it.second <= 0.95f }
                            .minByOrNull { it.second }
                            ?.first

                        if (candidate != null) {
                            onTokenTap(candidate.playerIndex, candidate.tokenId)
                        }
                    }
                },
        ) {
            val cell = size.width / LudoConstants.BOARD_SIZE.toFloat()
            val activeColor = gameState.currentPlayer.color

            // 1. Base white cells & hairline grid
            drawBoardGrid(cell)

            // 2. Four 6x6 Home Yards with pulsing highlight on active player's yard
            drawHomeYard(PlayerColor.GREEN, 0, 0, cell, isActive = activeColor == PlayerColor.GREEN, pulse = pulse)
            drawHomeYard(PlayerColor.YELLOW, 0, 9, cell, isActive = activeColor == PlayerColor.YELLOW, pulse = pulse)
            drawHomeYard(PlayerColor.RED, 9, 0, cell, isActive = activeColor == PlayerColor.RED, pulse = pulse)
            drawHomeYard(PlayerColor.BLUE, 9, 9, cell, isActive = activeColor == PlayerColor.BLUE, pulse = pulse)

            // 3. Colored 5-cell Home Lanes
            LudoBoardGeometry.HOME_LANES.forEach { (color, cells) ->
                val p = color.palette()
                cells.forEach { gc ->
                    drawRect(
                        color = p.primary,
                        topLeft = Offset(gc.col * cell, gc.row * cell),
                        size = Size(cell, cell),
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(gc.col * cell + cell * 0.08f, gc.row * cell + cell * 0.08f),
                        size = Size(cell * 0.84f, cell * 0.84f),
                        style = Stroke(width = cell * 0.04f),
                    )
                    drawRect(
                        color = BoardGridStroke,
                        topLeft = Offset(gc.col * cell, gc.row * cell),
                        size = Size(cell, cell),
                        style = Stroke(width = 1f),
                    )
                }
            }

            // 4. Colored Start Squares with safe star + arrow tint
            PlayerColor.entries.forEach { color ->
                val gc = LudoBoardGeometry.MAIN_TRACK[color.startIndex]
                val p = color.palette()
                drawRect(
                    color = p.primary,
                    topLeft = Offset(gc.col * cell, gc.row * cell),
                    size = Size(cell, cell),
                )
                drawStar(
                    center = Offset((gc.col + 0.5f) * cell, (gc.row + 0.5f) * cell),
                    outerRadius = cell * 0.30f,
                    innerRadius = cell * 0.13f,
                    fill = Color.White.copy(alpha = 0.90f),
                    stroke = p.dark.copy(alpha = 0.4f),
                )
                drawRect(
                    color = BoardGridStroke,
                    topLeft = Offset(gc.col * cell, gc.row * cell),
                    size = Size(cell, cell),
                    style = Stroke(width = 1f),
                )
            }

            // 5. Four Star Safe Squares
            LudoConstants.STAR_GLOBAL_INDICES.forEach { gIdx ->
                val gc = LudoBoardGeometry.MAIN_TRACK[gIdx]
                drawRect(
                    color = Color(0xFFFFF8E1),
                    topLeft = Offset(gc.col * cell, gc.row * cell),
                    size = Size(cell, cell),
                )
                drawStar(
                    center = Offset((gc.col + 0.5f) * cell, (gc.row + 0.5f) * cell),
                    outerRadius = cell * 0.32f,
                    innerRadius = cell * 0.14f,
                    fill = SafeStarGold.copy(alpha = 0.85f),
                    stroke = Color(0xFF92400E),
                )
                drawRect(
                    color = BoardGridStroke,
                    topLeft = Offset(gc.col * cell, gc.row * cell),
                    size = Size(cell, cell),
                    style = Stroke(width = 1f),
                )
            }

            // 6. Subtle directional entry arrows pointing into each home lane
            drawEntryArrow(row = 14, col = 7, dirDeg = -90f, cell = cell, color = LudoRed)
            drawEntryArrow(row = 7, col = 0, dirDeg = 0f, cell = cell, color = LudoGreen)
            drawEntryArrow(row = 0, col = 7, dirDeg = 90f, cell = cell, color = LudoYellow)
            drawEntryArrow(row = 7, col = 14, dirDeg = 180f, cell = cell, color = LudoBlue)

            // 7. Center 3x3 Finishing Zone (4 crisp colored triangles + gold crest)
            drawCenterFinishZone(cell)

            // 8. Capture burst visual effect (if active)
            if (captureBurst != null) {
                val center = Offset(captureBurst.point.col * cell, captureBurst.point.row * cell)
                drawCircle(
                    color = captureBurst.color.palette().primary.copy(alpha = 0.35f),
                    radius = cell * 1.15f,
                    center = center,
                )
                drawCircle(
                    color = RoyalGoldBright,
                    radius = cell * 0.90f,
                    center = center,
                    style = Stroke(width = cell * 0.10f),
                )
                drawStar(
                    center = center,
                    outerRadius = cell * 0.72f,
                    innerRadius = cell * 0.28f,
                    fill = RoyalGoldBright.copy(alpha = 0.8f),
                    stroke = captureBurst.color.palette().dark,
                )
            }

            // 9. Draw all tokens (stacked offsets, glowing pulse ring on valid moves, safe shield, returning captures)
            renderTokens.forEach { rt ->
                val lift = if (rt.isValid && tokenAnimationsEnabled) -cell * 0.08f * pulse else 0f
                val center = Offset(rt.point.col * cell, rt.point.row * cell + lift)
                drawTokenPawn(
                    center = center,
                    baseRadius = cell * 0.38f * rt.scale,
                    color = rt.color,
                    tokenStyle = tokenStyle,
                    isValid = rt.isValid,
                    isMoving = rt.isActiveMoving,
                    isReturningHome = rt.isReturningHome,
                    isSafeProtected = rt.isSafeProtected,
                    pulse = if (tokenAnimationsEnabled) pulse else 0.5f,
                )
            }

            // 10. Mini count badges when 3+ tokens overlap heavily (helps readability)
            val stackCounts = mutableMapOf<String, Pair<Offset, Int>>()
            gameState.players.forEach { p ->
                p.tokens.forEach { t ->
                    val k = LudoBoardGeometry.getStackKey(p.color, t) ?: return@forEach
                    val pt = LudoBoardGeometry.getTokenPoint(p.color, t)
                    val cur = stackCounts[k]?.second ?: 0
                    stackCounts[k] = Offset(pt.col * cell, pt.row * cell) to (cur + 1)
                }
            }
            stackCounts.values.filter { it.second >= 3 }.forEach { (center, count) ->
                val badgeCenter = Offset(center.x + cell * 0.30f, center.y - cell * 0.30f)
                drawCircle(Color(0xFF0F172A), radius = cell * 0.18f, center = badgeCenter)
                drawCircle(RoyalGoldBright, radius = cell * 0.18f, center = badgeCenter, style = Stroke(1.5f))
                drawContext.canvas.nativeCanvas.drawText(
                    count.toString(),
                    badgeCenter.x,
                    badgeCenter.y + cell * 0.08f,
                    android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = cell * 0.24f
                        textAlign = android.graphics.Paint.Align.CENTER
                        isFakeBoldText = true
                        isAntiAlias = true
                    },
                )
            }
        }
    }
}

private fun stackOffset(index: Int, total: Int, spread: Float): Pair<Float, Float> {
    return when (total) {
        2 -> if (index == 0) -spread * 0.7f to -spread * 0.7f else spread * 0.7f to spread * 0.7f
        3 -> when (index) {
            0 -> -spread * 0.75f to 0f
            1 -> spread * 0.55f to -spread * 0.75f
            else -> spread * 0.55f to spread * 0.75f
        }
        else -> {
            val col = if (index % 2 == 0) -spread else spread
            val row = if ((index / 2) % 2 == 0) -spread else spread
            row to col
        }
    }
}

private fun DrawScope.drawBoardGrid(cell: Float) {
    drawRect(color = BoardAlabaster, size = size)
    for (i in 0..LudoConstants.BOARD_SIZE) {
        val pos = i * cell
        drawLine(BoardGridStroke, Offset(pos, 0f), Offset(pos, size.height), strokeWidth = 1f)
        drawLine(BoardGridStroke, Offset(0f, pos), Offset(size.width, pos), strokeWidth = 1f)
    }
}

private fun DrawScope.drawHomeYard(
    color: PlayerColor,
    startRow: Int,
    startCol: Int,
    cell: Float,
    isActive: Boolean,
    pulse: Float,
) {
    val p = color.palette()
    val x = startCol * cell
    val y = startRow * cell
    val side = 6f * cell

    // Outer rich colored quadrant
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(p.light.copy(alpha = 0.92f), p.primary, p.dark),
            start = Offset(x, y),
            end = Offset(x + side, y + side),
        ),
        topLeft = Offset(x, y),
        size = Size(side, side),
    )

    // Pulsing golden turn indicator frame on the active player's yard
    if (isActive) {
        drawRect(
            color = RoyalGoldBright.copy(alpha = 0.45f + pulse * 0.5f),
            topLeft = Offset(x + cell * 0.08f, y + cell * 0.08f),
            size = Size(side - cell * 0.16f, side - cell * 0.16f),
            style = Stroke(width = cell * 0.22f),
        )
    }

    // Crisp white inner courtyard box
    val inset = cell * 0.95f
    drawRoundRect(
        color = Color(0xFFFFFDF8),
        topLeft = Offset(x + inset, y + inset),
        size = Size(side - inset * 2f, side - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.55f, cell * 0.55f),
    )
    drawRoundRect(
        color = p.dark.copy(alpha = 0.25f),
        topLeft = Offset(x + inset, y + inset),
        size = Size(side - inset * 2f, side - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.55f, cell * 0.55f),
        style = Stroke(width = cell * 0.06f),
    )

    // Four circular token pedestal slots
    for (id in 0..3) {
        val slot = LudoBoardGeometry.getHomeSlotCenter(color, id)
        val c = Offset(slot.col * cell, slot.row * cell)
        drawCircle(
            color = p.tint,
            radius = cell * 0.58f,
            center = c,
        )
        drawCircle(
            color = p.primary,
            radius = cell * 0.48f,
            center = c,
            style = Stroke(width = cell * 0.09f),
        )
    }
}

private fun DrawScope.drawCenterFinishZone(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val cx = 7.5f * cell
    val cy = 7.5f * cell

    // Top triangle: YELLOW
    drawPath(
        Path().apply {
            moveTo(left, top)
            lineTo(right, top)
            lineTo(cx, cy)
            close()
        },
        color = LudoYellow,
    )
    // Right triangle: BLUE
    drawPath(
        Path().apply {
            moveTo(right, top)
            lineTo(right, bottom)
            lineTo(cx, cy)
            close()
        },
        color = LudoBlue,
    )
    // Bottom triangle: RED
    drawPath(
        Path().apply {
            moveTo(left, bottom)
            lineTo(right, bottom)
            lineTo(cx, cy)
            close()
        },
        color = LudoRed,
    )
    // Left triangle: GREEN
    drawPath(
        Path().apply {
            moveTo(left, top)
            lineTo(left, bottom)
            lineTo(cx, cy)
            close()
        },
        color = LudoGreen,
    )

    // Crisp white separator lines
    drawLine(Color.White, Offset(left, top), Offset(right, bottom), strokeWidth = cell * 0.06f)
    drawLine(Color.White, Offset(right, top), Offset(left, bottom), strokeWidth = cell * 0.06f)
    drawRect(BoardWoodFrame, Offset(left, top), Size(3f * cell, 3f * cell), style = Stroke(width = cell * 0.06f))

    // Center Royal Crown Star Medallion
    drawCircle(Color(0xFF1E293B), radius = cell * 0.44f, center = Offset(cx, cy))
    drawCircle(RoyalGoldBright, radius = cell * 0.40f, center = Offset(cx, cy), style = Stroke(cell * 0.06f))
    drawStar(
        center = Offset(cx, cy),
        outerRadius = cell * 0.28f,
        innerRadius = cell * 0.12f,
        fill = RoyalGoldBright,
        stroke = Color(0xFF78350F),
    )
}

private fun DrawScope.drawEntryArrow(
    row: Int,
    col: Int,
    dirDeg: Float,
    cell: Float,
    color: Color,
) {
    val cx = (col + 0.5f) * cell
    val cy = (row + 0.5f) * cell
    val r = cell * 0.24f
    val rad = dirDeg * (PI / 180.0)
    val tip = Offset(cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat())
    val left = Offset(
        cx + (cos(rad + 2.35) * r).toFloat(),
        cy + (sin(rad + 2.35) * r).toFloat(),
    )
    val right = Offset(
        cx + (cos(rad - 2.35) * r).toFloat(),
        cy + (sin(rad - 2.35) * r).toFloat(),
    )
    drawPath(
        Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(left.x, left.y)
            lineTo(right.x, right.y)
            close()
        },
        color = color.copy(alpha = 0.85f),
    )
}

private fun DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    fill: Color,
    stroke: Color,
) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-PI / 2.0) + i * (PI / 5.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = fill)
    drawPath(path, color = stroke, style = Stroke(width = 1.6f))
}

private fun DrawScope.drawTokenPawn(
    center: Offset,
    baseRadius: Float,
    color: PlayerColor,
    tokenStyle: com.ludopeak.game.data.TokenStyle,
    isValid: Boolean,
    isMoving: Boolean,
    isReturningHome: Boolean,
    isSafeProtected: Boolean,
    pulse: Float,
) {
    val p = color.palette()
    val r = if (isValid) baseRadius * (1.0f + pulse * 0.14f) else baseRadius

    // Subtle protective shield halo when resting on a safe star/start square
    if (isSafeProtected && !isValid && !isMoving) {
        drawCircle(
            color = SafeStarGold.copy(alpha = 0.65f),
            radius = r * 1.18f,
            center = center,
            style = Stroke(width = r * 0.12f),
        )
    }

    // Fading gold ring around captured opponent token gliding back home
    if (isReturningHome) {
        drawCircle(
            color = RoyalGoldBright.copy(alpha = 0.45f),
            radius = r * 1.38f,
            center = center,
            style = Stroke(width = r * 0.16f),
        )
    }

    // Glowing halo ring for valid movable tokens
    if (isValid) {
        drawCircle(
            color = RoyalGoldBright.copy(alpha = 0.35f + pulse * 0.45f),
            radius = r * (1.42f + pulse * 0.28f),
            center = center,
        )
        drawCircle(
            color = Color.White,
            radius = r * (1.28f + pulse * 0.14f),
            center = center,
            style = Stroke(width = r * 0.18f),
        )
    }

    // Drop shadow for crisp elevation off the board
    drawCircle(
        color = Color.Black.copy(alpha = if (isMoving) 0.42f else 0.32f),
        radius = r * 0.98f,
        center = Offset(center.x, center.y + r * (if (isMoving) 0.38f else 0.18f)),
    )

    when (tokenStyle) {
        com.ludopeak.game.data.TokenStyle.ROYAL_JEWEL -> {
            drawCircle(color = Color.White, radius = r, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.light, p.primary, p.dark),
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.28f),
                    radius = r * 1.15f,
                ),
                radius = r * 0.84f,
                center = center,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = r * 0.48f,
                center = center,
                style = Stroke(width = r * 0.11f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.82f),
                radius = r * 0.18f,
                center = Offset(center.x - r * 0.26f, center.y - r * 0.26f),
            )
        }
        com.ludopeak.game.data.TokenStyle.GOLDEN_CROWN -> {
            drawCircle(color = RoyalGoldBright, radius = r, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.light, p.primary, p.dark),
                    center = Offset(center.x, center.y - r * 0.15f),
                    radius = r * 0.95f,
                ),
                radius = r * 0.78f,
                center = center,
            )
            drawStar(
                center = center,
                outerRadius = r * 0.42f,
                innerRadius = r * 0.19f,
                fill = RoyalGoldBright,
                stroke = Color(0xFF78350F),
            )
        }
        com.ludopeak.game.data.TokenStyle.NEON_RING -> {
            drawCircle(color = Color(0xFF0F172A), radius = r, center = center)
            drawCircle(
                color = p.light,
                radius = r * 0.82f,
                center = center,
                style = Stroke(width = r * 0.22f),
            )
            drawCircle(
                color = p.primary,
                radius = r * 0.42f,
                center = center,
            )
            drawCircle(
                color = Color.White,
                radius = r * 0.16f,
                center = center,
            )
        }
        com.ludopeak.game.data.TokenStyle.CLASSIC_MATTE -> {
            drawCircle(color = p.dark, radius = r, center = center)
            drawCircle(color = p.primary, radius = r * 0.84f, center = center)
            drawCircle(color = Color.White.copy(alpha = 0.9f), radius = r * 0.34f, center = center)
        }
    }
}
