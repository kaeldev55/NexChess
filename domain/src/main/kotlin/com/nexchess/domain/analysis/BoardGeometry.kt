package com.nexchess.domain.analysis

import com.nexchess.domain.chess.Square

/**
 * Maps squares to board cells. Cell (0, 0) is the top-left one: a8 for White at
 * the bottom, h1 when the board is [flipped] for Black.
 */
object BoardGeometry {
    fun column(square: Square, flipped: Boolean): Int = if (flipped) 7 - square.file else square.file

    fun row(square: Square, flipped: Boolean): Int = if (flipped) square.rank else 7 - square.rank

    /** Centre of [square] on a board [boardSize] wide, in the same unit. */
    fun centre(square: Square, flipped: Boolean, boardSize: Float): Pair<Float, Float> {
        val cell = boardSize / 8
        return (column(square, flipped) + 0.5f) * cell to (row(square, flipped) + 0.5f) * cell
    }

    /** The square under a point, or null outside the board. Inverse of [centre]. */
    fun squareAt(x: Float, y: Float, flipped: Boolean, boardSize: Float): Square? {
        if (x < 0f || y < 0f || x >= boardSize || y >= boardSize) return null
        val column = (x / (boardSize / 8)).toInt()
        val row = (y / (boardSize / 8)).toInt()
        return Square.at(if (flipped) 7 - column else column, if (flipped) row else 7 - row)
    }
}
