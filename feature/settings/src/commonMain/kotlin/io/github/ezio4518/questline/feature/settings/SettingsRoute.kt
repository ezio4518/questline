package io.github.ezio4518.questline.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.core.model.CalendarProblem

/** [SettingsScreen] on the stored settings. It is empty for the moment of the first read. */
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    accountViewModel: AccountViewModel,
    google: GoogleLogin,
    onCalendarConnect: () -> Unit,
    onCalendarFix: (CalendarProblem) -> Unit,
    onExport: (ExportFormat) -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    val accountActions = remember(accountViewModel, google) {
        AccountActions(
            onSignIn = { accountViewModel.signIn(google) },
            onBackUp = accountViewModel::backUp,
            onSignOut = accountViewModel::signOut,
            onDelete = accountViewModel::deleteAccount
        )
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.checkPhone()
        onPauseOrDispose {}
    }
    state?.let {
        SettingsScreen(
            state = it,
            onChange = viewModel::change,
            onPanelAsk = viewModel::askForPanel,
            onBatteryOpen = viewModel::openBatterySettings,
            onNoticesOpen = viewModel::openNotificationSettings,
            onAlarmsOpen = viewModel::openAlarmSettings,
            onCalendarConnect = onCalendarConnect,
            onCalendarFix = onCalendarFix,
            modifier = modifier,
            account = account ?: AccountState(),
            accountActions = accountActions,
            onExport = onExport,
            messageBar = messageBar
        )
    }
}
