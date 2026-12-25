package io.github.ezio4518.questline.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.feature.components.TaskAction

/** [TodayScreen] on real data. It is empty for the moment of the first read. */
@Composable
fun TodayRoute(
    viewModel: TodayViewModel,
    onAction: (TaskAction) -> Unit,
    onRitualOpen: (Ritual) -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    banner: (@Composable () -> Unit)? = null
) {
    val today by viewModel.state.collectAsStateWithLifecycle()
    today?.let {
        TodayScreen(it, onAction, viewModel::add, onRitualOpen, modifier, banner, messageBar)
    }
}
