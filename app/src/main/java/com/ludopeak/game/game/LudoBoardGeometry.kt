package com.ludopeak.game.game

/**
 * Exact 15x15 grid coordinates (row 0..14, col 0..14) for the classic cross-shaped Ludo board.
 * Coordinates are expressed as fractional cell centers so animations and stacked tokens align seamlessly.
 */
data class GridPoint(val row: Float, val col: Float)

data class GridCell(val row: Int, val col: Int) {
    fun toCenterPoint(): GridPoint = GridPoint(row + 0.5f, col + 0.5f)
}

object LudoBoardGeometry {

    /**
     * Authentic 52-cell clockwise outer path starting at RED's start square (index 0 = row 13, col 6).
     */
    val MAIN_TRACK: List<GridCell> = listOf(
        // RED arm going UP (col 6)
        GridCell(13, 6), // 0: RED start (safe)
        GridCell(12, 6), // 1
        GridCell(11, 6), // 2
        GridCell(10, 6), // 3
        GridCell(9, 6),  // 4
        // GREEN arm going LEFT (row 8)
        GridCell(8, 5),  // 5
        GridCell(8, 4),  // 6
        GridCell(8, 3),  // 7
        GridCell(8, 2),  // 8: Star (safe)
        GridCell(8, 1),  // 9
        GridCell(8, 0),  // 10
        GridCell(7, 0),  // 11: GREEN home-lane entry
        // GREEN arm going RIGHT (row 6)
        GridCell(6, 0),  // 12
        GridCell(6, 1),  // 13: GREEN start (safe)
        GridCell(6, 2),  // 14
        GridCell(6, 3),  // 15
        GridCell(6, 4),  // 16
        GridCell(6, 5),  // 17
        // YELLOW arm going UP (col 6)
        GridCell(5, 6),  // 18
        GridCell(4, 6),  // 19
        GridCell(3, 6),  // 20
        GridCell(2, 6),  // 21: Star (safe)
        GridCell(1, 6),  // 22
        GridCell(0, 6),  // 23
        GridCell(0, 7),  // 24: YELLOW home-lane entry
        // YELLOW arm going DOWN (col 8)
        GridCell(0, 8),  // 25
        GridCell(1, 8),  // 26: YELLOW start (safe)
        GridCell(2, 8),  // 27
        GridCell(3, 8),  // 28
        GridCell(4, 8),  // 29
        GridCell(5, 8),  // 30
        // BLUE arm going RIGHT (row 6)
        GridCell(6, 9),  // 31
        GridCell(6, 10), // 32
        GridCell(6, 11), // 33
        GridCell(6, 12), // 34: Star (safe)
        GridCell(6, 13), // 35
        GridCell(6, 14), // 36
        GridCell(7, 14), // 37: BLUE home-lane entry
        // BLUE arm going LEFT (row 8)
        GridCell(8, 14), // 38
        GridCell(8, 13), // 39: BLUE start (safe)
        GridCell(8, 12), // 40
        GridCell(8, 11), // 41
        GridCell(8, 10), // 42
        GridCell(8, 9),  // 43
        // RED arm going DOWN (col 8)
        GridCell(9, 8),  // 44
        GridCell(10, 8), // 45
        GridCell(11, 8), // 46
        GridCell(12, 8), // 47: Star (safe)
        GridCell(13, 8), // 48
        GridCell(14, 8), // 49
        GridCell(14, 7), // 50: RED home-lane entry
        GridCell(14, 6), // 51
    )

    /** 5-cell colored home lanes leading toward the center finish triangle (progress 51..55). */
    val HOME_LANES: Map<PlayerColor, List<GridCell>> = mapOf(
        PlayerColor.RED to listOf(
            GridCell(13, 7), GridCell(12, 7), GridCell(11, 7), GridCell(10, 7), GridCell(9, 7),
        ),
        PlayerColor.GREEN to listOf(
            GridCell(7, 1), GridCell(7, 2), GridCell(7, 3), GridCell(7, 4), GridCell(7, 5),
        ),
        PlayerColor.YELLOW to listOf(
            GridCell(1, 7), GridCell(2, 7), GridCell(3, 7), GridCell(4, 7), GridCell(5, 7),
        ),
        PlayerColor.BLUE to listOf(
            GridCell(7, 13), GridCell(7, 12), GridCell(7, 11), GridCell(7, 10), GridCell(7, 9),
        ),
    )

