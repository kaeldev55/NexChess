package com.nexchess.domain.engine

import com.nexchess.domain.chess.Move

/** Engine score from the point of view of the side to move, as UCI reports it. */
sealed interface Score {
    data class Centipawns(val value: Int) : Score

    /** Mate in [moves] full moves; zero or negative when the side to move is being mated. */
    data class Mate(val moves: Int) : Score
}

/** One line of a Multi-PV search. [multiPv] is 1 for the best line. */
data class PrincipalVariation(
    val multiPv: Int,
    val depth: Int,
    val score: Score,
    val moves: List<Move>,
    val nodes: Long? = null,
    val nodesPerSecond: Long? = null,
)

/**
 * A position to search. [fen] is where the game started and [moves] are the
 * moves played since, so the engine can see repetitions.
 */
data class AnalysisRequest(
    val fen: String,
    val moves: List<Move> = emptyList(),
    val multiPv: Int = 1,
    val maxDepth: Int? = null,
    val moveTimeMillis: Long? = null,
) {
    init {
        require(multiPv >= 1) { "multiPv must be at least 1" }
        require(maxDepth == null || maxDepth >= 1) { "maxDepth must be at least 1" }
        require(moveTimeMillis == null || moveTimeMillis >= 1) { "moveTimeMillis must be positive" }
    }
}

sealed interface AnalysisEvent {
    data class Line(val variation: PrincipalVariation) : AnalysisEvent

    data class Finished(val bestMove: Move?) : AnalysisEvent
}
