package io.github.ezio4518.questline.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Holds what Today shows. It outlives a turn of the phone, and the screen only draws it. */
class TodayViewModel(
    private val quests: Quests,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    val state: StateFlow<TodayState?> = quests.snapshots
        .map { (state, now) -> todayState(state, CalendarSnapshot.Off, now, name = null) }
        .asScreenState(viewModelScope, worker)

    fun changeDone(id: TaskId, done: Boolean) =
        send(if (done) Command.Complete(id) else Command.Reopen(id))

    fun add(typed: QuickAdd) = send(Command.Add(typed.toNewTask()))

    private fun send(command: Command) {
        viewModelScope.launch { quests.send(command) }
    }
}
