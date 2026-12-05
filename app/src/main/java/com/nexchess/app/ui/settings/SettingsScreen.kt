package com.nexchess.app.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.BuildConfig
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.ui.components.InfoRow
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.ScreenColumn
import com.nexchess.app.ui.components.StatusChip
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.overlay.FloatingWindowState
import com.nexchess.domain.settings.ThemeMode

@Composable
fun SettingsRoute() {
    val viewModel = containerViewModel {
        SettingsViewModel(it.settingsRepository, it.chessEngine, it.floatingWindowController)
    }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()

    ScreenColumn(title = stringResource(R.string.nav_settings)) {
        Panel(title = stringResource(R.string.settings_appearance)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                        modifier = Modifier.testTag("theme-${mode.name}"),
                    ) {
                        Text(
                            stringResource(
                                when (mode) {
                                    ThemeMode.SYSTEM -> R.string.theme_system
                                    ThemeMode.DARK -> R.string.theme_dark
                                    ThemeMode.LIGHT -> R.string.theme_light
                                },
                            ),
                        )
                    }
                }
            }
        }
        Panel(title = stringResource(R.string.settings_board)) {
            SwitchRow(
                label = stringResource(R.string.settings_coordinates),
                checked = settings.showCoordinates,
                onCheckedChange = viewModel::setShowCoordinates,
            )
            SwitchRow(
                label = stringResource(R.string.settings_legal_moves),
                checked = settings.showLegalMoves,
                onCheckedChange = viewModel::setShowLegalMoves,
            )
        }
        Panel(title = stringResource(R.string.settings_features)) {
            InfoRow(label = stringResource(R.string.analysis_engine)) {
                StatusChip(
                    text = stringResource(
                        if (engineStatus == EngineStatus.NotInstalled) {
                            R.string.engine_not_installed
                        } else {
                            R.string.capability_ready
                        },
                    ),
                    active = engineStatus != EngineStatus.NotInstalled,
                )
            }
            InfoRow(label = stringResource(R.string.settings_floating)) {
                StatusChip(
                    text = stringResource(
                        when (viewModel.floatingWindowState) {
                            FloatingWindowState.NOT_IMPLEMENTED -> R.string.not_available
                            FloatingWindowState.PERMISSION_REQUIRED -> R.string.permission_required
                            FloatingWindowState.HIDDEN -> R.string.hidden
                            FloatingWindowState.VISIBLE -> R.string.visible
                        },
                    ),
                    active = viewModel.floatingWindowState == FloatingWindowState.VISIBLE,
                )
            }
            Text(
                stringResource(R.string.settings_floating_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Panel(title = stringResource(R.string.settings_about)) {
            InfoRow(label = stringResource(R.string.app_name)) {
                Text(
                    stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}
