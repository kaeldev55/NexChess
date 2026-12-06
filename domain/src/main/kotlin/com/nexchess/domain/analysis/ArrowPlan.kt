package com.nexchess.domain.analysis

import com.nexchess.domain.chess.Move

/** A recommended move. The [best] one is drawn green and bold, the others yellow. */
data class BoardArrow(val move: Move, val best: Boolean)

/**
 * The arrows to draw for [state]: the best move first in priority, then one
 * yellow arrow per distinct first move of the other lines.
 *
 * Nothing is drawn unless analysis is on and there is a result for the position
 * [state] describes, so pausing or loading a new position clears them at once.
 */
fun analysisArrows(state: AnalysisState, includeAlternatives: Boolean = true): List<BoardArrow> {
    if (!state.enabled) return emptyList()
    val best = state.bestMove ?: return emptyList()
    val alternatives = if (includeAlternatives) {
        state.lines.map { it.firstMove }
            .filter { it.from != best.from || it.to != best.to }
            .distinctBy { it.from to it.to }
            .map { BoardArrow(it, best = false) }
    } else {
        emptyList()
    }
    // Alternatives first so the best arrow is drawn on top.
    return alternatives + BoardArrow(best, best = true)
}
