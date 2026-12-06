package com.nexchess.app.ui.floating

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.floating.overlayPermissionIntent
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.StatusChip
import com.nexchess.domain.overlay.FloatingWindowController
import com.nexchess.domain.overlay.FloatingWindowState
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.domain.settings.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FloatingViewModel(
    private val repository: SettingsRepository,
    private val controller: FloatingWindowController,
) : ViewModel() {
    val state: StateFlow<FloatingWindowState> = controller.state
    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    fun show() = controller.show(startExpanded = settings.value.floating.expandedByDefault)

    fun hide() = controller.hide()

    fun setShowEngineArrows(show: Boolean) {
        viewModelScope.launch { repository.setShowEngineArrows(show) }
    }

    fun setShowAlternativeArrows(show: Boolean) {
        viewModelScope.launch { repository.setShowAlternativeArrows(show) }
    }

    fun setExpandedByDefault(expanded: Boolean) {
        viewModelScope.launch { repository.setFloatingExpandedByDefault(expanded) }
    }
}

/**
 * The only way to start the floating window. The permission is asked for only after
 * the user turns the switch on, and only after explaining why.
 */
@Composable
fun FloatingSettingsPanel(modifier: Modifier = Modifier) {
    val viewModel = containerViewModel {
        FloatingViewModel(it.settingsRepository, it.floatingWindowController)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showRationale by rememberSaveable { mutableStateOf(false) }

    // Whatever the notification answer, the window still works: only its notification is hidden.
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        proceed(context, viewModel)
    }

    fun turnOn() {
        val needsNotification = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsNotification && Settings.canDrawOverlays(context)) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            proceed(context, viewModel)
        }
    }

    val visible = state == FloatingWindowState.VISIBLE
    Panel(title = stringResource(R.string.floating_title), modifier = modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("floating-switch-row")
                .toggleable(
                    value = visible,
                    role = Role.Switch,
                    onValueChange = { on ->
                        if (!on) {
                            viewModel.hide()
                        } else if (Settings.canDrawOverlays(context)) {
                            turnOn()
                        } else {
                            // Explain first; Android settings open only after the user agrees.
                            showRationale = true
                        }
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.floating_switch),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            StatusChip(
                text = stringResource(
                    when (state) {
                        FloatingWindowState.HIDDEN -> R.string.floating_state_hidden
                        FloatingWindowState.PERMISSION_REQUIRED -> R.string.floating_state_waiting
                        FloatingWindowState.VISIBLE -> R.string.floating_state_visible
                    },
                ),
                active = visible,
            )
            Switch(checked = visible, onCheckedChange = null, modifier = Modifier.padding(start = 12.dp))
        }
        Text(
            stringResource(
                if (state == FloatingWindowState.PERMISSION_REQUIRED) R.string.floating_permission_waiting
                else R.string.floating_summary,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ToggleRow(
            stringResource(R.string.settings_arrows), settings.showEngineArrows, viewModel::setShowEngineArrows,
            "floating-arrows",
        )
        ToggleRow(
            stringResource(R.string.floating_alt_arrows), settings.floating.showAlternativeArrows,
            viewModel::setShowAlternativeArrows, "floating-alt-arrows",
        )
        ToggleRow(
            stringResource(R.string.floating_expanded_default), settings.floating.expandedByDefault,
            viewModel::setExpandedByDefault, "floating-expanded-default",
        )
        Text(
            stringResource(R.string.floating_behaviour_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            title = { Text(stringResource(R.string.floating_rationale_title)) },
            text = { Text(stringResource(R.string.floating_rationale_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRationale = false
                        // Records PERMISSION_REQUIRED, then opens the system screen.
                        viewModel.show()
                        try {
                            context.startActivity(overlayPermissionIntent(context))
                        } catch (_: ActivityNotFoundException) {
                            // No settings screen on this device; the status text says what is missing.
                        }
                    },
                    modifier = Modifier.testTag("floating-rationale-continue"),
                ) { Text(stringResource(R.string.floating_rationale_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showRationale = false }) {
                    Text(stringResource(R.string.floating_rationale_cancel))
                }
            },
        )
    }
}

private fun proceed(context: android.content.Context, viewModel: FloatingViewModel) {
    if (Settings.canDrawOverlays(context)) viewModel.show()
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(tag)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}
