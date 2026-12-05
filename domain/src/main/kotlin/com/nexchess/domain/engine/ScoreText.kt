package com.nexchess.domain.engine

import com.nexchess.domain.chess.PieceColor
import java.util.Locale
import kotlin.math.abs

/**
 * Formats scores from White's point of view, the usual convention on screen:
 * positive favours White whoever is to move.
 */
object ScoreText {
    fun format(score: Score, sideToMove: PieceColor): String {
        val sign = if (sideToMove == PieceColor.WHITE) 1 else -1
        return when (score) {
            is Score.Centipawns -> {
                val value = score.value * sign
                if (value == 0) "0.00" else String.format(Locale.US, "%+.2f", value / 100.0)
            }
            is Score.Mate -> when {
                // Mate in zero means the side to move is already checkmated.
                score.moves == 0 -> "#"
                score.moves * sign > 0 -> "M${abs(score.moves)}"
                else -> "-M${abs(score.moves)}"
            }
        }
    }
}
