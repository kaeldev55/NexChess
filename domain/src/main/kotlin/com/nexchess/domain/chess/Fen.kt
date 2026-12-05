package com.nexchess.domain.chess

/** Parsing and serialisation of Forsyth-Edwards Notation. */
object Fen {

    /** Parses [fen] and rejects positions that cannot occur on a legal board. */
    fun parse(fen: String): Result<Position> = runCatching {
        val fields = fen.trim().split(Regex("\\s+"))
        require(fields.size in 4..6) { "A FEN needs 4 to 6 space-separated fields" }

        val board = parsePlacement(fields[0])
        val side = when (fields[1]) {
            "w" -> PieceColor.WHITE
            "b" -> PieceColor.BLACK
            else -> throw IllegalArgumentException("Side to move must be 'w' or 'b'")
        }

        val position = Position(
            board = board,
            sideToMove = side,
            castlingRights = parseCastling(fields[2], board),
            enPassantTarget = parseEnPassant(fields[3], board, side),
            halfmoveClock = parseCounter(fields.getOrNull(4), default = 0, minimum = 0),
            fullmoveNumber = parseCounter(fields.getOrNull(5), default = 1, minimum = 1),
        )
        require(!ChessRules.isInCheck(position, side.opposite)) {
            "The side that is not to move cannot be in check"
        }
        position
    }

    fun format(position: Position): String {
        val placement = (7 downTo 0).joinToString("/") { rank ->
            buildString {
                var empty = 0
                for (file in 0..7) {
                    val piece = position[Square.at(file, rank)]
                    if (piece == null) {
                        empty++
                    } else {
                        if (empty > 0) append(empty)
                        empty = 0
                        append(piece.symbol)
                    }
                }
                if (empty > 0) append(empty)
            }
        }
        val side = if (position.sideToMove == PieceColor.WHITE) "w" else "b"
        val rights = position.castlingRights
        val castling = buildString {
            if (rights.whiteKingSide) append('K')
            if (rights.whiteQueenSide) append('Q')
            if (rights.blackKingSide) append('k')
            if (rights.blackQueenSide) append('q')
        }.ifEmpty { "-" }
        val enPassant = position.enPassantTarget?.name ?: "-"
        return "$placement $side $castling $enPassant " +
            "${position.halfmoveClock} ${position.fullmoveNumber}"
    }

    private fun parsePlacement(placement: String): List<Piece?> {
        val ranks = placement.split('/')
        require(ranks.size == 8) { "Piece placement needs 8 ranks" }
        val board = arrayOfNulls<Piece>(64)
        ranks.forEachIndexed { row, text ->
            val rank = 7 - row
            var file = 0
            for (char in text) {
                if (char in '1'..'8') {
                    file += char - '0'
                } else {
                    val type = requireNotNull(PieceType.fromLetter(char)) { "Unknown piece '$char'" }
                    require(file < 8) { "Rank ${rank + 1} has too many squares" }
                    val color = if (char.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                    require(type != PieceType.PAWN || rank in 1..6) {
                        "Pawns cannot stand on the first or last rank"
                    }
                    board[Square.at(file, rank).index] = Piece(color, type)
                    file++
                }
            }
            require(file == 8) { "Rank ${rank + 1} does not add up to 8 squares" }
        }
        for (color in PieceColor.entries) {
            require(board.count { it == Piece(color, PieceType.KING) } == 1) {
                "Each side needs exactly one king"
            }
        }
        return board.toList()
    }

    /** Rights that contradict the piece placement are dropped. */
    private fun parseCastling(field: String, board: List<Piece?>): CastlingRights {
        require(field == "-" || field.all { it in "KQkq" }) { "Invalid castling field" }
        fun allowed(flag: Char, color: PieceColor, rookFile: Int): Boolean {
            val rank = if (color == PieceColor.WHITE) 0 else 7
            return flag in field &&
                board[Square.at(4, rank).index] == Piece(color, PieceType.KING) &&
                board[Square.at(rookFile, rank).index] == Piece(color, PieceType.ROOK)
        }
        return CastlingRights(
            whiteKingSide = allowed('K', PieceColor.WHITE, 7),
            whiteQueenSide = allowed('Q', PieceColor.WHITE, 0),
            blackKingSide = allowed('k', PieceColor.BLACK, 7),
            blackQueenSide = allowed('q', PieceColor.BLACK, 0),
        )
    }

    private fun parseEnPassant(field: String, board: List<Piece?>, side: PieceColor): Square? {
        if (field == "-") return null
        val target = requireNotNull(Square.parse(field)) { "Invalid en passant square" }
        val expectedRank = if (side == PieceColor.WHITE) 5 else 2
        val forward = if (side == PieceColor.WHITE) 1 else -1
        val pawnSquare = target.offset(0, -forward)
        require(
            target.rank == expectedRank &&
                board[target.index] == null &&
                pawnSquare != null &&
                board[pawnSquare.index] == Piece(side.opposite, PieceType.PAWN),
        ) { "En passant square does not match the position" }
        return target
    }

    private fun parseCounter(field: String?, default: Int, minimum: Int): Int {
        if (field == null) return default
        val value = field.toIntOrNull()
        require(value != null && value >= minimum) { "Invalid move counter '$field'" }
        return value
    }
}
