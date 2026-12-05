package com.nexchess.app.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.BuildConfig
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.ui.components.InfoRow
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.ScreenColumn
import com.nexchess.app.ui.components.StatusChip
import com.nexchess.app.ui.components.engineStatusText
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.overlay.FloatingWindowState
import com.nexchess.domain.settings.AnalysisLimits
import com.nexchess.domain.settings.ThemeMode

@Composable
fun SettingsRoute() {
    val viewModel = containerViewModel {
        SettingsViewModel(it.settingsRepository, it.chessEngine, it.floatingWindowController)
    }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()
    var showLicences by rememberSaveable { mutableStateOf(false) }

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
        Panel(title = stringResource(R.string.analysis_engine)) {
            InfoRow(label = stringResource(R.string.engine_name)) {
                StatusChip(
                    text = engineStatusText(engineStatus),
                    active = engineStatus is EngineStatus.Ready ||
                        engineStatus is EngineStatus.Analyzing,
                )
            }
            (engineStatus as? EngineStatus.Failed)?.let {
                Text(
                    it.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            val limits = settings.analysis
            StepperRow(
                label = stringResource(R.string.settings_depth),
                value = limits.depth,
                range = AnalysisLimits.DEPTH_RANGE,
                tag = "depth",
                onChange = { viewModel.setAnalysisLimits(limits.copy(depth = it)) },
            )
            StepperRow(
                label = stringResource(R.string.settings_multi_pv),
                value = limits.multiPv,
                range = AnalysisLimits.MULTI_PV_RANGE,
                tag = "multipv",
                onChange = { viewModel.setAnalysisLimits(limits.copy(multiPv = it)) },
            )
            Text(
                stringResource(R.string.settings_think_time),
                style = MaterialTheme.typography.bodyLarge,
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val choices = AnalysisLimits.TIME_CHOICES
                choices.forEachIndexed { index, seconds ->
                    SegmentedButton(
                        selected = limits.moveTimeSeconds == seconds,
                        onClick = {
                            viewModel.setAnalysisLimits(limits.copy(moveTimeSeconds = seconds))
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                        icon = {},
                    ) {
                        Text(stringResource(R.string.settings_seconds, seconds))
                    }
                }
            }
            Text(
                stringResource(R.string.settings_limits_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SwitchRow(
                label = stringResource(R.string.settings_arrows),
                checked = settings.showEngineArrows,
                onCheckedChange = viewModel::setShowEngineArrows,
            )
        }
        Panel(title = stringResource(R.string.settings_features)) {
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
            TextButton(onClick = { showLicences = true }) {
                Text(stringResource(R.string.settings_licences))
            }
        }
    }

    if (showLicences) {
        LicencesDialog(onDismiss = { showLicences = false })
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    range: IntRange,
    tag: String,
    onChange: (Int) -> Unit,
) {
    val decrease = stringResource(R.string.settings_decrease, label)
    val increase = stringResource(R.string.settings_increase, label)
    InfoRow(label = label) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { onChange(value - 1) },
                enabled = value > range.first,
                modifier = Modifier.testTag("$tag-less").semantics { contentDescription = decrease },
            ) { Text("−", style = MaterialTheme.typography.titleLarge) }
            Text(
                "$value",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 36.dp).testTag("$tag-value"),
            )
            FilledTonalIconButton(
                onClick = { onChange(value + 1) },
                enabled = value < range.last,
                modifier = Modifier.testTag("$tag-more").semantics { contentDescription = increase },
            ) { Text("+", style = MaterialTheme.typography.titleLarge) }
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
