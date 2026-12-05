package com.nexchess.domain.engine

import com.nexchess.domain.chess.Move

/** Engine score from the point of view of the side to move, as UCI reports it. */
sealed interface Score {
    data class Centipawns(val value: Int) : Score

    /** Mate in [moves] full moves; negative when the side to move is being mated. */
    data class Mate(val moves: Int) : Score
}

/** One line of a Multi-PV search. [multiPv] is 1 for the best line. */
data class PrincipalVariation(
    val multiPv: Int,
    val depth: Int,
    val score: Score,
    val moves: List<Move>,
)

data class AnalysisRequest(
    val fen: String,
    val multiPv: Int = 1,
    val maxDepth: Int? = null,
    val moveTimeMillis: Long? = null,
) {
    init {
        require(multiPv >= 1) { "multiPv must be at least 1" }
    }
}

sealed interface AnalysisEvent {
    data class Line(val variation: PrincipalVariation) : AnalysisEvent

    data class Finished(val bestMove: Move?) : AnalysisEvent
}
