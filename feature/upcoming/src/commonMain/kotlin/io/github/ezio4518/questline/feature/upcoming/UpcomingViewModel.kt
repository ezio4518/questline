package io.github.ezio4518.questline.feature.upcoming

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.problem
import io.github.ezio4518.questline.core.rules.upcoming
import io.github.ezio4518.questline.feature.components.MeetingState
import io.github.ezio4518.questline.feature.components.Section
import io.github.ezio4518.questline.feature.components.asScreenState
import io.github.ezio4518.questline.feature.components.meetingsOn
import io.github.ezio4518.questline.feature.components.toRowState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

/** @property meetings empty for a day when they aren't known. [calendarProblem] says why. */
@Immutable
data class UpcomingState(
    val today: LocalDate,
    val days: List<Section<LocalDate>>,
    val meetings: Map<LocalDate, List<MeetingState>> = emptyMap(),
    val calendarProblem: CalendarProblem? = null
)

class UpcomingViewModel(
    quests: Quests,
    calendar: Flow<CalendarSnapshot>,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    val state: StateFlow<UpcomingState?> =
        combine(quests.snapshots, calendar) { (state, now), calendar ->
            val days = state.tasks.upcoming(now.today).map { (date, tasks) ->
                Section(date, tasks.map { it.toRowState(now.today) })
            }
            val meetings = days.associate { (date) ->
                date to calendar.meetingsOn(date, now.zone).orEmpty()
            }
            UpcomingState(now.today, days, meetings.askOnce(), calendar.problem)
        }
            .asScreenState(viewModelScope, worker)
}

/** A repeating event is there on many days, and the question stands only at the first of them. */
private fun Map<LocalDate, List<MeetingState>>.askOnce(): Map<LocalDate, List<MeetingState>> {
    val asked = mutableSetOf<EventId>()
    return mapValues { (_, meetings) ->
        meetings.map { it.copy(asksForTask = it.asksForTask && asked.add(it.link.id)) }
    }
}
