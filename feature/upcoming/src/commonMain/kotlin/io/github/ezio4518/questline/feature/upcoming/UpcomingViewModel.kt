package io.github.ezio4518.questline.feature.upcoming

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.rules.upcoming
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.asScreenState
import io.github.ezio4518.questline.feature.components.toRowState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

@Immutable
data class DayState(val date: LocalDate, val tasks: List<TaskRowState>)

@Immutable
data class UpcomingState(val today: LocalDate, val days: List<DayState>)

class UpcomingViewModel(quests: Quests, worker: CoroutineDispatcher = Dispatchers.Default) :
    ViewModel() {
    val state: StateFlow<UpcomingState?> = quests.snapshots
        .map { (state, now) ->
            val days = state.tasks.upcoming(now.today).map { (date, tasks) ->
                DayState(date, tasks.map { it.toRowState(now.today) })
            }
            UpcomingState(now.today, days)
        }
        .asScreenState(viewModelScope, worker)
}
