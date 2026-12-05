package com.nexchess.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nexchess.app.R
import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.GameStatus
import com.nexchess.domain.chess.PieceColor
import com.nexchess.domain.chess.PieceType

@get:StringRes
val PieceColor.labelRes: Int
    get() = if (this == PieceColor.WHITE) R.string.side_white else R.string.side_black

@get:StringRes
val PieceType.labelRes: Int
    get() = when (this) {
        PieceType.PAWN -> R.string.piece_pawn
        PieceType.KNIGHT -> R.string.piece_knight
        PieceType.BISHOP -> R.string.piece_bishop
        PieceType.ROOK -> R.string.piece_rook
        PieceType.QUEEN -> R.string.piece_queen
        PieceType.KING -> R.string.piece_king
    }

@Composable
fun statusText(game: Game): String {
    val side = game.position.sideToMove
    val mover = stringResource(side.labelRes)
    return when (game.status) {
        GameStatus.ONGOING -> stringResource(R.string.status_to_move, mover)
        GameStatus.CHECK -> stringResource(R.string.status_check, mover)
        GameStatus.CHECKMATE ->
            stringResource(R.string.status_checkmate, stringResource(side.opposite.labelRes))
        GameStatus.STALEMATE -> stringResource(R.string.status_stalemate)
        GameStatus.DRAW_FIFTY_MOVES -> stringResource(R.string.status_fifty)
        GameStatus.DRAW_REPETITION -> stringResource(R.string.status_repetition)
        GameStatus.DRAW_INSUFFICIENT_MATERIAL -> stringResource(R.string.status_material)
    }
}
