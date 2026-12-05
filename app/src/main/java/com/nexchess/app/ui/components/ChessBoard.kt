package com.nexchess.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexchess.app.R
import com.nexchess.app.ui.theme.LocalBoardColors
import com.nexchess.domain.chess.Piece
import com.nexchess.domain.chess.Position
import com.nexchess.domain.chess.Square

/**
 * Renders a position. Passing a null [onSquareClick] makes the board read-only.
 * The board is always laid out left to right, whatever the locale.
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
    onSquareClick: ((Square) -> Unit)? = null,
) {
    val ranks = if (flipped) 0..7 else 7 downTo 0
    val files = if (flipped) 7 downTo 0 else 0..7

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.small)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
        ) {
            for (rank in ranks) {
                Row(Modifier.weight(1f)) {
                    for (file in files) {
                        val square = Square.at(file, rank)
                        BoardSquare(
                            square = square,
                            piece = position[square],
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
    }
}

@Composable
private fun BoardSquare(
    square: Square,
    piece: Piece?,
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

    Box(
        modifier
            .background(if (isDark) colors.darkSquare else colors.lightSquare)
            .then(if (onClick != null) Modifier.clickable { onClick(square) } else Modifier)
            .testTag("square-${square.name}")
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (isHighlighted) Box(Modifier.fillMaxSize().background(colors.lastMove))
        if (isSelected) Box(Modifier.fillMaxSize().background(colors.selected))
        if (isChecked) Box(Modifier.fillMaxSize().background(colors.check, CircleShape))

        if (rankLabel) {
            Text(
                text = "${square.rank + 1}",
                color = labelColor,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp),
            )
        }
        if (fileLabel) {
            Text(
                text = "${'a' + square.file}",
                color = labelColor,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 1.dp),
            )
        }

        if (piece != null) PieceArt(piece, Modifier.fillMaxSize())

        if (isTarget) {
            if (piece == null) {
                Box(Modifier.fillMaxSize(0.3f).background(colors.moveHint, CircleShape))
            } else {
                Box(Modifier.fillMaxSize().border(3.dp, colors.moveHint, CircleShape))
            }
        }
    }
}
