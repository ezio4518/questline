package io.github.ezio4518.questline.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.Surface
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
    private val surface: Surface = Surface.APP,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    val state: StateFlow<TodayState?> = quests.snapshots
        .map { (state, now) -> todayState(state, CalendarSnapshot.Off, now, name = null) }
        .asScreenState(viewModelScope, worker)

    fun add(typed: QuickAdd) {
        viewModelScope.launch { quests.send(Command.Add(typed.toNewTask()), surface) }
    }
}
