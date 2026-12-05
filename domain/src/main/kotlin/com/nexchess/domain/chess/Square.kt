package com.nexchess.domain.chess

/** A board square. [index] runs from a1 = 0 to h8 = 63, rank by rank. */
@JvmInline
value class Square(val index: Int) {
    val file: Int get() = index % 8
    val rank: Int get() = index / 8
    val name: String get() = "${'a' + file}${'1' + rank}"

    /** The square shifted by the given deltas, or null when that leaves the board. */
    fun offset(fileDelta: Int, rankDelta: Int): Square? =
        atOrNull(file + fileDelta, rank + rankDelta)

    override fun toString(): String = name

    companion object {
        val all: List<Square> = List(64) { Square(it) }

        fun at(file: Int, rank: Int): Square = Square(rank * 8 + file)

        fun atOrNull(file: Int, rank: Int): Square? =
            if (file in 0..7 && rank in 0..7) at(file, rank) else null

        fun parse(name: String): Square? =
            if (name.length == 2) atOrNull(name[0] - 'a', name[1] - '1') else null
    }
}
