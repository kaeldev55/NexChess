package com.nexchess.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nexchess.app.R
import com.nexchess.app.ui.theme.NotationStyle

/** Shows the current FEN with a copy action. */
@Composable
fun FenPanel(fen: String, onLoadClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    Panel(title = stringResource(R.string.fen_title)) {
        Text(fen, style = NotationStyle)
        Row {
            TextButton(
                onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("FEN", fen))
                },
            ) { Text(stringResource(R.string.fen_copy)) }
            if (onLoadClick != null) {
                TextButton(onClick = onLoadClick) { Text(stringResource(R.string.fen_load)) }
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
