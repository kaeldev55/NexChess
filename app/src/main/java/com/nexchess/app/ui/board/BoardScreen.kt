package com.nexchess.app.ui.board

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.ui.components.ChessBoard
import com.nexchess.app.ui.components.FenDialog
import com.nexchess.app.ui.components.FenPanel
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.PieceArt
import com.nexchess.app.ui.components.ScreenColumn
import com.nexchess.app.ui.components.labelRes
import com.nexchess.app.ui.components.statusText
import com.nexchess.app.ui.theme.NotationStyle
import com.nexchess.domain.chess.Fen
import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.Piece
import com.nexchess.domain.chess.PieceColor
import com.nexchess.domain.chess.PieceType

@Composable
fun BoardRoute() {
    val viewModel = containerViewModel {
        BoardViewModel(it.positionRepository, it.settingsRepository)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showFenDialog by rememberSaveable { mutableStateOf(false) }
    val game = state.game

    ScreenColumn(title = stringResource(R.string.nav_board), subtitle = statusText(game)) {
        ChessBoard(
            position = game.position,
            flipped = state.flipped,
            showCoordinates = state.settings.showCoordinates,
            selected = state.selected,
            targets = if (state.settings.showLegalMoves) state.targets else emptySet(),
            highlighted = game.lastMove?.let { setOf(it.from, it.to) }.orEmpty(),
            checked = state.checkedSquare,
            onSquareClick = viewModel::onSquareClick,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = viewModel::undo,
                enabled = game.moves.isNotEmpty(),
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.board_undo)) }
            OutlinedButton(onClick = viewModel::flip, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.board_flip))
            }
            OutlinedButton(onClick = viewModel::reset, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.board_reset))
            }
        }
        Panel(title = stringResource(R.string.board_moves)) {
            Text(
                text = if (game.moves.isEmpty()) {
                    stringResource(R.string.board_no_moves)
                } else {
                    moveText(game)
                },
                style = NotationStyle,
                modifier = Modifier.testTag("move-list"),
            )
        }
        FenPanel(fen = Fen.format(game.position), onLoadClick = { showFenDialog = true })
    }

    if (state.promotionChoices.isNotEmpty()) {
        PromotionDialog(
            color = game.position.sideToMove,
            state = state,
            onChoose = viewModel::onPromotionChosen,
            onDismiss = viewModel::clearSelection,
        )
    }
    if (showFenDialog) {
        FenDialog(onLoad = viewModel::loadFen, onDismiss = { showFenDialog = false })
    }
}

/** Numbered move list such as "1. e4 e5 2. Nf3", honouring a Black-to-move start. */
internal fun moveText(game: Game): String = buildString {
    game.moves.forEachIndexed { index, played ->
        val before = played.positionBefore
        if (before.sideToMove == PieceColor.WHITE) {
            append(before.fullmoveNumber).append(". ")
        } else if (index == 0) {
            append(before.fullmoveNumber).append("... ")
        }
        append(played.san).append(' ')
    }
}.trim()

@Composable
private fun PromotionDialog(
    color: PieceColor,
    state: BoardUiState,
    onChoose: (PieceType) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.board_promote)) },
        text = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                state.promotionChoices.mapNotNull { it.promotion }.forEach { type ->
                    val label = stringResource(type.labelRes)
                    PieceArt(
                        piece = Piece(color, type),
                        modifier = Modifier
                            .size(56.dp)
                            .clickable { onChoose(type) }
                            .semantics { contentDescription = label },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
