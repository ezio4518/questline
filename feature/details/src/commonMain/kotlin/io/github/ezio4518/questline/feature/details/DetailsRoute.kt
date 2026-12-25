package io.github.ezio4518.questline.feature.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.feature.components.TaskAction

/** [DetailsScreen] on real data. It closes itself when the task is deleted. */
@Composable
fun DetailsRoute(
    viewModel: DetailsViewModel,
    onAction: (TaskAction) -> Unit,
    onBack: () -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnBack by rememberUpdatedState(onBack)
    when (val shown = state) {
        null -> Unit
        DetailsState.Gone -> LaunchedEffect(Unit) { latestOnBack() }
        is DetailsState.Shown -> DetailsScreen(
            state = shown,
            onAction = onAction,
            onEdit = viewModel::edit,
            steps = StepActions(viewModel::addStep, viewModel::tickStep, viewModel::removeStep),
            onBack = onBack,
            modifier = modifier,
            messageBar = messageBar
        )
    }
}
