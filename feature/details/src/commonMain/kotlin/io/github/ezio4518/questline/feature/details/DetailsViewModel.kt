package io.github.ezio4518.questline.feature.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.rules.details
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Everything about the task [id]. */
class DetailsViewModel(
    private val id: TaskId,
    private val quests: Quests,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val oneEditAtATime = Mutex()

    val state: StateFlow<DetailsState?> =
        combine(quests.snapshots, quests.pushHistory(id)) { snapshot, pushes ->
            detailsState(id, snapshot, pushes)
        }.asScreenState(viewModelScope, worker)

    /** [change] gets the newest details, so it can't take back what another surface changed. */
    fun edit(change: (TaskDetails) -> TaskDetails) {
        viewModelScope.launch {
            oneEditAtATime.withLock {
                val task = quests.snapshots.first().state.tasks.find { it.id == id }
                if (task != null) quests.send(Command.Edit(id, change(task.details)))
            }
        }
    }

    fun addStep(title: String) = send(Command.AddItem(id, title.trim()))

    fun tickStep(step: ChecklistItemId, done: Boolean) = send(Command.TickItem(step, done))

    fun removeStep(step: ChecklistItemId) = send(Command.RemoveItem(step))

    private fun send(command: Command) {
        viewModelScope.launch { quests.send(command) }
    }
}
