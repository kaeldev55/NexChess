package com.nexchess.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.annotation.StringRes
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.ui.components.BoardPage
import com.nexchess.app.ui.components.ChessBoard
import com.nexchess.app.ui.components.Dot
import com.nexchess.app.ui.components.FenDialog
import com.nexchess.app.ui.components.InfoRow
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.StatusChip
import com.nexchess.app.ui.components.statusText

private data class Capability(
    @StringRes val name: Int,
    @StringRes val detail: Int,
    val ready: Boolean,
)

private val capabilities = listOf(
    Capability(R.string.capability_board, R.string.capability_board_detail, ready = true),
    Capability(R.string.capability_fen, R.string.capability_fen_detail, ready = true),
    Capability(R.string.capability_engine, R.string.capability_engine_detail, ready = false),
    Capability(R.string.capability_screenshot, R.string.capability_screenshot_detail, ready = false),
    Capability(R.string.capability_floating, R.string.capability_floating_detail, ready = false),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeRoute(onOpenBoard: () -> Unit) {
    val viewModel = containerViewModel { HomeViewModel(it.positionRepository) }
    val game by viewModel.game.collectAsStateWithLifecycle()
    var showFenDialog by rememberSaveable { mutableStateOf(false) }

    BoardPage(
        title = stringResource(R.string.app_name),
        subtitle = stringResource(R.string.home_tagline),
        board = { ChessBoard(position = game.position, modifier = it, showCoordinates = false) },
        boardHeightFraction = 0.58f,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Dot(active = !game.status.isOver)
            Text(
                statusText(game),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.move_number, game.position.fullmoveNumber),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onOpenBoard,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f).widthIn(min = 132.dp).heightIn(min = 52.dp),
            ) {
                Text(stringResource(R.string.home_open_board))
            }
            OutlinedButton(
                onClick = { showFenDialog = true },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f).widthIn(min = 132.dp).heightIn(min = 52.dp),
            ) {
                Text(stringResource(R.string.home_load_fen))
            }
        }
        CapabilityPanel(R.string.home_available, capabilities.filter { it.ready })
        CapabilityPanel(R.string.home_planned, capabilities.filterNot { it.ready })
    }

    if (showFenDialog) {
        FenDialog(
            onLoad = { fen -> viewModel.loadFen(fen).also { if (it == null) onOpenBoard() } },
            onDismiss = { showFenDialog = false },
        )
    }
}

@Composable
private fun CapabilityPanel(@StringRes title: Int, items: List<Capability>) {
    Panel(title = stringResource(title), modifier = Modifier.fillMaxWidth()) {
        items.forEachIndexed { index, capability ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            InfoRow(
                label = stringResource(capability.name),
                supporting = stringResource(capability.detail),
            ) {
                StatusChip(
                    text = stringResource(
                        if (capability.ready) {
                            R.string.capability_ready
                        } else {
                            R.string.capability_planned
                        },
                    ),
                    active = capability.ready,
                )
            }
        }
    }
}
