package io.github.ezio4518.questline.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Holds what Today shows. It outlives a turn of the phone, and the screen only draws it. */
class TodayViewModel(
    private val quests: Quests,
    calendar: Flow<CalendarSnapshot>,
    private val surface: Surface = Surface.APP,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    val state: StateFlow<TodayState?> =
        combine(quests.snapshots, calendar) { (state, now), calendar ->
            todayState(state, calendar, now, name = null)
        }.asScreenState(viewModelScope, worker)

    fun add(typed: QuickAdd) {
        viewModelScope.launch { quests.send(Command.Add(typed.toNewTask()), surface) }
    }
}
