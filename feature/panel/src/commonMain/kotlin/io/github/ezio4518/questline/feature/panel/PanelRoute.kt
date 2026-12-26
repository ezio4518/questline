package io.github.ezio4518.questline.feature.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.model.PanelSide
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.feature.components.CheerHost
import io.github.ezio4518.questline.feature.components.QuickAddInput
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.prompts.MessageBar
import io.github.ezio4518.questline.feature.prompts.PromptsViewModel
import io.github.ezio4518.questline.feature.today.TodayViewModel

/**
 * [PanelScreen] on real data.
 *
 * @param onAppOpen gets the task to show, or null for the app as it is.
 */
@Composable
fun PanelRoute(
    state: PanelState,
    side: PanelSide,
    todayViewModel: TodayViewModel,
    promptsViewModel: PromptsViewModel,
    onAppOpen: (TaskId?) -> Unit,
    onEventOpen: (EventLink) -> Unit,
    modifier: Modifier = Modifier
) {
    val today by todayViewModel.state.collectAsStateWithLifecycle()
    val prompt by promptsViewModel.prompt.collectAsStateWithLifecycle()
    val message by promptsViewModel.message.collectAsStateWithLifecycle()

    LaunchedEffect(state.goal) {
        state.goal?.let { state.moveTo(it) }
        if (state.isOpen && todayViewModel.state.value?.isEmpty == true && state.draft == null) {
            state.draft = QuickAddInput()
        }
    }
    CheerHost(promptsViewModel.cheers, modifier) {
        PanelScreen(
            openness = { state.openness },
            side = side,
            today = today,
            prompt = prompt,
            draft = state.draft,
            onAnswer = promptsViewModel::answer,
            onDraftChange = { state.draft = it },
            onAdd = {
                state.draft = null
                todayViewModel.add(it)
            },
            onAction = {
                if (it is TaskAction.Open) onAppOpen(it.id) else promptsViewModel.act(it)
            },
            onAppOpen = { onAppOpen(null) },
            onEventOpen = onEventOpen,
            onClose = state::close
        ) {
            MessageBar(message, promptsViewModel::undo, promptsViewModel::forget)
        }
    }
}
