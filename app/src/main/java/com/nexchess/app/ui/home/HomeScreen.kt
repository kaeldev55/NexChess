package com.nexchess.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.ui.components.ChessBoard
import com.nexchess.app.ui.components.FenDialog
import com.nexchess.app.ui.components.LabelValueRow
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.ScreenColumn
import com.nexchess.app.ui.components.statusText

private val capabilities = listOf(
    R.string.capability_board to true,
    R.string.capability_fen to true,
    R.string.capability_engine to false,
    R.string.capability_screenshot to false,
    R.string.capability_floating to false,
)

@Composable
fun HomeRoute(onOpenBoard: () -> Unit) {
    val viewModel = containerViewModel { HomeViewModel(it.positionRepository) }
    val game by viewModel.game.collectAsStateWithLifecycle()
    var showFenDialog by rememberSaveable { mutableStateOf(false) }

    ScreenColumn(
        title = stringResource(R.string.app_name),
        subtitle = stringResource(R.string.home_tagline),
    ) {
        ChessBoard(position = game.position, showCoordinates = false)
        LabelValueRow(
            label = statusText(game),
            value = stringResource(R.string.move_number, game.position.fullmoveNumber),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onOpenBoard, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_open_board))
            }
            OutlinedButton(onClick = { showFenDialog = true }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_load_fen))
            }
        }
        Panel(title = stringResource(R.string.home_capabilities)) {
            capabilities.forEachIndexed { index, (name, ready) ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LabelValueRow(
                    label = stringResource(name),
                    value = stringResource(
                        if (ready) R.string.capability_ready else R.string.capability_planned,
                    ),
                )
            }
        }
    }

    if (showFenDialog) {
        FenDialog(
            onLoad = { fen -> viewModel.loadFen(fen).also { if (it == null) onOpenBoard() } },
            onDismiss = { showFenDialog = false },
        )
    }
}
