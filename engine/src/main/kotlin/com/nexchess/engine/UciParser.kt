package com.nexchess.engine

import com.nexchess.domain.engine.Score

/** A line of engine output, reduced to what the client needs. */
sealed interface UciMessage {
    data class Name(val name: String) : UciMessage

    data object UciOk : UciMessage

    data object ReadyOk : UciMessage

    data class Info(
        val depth: Int?,
        val multiPv: Int,
        val score: Score?,
        /** True for `lowerbound`/`upperbound` scores, which are not final. */
        val isBound: Boolean,
        val nodes: Long?,
        val nodesPerSecond: Long?,
        val pv: List<String>,
    ) : UciMessage

    /** [move] is null when the engine reports `(none)`: there is no legal move. */
    data class BestMove(val move: String?) : UciMessage

    data class Error(val text: String) : UciMessage

    data object Other : UciMessage
}

object UciParser {
    private val whitespace = Regex("\\s+")

    fun parse(line: String): UciMessage {
        val tokens = line.trim().split(whitespace)
        return when (tokens.firstOrNull()) {
            "uciok" -> UciMessage.UciOk
            "readyok" -> UciMessage.ReadyOk
            "id" -> if (tokens.getOrNull(1) == "name") {
                UciMessage.Name(tokens.drop(2).joinToString(" "))
            } else {
                UciMessage.Other
            }
            "bestmove" -> {
                val move = tokens.getOrNull(1)
                UciMessage.BestMove(move?.takeUnless { it == "(none)" || it == "0000" })
            }
            "info" -> parseInfo(tokens)
            else -> UciMessage.Other
        }
    }

    private fun parseInfo(tokens: List<String>): UciMessage {
        if (tokens.getOrNull(1) == "string") {
            val text = tokens.drop(2).joinToString(" ")
            return if (text.startsWith("ERROR") || text.startsWith("CRITICAL ERROR")) {
                UciMessage.Error(text)
            } else {
                UciMessage.Other
            }
        }

        var depth: Int? = null
        var multiPv = 1
        var score: Score? = null
        var isBound = false
        var nodes: Long? = null
        var nps: Long? = null
        var pv = emptyList<String>()

        var i = 1
        while (i < tokens.size) {
            val value = tokens.getOrNull(i + 1)
            when (tokens[i]) {
                "depth" -> depth = value?.toIntOrNull().also { i++ }
                "multipv" -> multiPv = (value?.toIntOrNull() ?: 1).also { i++ }
                "nodes" -> nodes = value?.toLongOrNull().also { i++ }
                "nps" -> nps = value?.toLongOrNull().also { i++ }
                "score" -> {
                    val number = tokens.getOrNull(i + 2)?.toIntOrNull()
                    if (number != null) {
                        score = when (value) {
                            "cp" -> Score.Centipawns(number)
                            "mate" -> Score.Mate(number)
                            else -> null
                        }
                    }
                    i += 2
                }
                "lowerbound", "upperbound" -> isBound = true
                // The principal variation is always the rest of the line.
                "pv" -> {
                    pv = tokens.drop(i + 1)
                    i = tokens.size
                }
            }
            i++
        }
        return UciMessage.Info(depth, multiPv, score, isBound, nodes, nps, pv)
    }
}
