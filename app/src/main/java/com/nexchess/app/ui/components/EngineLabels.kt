package com.nexchess.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nexchess.app.R
import com.nexchess.domain.engine.EngineStatus

@Composable
fun engineStatusText(status: EngineStatus): String = when (status) {
    EngineStatus.NotInstalled -> stringResource(R.string.engine_not_installed)
    EngineStatus.Idle -> stringResource(R.string.engine_idle)
    EngineStatus.Starting -> stringResource(R.string.engine_starting)
    is EngineStatus.Ready -> stringResource(R.string.engine_ready, status.name)
    is EngineStatus.Analyzing -> stringResource(R.string.engine_analyzing, status.name)
    is EngineStatus.Failed -> stringResource(R.string.engine_error)
}
