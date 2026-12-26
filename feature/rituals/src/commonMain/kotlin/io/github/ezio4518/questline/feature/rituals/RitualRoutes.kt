package io.github.ezio4518.questline.feature.rituals

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.feature.components.MeetingActions
import io.github.ezio4518.questline.feature.components.TaskAction

/** [LockInScreen] on real data. */
@Composable
fun LockInRoute(
    viewModel: LockInViewModel,
    onAction: (TaskAction) -> Unit,
    onClose: () -> Unit,
    meetingActions: MeetingActions,
    onCalendarFix: (CalendarProblem) -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let {
        LockInScreen(
            state = it,
            onAction = onAction,
            onKeep = viewModel::keep,
            onFinish = {
                viewModel.finish()
                onClose()
            },
            onClose = onClose,
            meetingActions = meetingActions,
            onCalendarFix = onCalendarFix,
            modifier = modifier,
            messageBar = messageBar
        )
    }
}

/** [WrapUpScreen] on real data. */
@Composable
fun WrapUpRoute(
    viewModel: WrapUpViewModel,
    onAction: (TaskAction) -> Unit,
    onClose: () -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let {
        WrapUpScreen(
            state = it,
            onAction = onAction,
            onFinish = {
                viewModel.finish()
                onClose()
            },
            onClose = onClose,
            modifier = modifier,
            messageBar = messageBar
        )
    }
}

/** [CatchUpScreen] on real data. */
@Composable
fun CatchUpRoute(
    viewModel: CatchUpViewModel,
    onAction: (TaskAction) -> Unit,
    onClose: () -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let {
        CatchUpScreen(
            state = it,
            onAction = onAction,
            onMoveAll = viewModel::moveAllToToday,
            onVaultAll = viewModel::sendAllToVault,
            onClose = onClose,
            modifier = modifier,
            messageBar = messageBar
        )
    }
}
