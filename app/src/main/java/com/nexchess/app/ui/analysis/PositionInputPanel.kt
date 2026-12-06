package com.nexchess.app.ui.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.nexchess.app.R
import com.nexchess.app.ui.components.Panel

/** Typed positions only: nothing here reads other apps or the screen. */
@Composable
fun PositionInputPanel(
    currentFen: () -> String,
    onSubmit: (fen: String, analyse: Boolean) -> String?,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var loaded by rememberSaveable { mutableStateOf(false) }

    Panel(title = stringResource(R.string.position_title)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; error = null; loaded = false },
            label = { Text(stringResource(R.string.position_hint)) },
            isError = error != null,
            supportingText = {
                Text(error ?: if (loaded) stringResource(R.string.position_loaded) else stringResource(R.string.position_note))
            },
            modifier = Modifier.fillMaxWidth().testTag("fen-input"),
        )
        TextButton(onClick = { text = currentFen(); error = null; loaded = false }) {
            Text(stringResource(R.string.position_from_board))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { error = onSubmit(text, false); loaded = error == null },
                modifier = Modifier.weight(1f).testTag("fen-load"),
            ) { Text(stringResource(R.string.position_load)) }
            Button(
                onClick = { error = onSubmit(text, true); loaded = error == null },
                modifier = Modifier.weight(1f).testTag("fen-load-analyse"),
            ) { Text(stringResource(R.string.position_load_analyse)) }
        }
    }
}
