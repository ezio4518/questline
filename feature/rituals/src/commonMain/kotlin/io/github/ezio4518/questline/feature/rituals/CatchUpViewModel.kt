package io.github.ezio4518.questline.feature.rituals

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.Snapshot
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.feature.components.Section
import io.github.ezio4518.questline.feature.components.asScreenState
import io.github.ezio4518.questline.feature.components.toRowState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** @property days what is left to look at, by the day it was planned for. The oldest comes first. */
@Immutable
data class CatchUpState(val today: LocalDate, val days: List<Section<LocalDate>>) {
    val count: Int get() = days.sumOf { it.tasks.size }
}

/** A task that went to another day, to the Vault or away is decided on. A done one stays to see. */
internal fun catchUpState(
    snapshot: Snapshot,
    tasksByDay: Map<LocalDate, List<TaskId>>
): CatchUpState {
    val today = snapshot.now.today
    val tasks = snapshot.state.tasks.associateBy { it.id }
    val days = tasksByDay.map { (day, ids) ->
        val left = ids.mapNotNull(tasks::get).filter { task ->
            val isHere = task.plannedDate?.let { it <= today } ?: false
            isHere && task.status !is TaskStatus.Dropped
        }
        Section(day, left.map { it.toRowState(today) })
    }
    return CatchUpState(today, days.filter { it.tasks.isNotEmpty() })
}

class CatchUpViewModel(
    private val quests: Quests,
    private val missed: MissedDays,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    val state: StateFlow<CatchUpState?> =
        combine(quests.snapshots, missed.tasksByDay) { snapshot, tasksByDay ->
            catchUpState(snapshot, tasksByDay.orEmpty())
        }.asScreenState(viewModelScope, worker)

    fun moveAllToToday() = finish(Command::MoveAllToToday)

    fun sendAllToVault() = finish(Command::SendAllToVault)

    private fun finish(command: (List<TaskId>) -> Command) {
        val ids = state.value?.days.orEmpty().flatMap { it.tasks }.map { it.id }
        missed.close()
        viewModelScope.launch { quests.send(command(ids)) }
    }
}
