package io.github.ezio4518.questline.feature.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Everything about the task [id]. */
class DetailsViewModel(
    private val id: TaskId,
    private val quests: Quests,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    val state: StateFlow<DetailsState?> =
        combine(quests.snapshots, quests.pushHistory(id)) { snapshot, pushes ->
            detailsState(id, snapshot, pushes)
        }.asScreenState(viewModelScope, worker)

    fun edit(change: (TaskDetails) -> TaskDetails) = send(Command.Edit(id, change))

    fun addStep(title: String) = send(Command.AddItem(id, title.trim()))

    fun tickStep(step: ChecklistItemId, done: Boolean) = send(Command.TickItem(step, done))

    fun removeStep(step: ChecklistItemId) = send(Command.RemoveItem(step))

    /** Nothing may come before [Quests.send], because it would end together with the screen. */
    private fun send(command: Command) {
        viewModelScope.launch { quests.send(command) }
    }
}
