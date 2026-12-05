package com.nexchess.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import com.nexchess.app.ui.theme.LocalBoardColors
import com.nexchess.domain.chess.Piece
import com.nexchess.domain.chess.PieceColor
import com.nexchess.domain.chess.PieceType

private const val VIEWPORT = 45f

/** NexChess's own piece silhouettes, as SVG path data in a 45 x 45 viewport. */
private fun pathData(type: PieceType): String = when (type) {
    PieceType.PAWN ->
        "M22.5 8 C26 8 28.5 10.6 28.5 14 C28.5 16.2 27.5 18 25.8 19.1 L29 19.5 L29 22.5 L26 22.5 C26.3 28 28.5 31 32 34.5 L13 34.5 C16.500 31 18.7 28 19 22.5 L16 22.5 L16 19.5 L19.2 19.1 C17.5 18 16.5 16.2 16.5 14 C16.5 10.600 19 8 22.5 8 Z M10 41 L10 38 Q10 36 12 36 L33 36 Q35 36 35 38 L35 41 Z"
    PieceType.ROOK ->
        "M11 9 L15.5 9 L15.5 12.5 L20 12.5 L20 9 L25 9 L25 12.5 L29.5 12.5 L29.5 9 L34 9 L34 17 L30 20 L31 31 L34 34.5 L11 34.5 L14 31 L15 20 L11 17 Z M10 41 L10 38 Q10 36 12 36 L33 36 Q35 36 35 38 L35 41 Z"
    PieceType.KNIGHT ->
        "M13 34.5 C13 27 17 24.5 21 21.5 C18 22.5 15.5 24 13.500 26 L8.500 22.5 C10 18 13 15 16.5 12.5 L17 6.5 L22 10 C31 10.5 36 18 34.5 34.5 Z M10 41 L10 38 Q10 36 12 36 L33 36 Q35 36 35 38 L35 41 Z"
    PieceType.BISHOP ->
        "M22.5 4.5 C24.2 4.5 25.5 5.8 25.5 7.5 C25.5 8.4 25.1 9.2 24.5 9.7 C28.5 12.5 31 16.5 31 20.5 C31 23.5 29.5 26 27.5 27.5 L28.5 30.5 L33 34.5 L12 34.5 L16.500 30.5 L17.5 27.5 C15.5 26 14 23.500 14 20.5 C14 16.500 16.5 12.5 20.5 9.7 C19.9 9.2 19.5 8.4 19.5 7.5 C19.5 5.8 20.8 4.5 22.5 4.5 Z M10 41 L10 38 Q10 36 12 36 L33 36 Q35 36 35 38 L35 41 Z"
    PieceType.QUEEN ->
        "M7 11 L14 22 L16.5 8 L20.5 21 L22.5 5 L24.5 21 L28.5 8 L31 22 L38 11 L33 29 L34 34.5 L11 34.5 L12 29 Z M10 41 L10 38 Q10 36 12 36 L33 36 Q35 36 35 38 L35 41 Z"
    PieceType.KING ->
        "M20.5 3.5 L24.5 3.5 L24.5 6.5 L27.5 6.5 L27.5 10.5 L24.5 10.5 L24.5 14.5 C27 11.5 36.5 11.5 37 19.5 C37.3 24.500 33 27.5 31.5 30 L33 34.5 L12 34.5 L13.500 30 C12 27.5 7.7 24.500 8 19.5 C8.500 11.5 18 11.5 20.5 14.5 L20.5 10.5 L17.5 10.5 L17.5 6.5 L20.5 6.5 Z M10 41 L10 38 Q10 36 12 36 L33 36 Q35 36 35 38 L35 41 Z"
}

private val piecePaths: Map<PieceType, Path> by lazy {
    PieceType.entries.associateWith { PathParser().parsePathString(pathData(it)).toPath() }
}

@Composable
fun PieceArt(piece: Piece, modifier: Modifier = Modifier) {
    val colors = LocalBoardColors.current
    val isWhite = piece.color == PieceColor.WHITE
    val fill = if (isWhite) colors.whitePiece else colors.blackPiece
    val outline = if (isWhite) colors.whitePieceOutline else colors.blackPieceOutline
    val path = piecePaths.getValue(piece.type)

    Canvas(modifier) {
        scale(size.minDimension / VIEWPORT, pivot = Offset.Zero) {
            drawPath(path, fill)
            drawPath(path, outline, style = Stroke(width = 1.3f, join = StrokeJoin.Round))
        }
    }
}
