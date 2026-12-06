package com.nexchess.domain.overlay

/** Sizes, in dp, of the floating window for the current screen. */
data class FloatingLayoutSpec(
    val windowWidthDp: Int,
    /** Side of the square board; zero when collapsed. */
    val boardDp: Int,
    /** Landscape: the board sits beside the information instead of above it. */
    val sideBySide: Boolean,
)

object FloatingLayout {
    const val COMPACT_WIDTH_DP = 264
    private const val MARGIN_DP = 16
    private const val PADDING_DP = 12
    private const val PORTRAIT_MAX_WIDTH_DP = 360
    private const val INFO_WIDTH_DP = 220
    private const val CHROME_HEIGHT_DP = 52 + 2 * PADDING_DP
    private const val PORTRAIT_INFO_HEIGHT_DP = 260
    private const val MIN_BOARD_DP = 120
    private const val MAX_BOARD_DP = 260

    /** [usableWidthDp] and [usableHeightDp] are the screen minus system bars and cutouts. */
    fun compute(expanded: Boolean, usableWidthDp: Int, usableHeightDp: Int): FloatingLayoutSpec {
        val room = (usableWidthDp - MARGIN_DP).coerceAtLeast(MIN_BOARD_DP)
        if (!expanded) {
            return FloatingLayoutSpec(minOf(COMPACT_WIDTH_DP, room), boardDp = 0, sideBySide = false)
        }
        val landscape = usableWidthDp > usableHeightDp
        return if (landscape) {
            val byHeight = usableHeightDp - MARGIN_DP - CHROME_HEIGHT_DP
            val byWidth = room - INFO_WIDTH_DP - 3 * PADDING_DP
            val board = minOf(byHeight, byWidth, MAX_BOARD_DP).coerceAtLeast(MIN_BOARD_DP)
            FloatingLayoutSpec(
                windowWidthDp = minOf(board + INFO_WIDTH_DP + 3 * PADDING_DP, room),
                boardDp = board,
                sideBySide = true,
            )
        } else {
            val width = minOf(PORTRAIT_MAX_WIDTH_DP, room)
            val board = minOf(width - 2 * PADDING_DP, usableHeightDp - PORTRAIT_INFO_HEIGHT_DP)
                .coerceAtLeast(MIN_BOARD_DP)
                .coerceAtMost(width - 2 * PADDING_DP)
            FloatingLayoutSpec(width, board, sideBySide = false)
        }
    }
}
