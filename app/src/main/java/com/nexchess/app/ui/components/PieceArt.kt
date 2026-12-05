package com.nexchess.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
private fun bodyData(type: PieceType): String = when (type) {
    PieceType.PAWN ->
        "M16.9 18 A5.6 5.6 0 1 0 28.1 18 A5.6 5.6 0 1 0 16.9 18 Z M18.3 23 L26.7 23 C26.8 28.2 28.8 31.4 31.5 34 L13.5 34 C16.2 31.4 18.2 28.2 18.3 23 Z M11 41 C10.2 41 9.8 40.5 9.8 39.8 L9.8 38 C9.8 36.4 11 35.5 12.5 35.5 L32.5 35.5 C34 35.5 35.2 36.4 35.2 38 L35.2 39.8 C35.2 40.5 34.8 41 34 41 Z"
    PieceType.KNIGHT ->
        "M14 34 C14 28 17.5 25 22 21.5 C19 22.5 16.5 24 14.5 26.5 L9.5 23.5 C10.5 19 13.5 15.5 17.5 13 L18 7.5 L22.5 11 C31 11.5 35.5 19 34 34 Z M11 41 C10.2 41 9.8 40.5 9.8 39.8 L9.8 38 C9.8 36.4 11 35.5 12.5 35.5 L32.5 35.5 C34 35.5 35.2 36.4 35.2 38 L35.2 39.8 C35.2 40.5 34.8 41 34 41 Z"
    PieceType.BISHOP ->
        "M20.1 9 A2.4 2.4 0 1 0 24.9 9 A2.4 2.4 0 1 0 20.1 9 Z M22.5 11.5 C27 14.2 30.5 18 30.5 22 C30.5 25 29 27 27.3 28 L28 30.5 L32 34 L13 34 L17 30.5 L17.7 28 C16 27 14.5 25 14.5 22 C14.5 18 18 14.2 22.5 11.5 Z M11 41 C10.2 41 9.8 40.5 9.8 39.8 L9.8 38 C9.8 36.4 11 35.5 12.5 35.5 L32.5 35.5 C34 35.5 35.2 36.4 35.2 38 L35.2 39.8 C35.2 40.5 34.8 41 34 41 Z"
    PieceType.ROOK ->
        "M11.5 11 L16 11 L16 14.2 L20.2 14.2 L20.2 11 L24.8 11 L24.8 14.2 L29 14.2 L29 11 L33.5 11 L33.5 18.5 L30 21.5 L30.8 30.5 L33 34 L12 34 L14.2 30.5 L15 21.5 L11.5 18.5 Z M11 41 C10.2 41 9.8 40.5 9.8 39.8 L9.8 38 C9.8 36.4 11 35.5 12.5 35.5 L32.5 35.5 C34 35.5 35.2 36.4 35.2 38 L35.2 39.8 C35.2 40.5 34.8 41 34 41 Z"
    PieceType.QUEEN ->
        "M9 13.5 L15 23 L16 10 L20.5 22 L22.5 8 L24.5 22 L29 10 L30 23 L36 13.5 L32.5 29 L33 34 L12 34 L12.5 29 Z M6.9 12 A2.1 2.1 0 1 0 11.1 12 A2.1 2.1 0 1 0 6.9 12 Z M13.9 8.4 A2.1 2.1 0 1 0 18.1 8.4 A2.1 2.1 0 1 0 13.9 8.4 Z M20.4 6.4 A2.1 2.1 0 1 0 24.6 6.4 A2.1 2.1 0 1 0 20.4 6.4 Z M26.9 8.4 A2.1 2.1 0 1 0 31.1 8.4 A2.1 2.1 0 1 0 26.9 8.4 Z M33.9 12 A2.1 2.1 0 1 0 38.1 12 A2.1 2.1 0 1 0 33.9 12 Z M11 41 C10.2 41 9.8 40.5 9.8 39.8 L9.8 38 C9.8 36.4 11 35.5 12.5 35.5 L32.5 35.5 C34 35.5 35.2 36.4 35.2 38 L35.2 39.8 C35.2 40.5 34.8 41 34 41 Z"
    PieceType.KING ->
        "M20.8 3 L24.2 3 L24.2 6 L27.2 6 L27.2 9.4 L24.2 9.4 L24.2 13.5 L20.8 13.5 L20.8 9.4 L17.8 9.4 L17.8 6 L20.8 6 Z M22.5 13.5 C25 10.8 36 11.5 36 19.5 C36 24.5 32.5 27 31 29.5 L32.5 34 L12.5 34 L14 29.5 C12.5 27 9 24.5 9 19.5 C9 11.5 20 10.8 22.5 13.5 Z M11 41 C10.2 41 9.8 40.5 9.8 39.8 L9.8 38 C9.8 36.4 11 35.5 12.5 35.5 L32.5 35.5 C34 35.5 35.2 36.4 35.2 38 L35.2 39.8 C35.2 40.5 34.8 41 34 41 Z"
}

/** Interior lines that give each silhouette its character. */
private fun detailData(type: PieceType): String = when (type) {
    PieceType.PAWN ->
        "M17 31 L28 31"
    PieceType.KNIGHT ->
        "M18.6 16.2 A0.9 0.9 0 1 0 20.4 16.2 A0.9 0.9 0 1 0 18.6 16.2 Z M27 15.5 C30.5 19.5 31.5 25 31 31"
    PieceType.BISHOP ->
        "M22.5 17 L22.5 24 M19 20.5 L26 20.5"
    PieceType.ROOK ->
        "M15 21.5 L30 21.5 M14.2 30.5 L30.8 30.5"
    PieceType.QUEEN ->
        "M12.5 29 C18.5 27 26.5 27 32.5 29"
    PieceType.KING ->
        "M14 29.5 C19 27.5 26 27.5 31 29.5 M22.5 13.5 L22.5 24"
}

private val bodyPaths: Map<PieceType, Path> by lazy { parseAll(::bodyData) }
private val detailPaths: Map<PieceType, Path> by lazy { parseAll(::detailData) }

private fun parseAll(data: (PieceType) -> String): Map<PieceType, Path> =
    PieceType.entries.associateWith { PathParser().parsePathString(data(it)).toPath() }

private val blackDetail = Color(0xFFAEB9B0)

@Composable
fun PieceArt(piece: Piece, modifier: Modifier = Modifier) {
    val colors = LocalBoardColors.current
    val isWhite = piece.color == PieceColor.WHITE
    val fill = if (isWhite) colors.whitePiece else colors.blackPiece
    val outline = if (isWhite) colors.whitePieceOutline else colors.blackPieceOutline
    val detail = if (isWhite) colors.whitePieceOutline else blackDetail
    val body = bodyPaths.getValue(piece.type)
    val lines = detailPaths.getValue(piece.type)

    Canvas(modifier) {
        scale(size.minDimension / VIEWPORT, pivot = Offset.Zero) {
            drawPath(body, fill)
            drawPath(body, outline, style = Stroke(width = 1.3f, join = StrokeJoin.Round))
            drawPath(lines, detail, style = Stroke(width = 1.2f, cap = StrokeCap.Round))
        }
    }
}
