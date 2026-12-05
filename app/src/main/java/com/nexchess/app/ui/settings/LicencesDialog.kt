package com.nexchess.app.ui.settings

import android.content.res.AssetManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nexchess.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val licenceFiles = listOf(
    "GPL-3.0.txt",
    "Stockfish-AUTHORS.txt",
    "Manrope-OFL.txt",
    "JetBrainsMono-OFL.txt",
)

private fun AssetManager.paragraphs(name: String): List<String> = runCatching {
    open("licenses/$name").bufferedReader().use { it.readText() }.split("\n\n")
}.getOrDefault(emptyList())

/** The notices and licence texts the bundled components require. */
@Composable
fun LicencesDialog(onDismiss: () -> Unit) {
    val assets = LocalContext.current.assets
    val texts by produceState(emptyList<String>(), assets) {
        value = withContext(Dispatchers.IO) {
            licenceFiles.flatMap { listOf(it) + assets.paragraphs(it) }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_licences)) },
        text = {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { Text(stringResource(R.string.licence_notice)) }
                items(texts) { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}
