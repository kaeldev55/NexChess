package com.nexchess.app.ui.components

import com.nexchess.domain.analysis.AnalysisState

/** One arrow per distinct first move: the best move, then the other lines. */
fun analysisArrows(analysis: AnalysisState): List<BoardArrow> {
    val best = analysis.bestMove ?: return emptyList()
    val others = analysis.lines.map { it.firstMove }
        .filter { it.from != best.from || it.to != best.to }
        .distinctBy { it.from to it.to }
    return others.map { BoardArrow(it, best = false) } + BoardArrow(best, best = true)
}