    /** Home yard origin (top-left of each 6x6 colored quadrant). */
    val YARD_ORIGINS: Map<PlayerColor, GridCell> = mapOf(
        PlayerColor.GREEN to GridCell(0, 0),
        PlayerColor.YELLOW to GridCell(0, 9),
        PlayerColor.RED to GridCell(9, 0),
        PlayerColor.BLUE to GridCell(9, 9),
    )

    /** Exact centered 4 token slots inside each player's 6x6 home yard inner box. */
    fun getHomeSlotCenter(color: PlayerColor, tokenId: Int): GridPoint {
        val origin = YARD_ORIGINS.getValue(color)
        val rOff = when (tokenId) {
            0, 1 -> 2.1f
            else -> 3.9f
        }
        val cOff = when (tokenId) {
            0, 2 -> 2.1f
            else -> 3.9f
        }
        return GridPoint(origin.row + rOff, origin.col + cOff)
    }

    /** Exact positions inside the player's colored triangle in the 3x3 center finish zone. */
    fun getFinishSlotCenter(color: PlayerColor, tokenId: Int): GridPoint {
        val offsets = listOf(
            -0.28f to -0.18f,
            0.28f to -0.18f,
            -0.28f to 0.18f,
            0.28f to 0.18f,
        )
        val (dx, dy) = offsets[tokenId.coerceIn(0, 3)]
        return when (color) {
            PlayerColor.RED -> GridPoint(8.35f + dy * 0.65f, 7.5f + dx * 1.15f)
            PlayerColor.GREEN -> GridPoint(7.5f + dx * 1.15f, 6.65f + dy * 0.65f)
            PlayerColor.YELLOW -> GridPoint(6.65f + dy * 0.65f, 7.5f + dx * 1.15f)
            PlayerColor.BLUE -> GridPoint(7.5f + dx * 1.15f, 8.35f + dy * 0.65f)
        }
    }

    /** Convert player-relative progress (0..50) into global 0..51 track index. */
    fun toGlobalIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 0..LudoConstants.MAX_MAIN_TRACK_PROGRESS) return null
        return (color.startIndex + progress) % LudoConstants.MAIN_TRACK_LENGTH
    }

    /** Resolve any token state into its exact center position on the 15x15 grid. */
    fun getTokenPoint(color: PlayerColor, token: TokenState): GridPoint {
        return when {
            token.isInHome -> getHomeSlotCenter(color, token.id)
            token.isOnMainTrack -> {
                val globalIndex = toGlobalIndex(color, token.progress)!!
                MAIN_TRACK[globalIndex].toCenterPoint()
            }
            token.isInHomeLane -> {
                val laneIndex = token.progress - 51
                HOME_LANES.getValue(color)[laneIndex].toCenterPoint()
            }
            else -> getFinishSlotCenter(color, token.id)
        }
    }

    /** Build the cell-by-cell animation path from one progress state to another. */
    fun getStepPath(color: PlayerColor, tokenId: Int, fromProgress: Int, toProgress: Int): List<GridPoint> {
        if (fromProgress == -1 && toProgress == 0) {
            return listOf(getTokenPoint(color, TokenState(tokenId, 0)))
        }
        if (toProgress <= fromProgress) {
            return listOf(getTokenPoint(color, TokenState(tokenId, toProgress)))
        }
        return ((fromProgress + 1)..toProgress).map { step ->
            getTokenPoint(color, TokenState(tokenId, step))
        }
    }

    /** Canonical stack key so tokens sharing the exact same board square fan out cleanly. */
    fun getStackKey(color: PlayerColor, token: TokenState): String? {
        return when {
            token.isOnMainTrack -> "M_${toGlobalIndex(color, token.progress)}"
            token.isInHomeLane -> "H_${color.name}_${token.progress}"
            else -> null
        }
    }
}
