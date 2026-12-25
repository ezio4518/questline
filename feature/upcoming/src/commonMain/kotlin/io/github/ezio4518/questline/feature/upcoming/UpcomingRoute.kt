package io.github.ezio4518.questline.feature.upcoming

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.feature.components.TaskAction

/** [UpcomingScreen] on real data. It is empty for the moment of the first read. */
@Composable
fun UpcomingRoute(
    viewModel: UpcomingViewModel,
    onAction: (TaskAction) -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val upcoming by viewModel.state.collectAsStateWithLifecycle()
    upcoming?.let { UpcomingScreen(it, onAction, modifier, messageBar) }
}
