package com.nexchess.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nexchess.app.R
import com.nexchess.app.ui.theme.LocalBoardColors
import com.nexchess.domain.analysis.BoardArrow
import com.nexchess.domain.analysis.BoardGeometry
import com.nexchess.domain.chess.Piece
import com.nexchess.domain.chess.PieceMotions
import com.nexchess.domain.chess.Position
import com.nexchess.domain.chess.Square

private const val MOVE_MILLIS = 200

/** Remembers the last position shown, to know what to animate from. */
private class ShownPosition(var position: Position)

/**
 * Renders a position, sliding pieces when it changes by one move. Passing a null
 * [onSquareClick] makes the board read-only. The board is always laid out left
 * to right, whatever the locale.
 */
@Composable
fun ChessBoard(
    position: Position,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    showCoordinates: Boolean = true,
    selected: Square? = null,
    targets: Set<Square> = emptySet(),
    highlighted: Set<Square> = emptySet(),
    checked: Square? = null,
    arrows: List<BoardArrow> = emptyList(),
    onSquareClick: ((Square) -> Unit)? = null,
) {
    val ranks = if (flipped) 0..7 else 7 downTo 0
    val files = if (flipped) 7 downTo 0 else 0..7

    val shown = remember { ShownPosition(position) }
    val motions = remember(position) {
        PieceMotions.between(shown.position.board, position.board)
            .also { shown.position = position }
    }
    val progress = remember(position) { Animatable(if (motions.isEmpty()) 1f else 0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(MOVE_MILLIS, easing = FastOutSlowInEasing))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .testTag("chess-board")
                .clip(MaterialTheme.shapes.small)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
        ) {
            val cell = maxWidth / 8

            Column(Modifier.fillMaxSize()) {
                for (rank in ranks) {
                    Row(Modifier.weight(1f)) {
                        for (file in files) {
                            val square = Square.at(file, rank)
                            BoardSquare(
                                square = square,
                                piece = position[square],
                                cell = cell,
                                rankLabel = showCoordinates && file == files.first,
                                fileLabel = showCoordinates && rank == ranks.last,
                                isSelected = square == selected,
                                isTarget = square in targets,
                                isHighlighted = square in highlighted,
                                isChecked = square == checked,
                                onClick = onSquareClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }

            // Pieces live above the squares so they can slide across them. They take
            // no input, so taps reach the square underneath.
            fun column(square: Square) = BoardGeometry.column(square, flipped)
            fun row(square: Square) = BoardGeometry.row(square, flipped)

            for (square in Square.all) {
                val piece = position[square] ?: continue
                val origin = motions[square]
                key(square.index) {
                    PieceArt(
                        piece = piece,
                        modifier = Modifier
                            .zIndex(if (origin != null) 1f else 0f)
                            .offset(x = cell * column(square), y = cell * row(square))
                            .size(cell)
                            .graphicsLayer {
                                if (origin != null) {
                                    val remaining = 1f - progress.value
                                    translationX = (column(origin) - column(square)) * size.width * remaining
                                    translationY = (row(origin) - row(square)) * size.height * remaining
                                }
                            },
                    )
                }
            }

            if (arrows.isNotEmpty()) {
                // No input handling, so taps still reach the squares.
                BoardArrows(arrows, flipped, Modifier.fillMaxSize().zIndex(2f))
            }
        }
    }
}

@Composable
private fun BoardSquare(
    square: Square,
    piece: Piece?,
    cell: Dp,
    rankLabel: Boolean,
    fileLabel: Boolean,
    isSelected: Boolean,
    isTarget: Boolean,
    isHighlighted: Boolean,
    isChecked: Boolean,
    onClick: ((Square) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBoardColors.current
    val isDark = (square.file + square.rank) % 2 == 0
    val labelColor = if (isDark) colors.lightSquare else colors.darkSquare
    // Coordinates scale with the board, not the font setting, so they stay in their corner.
    val labelSize = with(LocalDensity.current) { (cell * 0.22f).coerceIn(9.dp, 13.dp).toSp() }
    val description = if (piece == null) {
        stringResource(R.string.square_empty, square.name)
    } else {
        stringResource(
            R.string.square_occupied,
            square.name,
            stringResource(piece.color.labelRes),
            stringResource(piece.type.labelRes),
        )
    }
    val legalMove = stringResource(R.string.square_legal_move)

    Box(
        modifier
            .background(if (isDark) colors.darkSquare else colors.lightSquare)
            .then(if (onClick != null) Modifier.clickable { onClick(square) } else Modifier)
            .testTag("square-${square.name}")
            .semantics {
                contentDescription = description
                if (isSelected) selected = true
                if (isTarget) stateDescription = legalMove
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isHighlighted) Box(Modifier.fillMaxSize().background(colors.lastMove))
        if (isSelected) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.selected)
                    .border(2.dp, colors.selectedOutline),
            )
        }
        if (isChecked) Box(Modifier.fillMaxSize().background(colors.check, CircleShape))

        if (isTarget) {
            if (piece == null) {
                Box(Modifier.fillMaxSize(0.3f).background(colors.moveHint, CircleShape))
            } else {
                Box(Modifier.fillMaxSize().border(3.dp, colors.moveHint, CircleShape))
            }
        }

        if (rankLabel) {
            Text(
                text = "${square.rank + 1}",
                color = labelColor,
                fontSize = labelSize,
                lineHeight = labelSize,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp),
            )
        }
        if (fileLabel) {
            Text(
                text = "${'a' + square.file}",
                color = labelColor,
                fontSize = labelSize,
                lineHeight = labelSize,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 1.dp),
            )
        }
    }
}
