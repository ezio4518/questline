package io.github.ezio4518.questline.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** [SettingsScreen] on the stored settings. It is empty for the moment of the first read. */
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.checkPanel()
        onPauseOrDispose {}
    }
    state?.let {
        SettingsScreen(
            state = it,
            onChange = viewModel::change,
            onPanelAsk = viewModel::askForPanel,
            onBatteryOpen = viewModel::openBatterySettings,
            modifier = modifier,
            messageBar = messageBar
        )
    }
}
