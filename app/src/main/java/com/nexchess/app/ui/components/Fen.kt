package com.nexchess.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nexchess.app.R
import com.nexchess.app.ui.theme.NotationStyle
import kotlinx.coroutines.delay

private const val COPIED_FEEDBACK_MILLIS = 2_000L

/** Shows the current FEN in a selectable field with copy and load actions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FenPanel(fen: String, onLoadClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    // Keyed on the FEN so a new position never claims to be on the clipboard.
    var copied by remember(fen) { mutableStateOf(false) }
    if (copied) {
        LaunchedEffect(fen) {
            delay(COPIED_FEEDBACK_MILLIS)
            copied = false
        }
    }

    Panel(title = stringResource(R.string.fen_title)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(fen, style = NotationStyle, modifier = Modifier.padding(12.dp).testTag("fen"))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("FEN", fen))
                    copied = true
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Crossfade(copied, label = "copy") { done ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(if (done) R.drawable.ic_check else R.drawable.ic_copy),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(if (done) R.string.fen_copied else R.string.fen_copy),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
            }
            if (onLoadClick != null) {
                TextButton(onClick = onLoadClick, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.fen_load))
                }
            }
        }
    }
}

/**
 * [onLoad] returns null on success, or a message explaining why the FEN was
 * rejected; the dialog stays open in that case.
 */
@Composable
fun FenDialog(onLoad: (String) -> String?, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fen_load)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    error = null
                },
                label = { Text(stringResource(R.string.fen_hint)) },
                textStyle = NotationStyle,
                isError = error != null,
                supportingText = error?.let { message -> { Text(message) } },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.testTag("fen-input"),
            )
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = {
                    error = onLoad(text)
                    if (error == null) onDismiss()
                },
            ) { Text(stringResource(R.string.fen_load_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
