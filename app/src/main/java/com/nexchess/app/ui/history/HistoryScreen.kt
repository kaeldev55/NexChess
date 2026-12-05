package com.nexchess.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_history),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    stringResource(R.string.history_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.history_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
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
