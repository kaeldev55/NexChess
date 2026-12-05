package com.nexchess.app.ui.history

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.ScreenColumn
import com.nexchess.app.ui.theme.NotationStyle

@Composable
fun HistoryRoute() {
    val viewModel = containerViewModel { HistoryViewModel(it.historyRepository) }
    val entries by viewModel.entries.collectAsStateWithLifecycle()

    ScreenColumn(title = stringResource(R.string.nav_history)) {
        if (entries.isEmpty()) {
            Panel {
                Text(
                    stringResource(R.string.history_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.history_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            entries.forEach { entry ->
                Panel {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                    Text(entry.fen, style = NotationStyle)
                }
            }
        }
    }
}
