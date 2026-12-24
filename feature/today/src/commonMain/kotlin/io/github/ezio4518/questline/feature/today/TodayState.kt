package io.github.ezio4518.questline.feature.today

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.allDayEvents
import io.github.ezio4518.questline.core.rules.dayRecord
import io.github.ezio4518.questline.core.rules.freeTime
import io.github.ezio4518.questline.core.rules.mainQuestIsStacked
import io.github.ezio4518.questline.core.rules.openToday
import io.github.ezio4518.questline.core.rules.streak
import io.github.ezio4518.questline.core.rules.upNext
import io.github.ezio4518.questline.core.rules.visibleStreak
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.TierListState
import io.github.ezio4518.questline.feature.components.UpNextState
import io.github.ezio4518.questline.feature.components.toRowState
import kotlin.time.Duration
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

/** What the app knows of the user's calendar. An expired one must never look like a free day. */
sealed interface CalendarSnapshot {
    data object Off : CalendarSnapshot

    data object Expired : CalendarSnapshot

    data class Connected(val events: List<EventItem>) : CalendarSnapshot
}

/**
 * Everything the Today screen shows, worked out already. The screen only draws it.
 *
 * @property streak null while it is too short to show.
 * @property freeTime null without a calendar.
 * @property stackedCap the user's cap when the first tier holds more tasks than that.
 * @property isSwept true once every task of the first tier is done.
 */
@Immutable
data class TodayState(
    val date: LocalDate,
    val name: String?,
    val streak: Int?,
    val allDay: List<String>,
    val calendarExpired: Boolean,
    val upNext: UpNextState?,
    val freeTime: Duration?,
    val mainDone: Int,
    val mainTotal: Int,
    val stackedCap: Int?,
    val tiers: List<TierListState>,
    val done: List<TaskRowState>
) {
    val isSwept: Boolean
        get() {
            val nothingLeft = tiers.none { it.tier == Tier.MAIN && it.tasks.isNotEmpty() }
            return nothingLeft && mainTotal > 0 && mainDone == mainTotal
        }

    val isEmpty: Boolean get() = done.isEmpty() && tiers.all { it.tasks.isEmpty() }
}

/** Turns the stored data into what the screen shows. */
fun todayState(state: State, calendar: CalendarSnapshot, now: Now, name: String?): TodayState {
    val today = now.today
    val record = state.tasks.dayRecord(today, now)
    val events = (calendar as? CalendarSnapshot.Connected)?.events
    val isStacked = mainQuestIsStacked(state.tasks, today, state.settings)
    return TodayState(
        date = today,
        name = name,
        streak = visibleStreak(streak(state.records, record)),
        allDay = allDayEvents(events.orEmpty(), today).map { it.title },
        calendarExpired = calendar == CalendarSnapshot.Expired,
        upNext = upNext(events.orEmpty(), now.instant)?.toUpNextState(now),
        freeTime = freeTime(events, today, state.settings, now.zone),
        mainDone = record.mainDone,
        mainTotal = record.mainTotal,
        stackedCap = state.settings.mainQuestCap.takeIf { isStacked },
        tiers = Tier.entries.map { tier ->
            TierListState(tier, state.tasks.openToday(tier, today).map { it.toRowState(today) })
        },
        done = state.tasks.doneToday(now).map { it.toRowState(today) }
    )
}

/** The latest one first. */
private fun List<Task>.doneToday(now: Now): List<Task> = this
    .mapNotNull { task -> (task.status as? TaskStatus.Done)?.let { task to it.at } }
    .filter { (_, at) -> now.copy(instant = at).today == now.today }
    .sortedByDescending { (_, at) -> at }
    .map { (task, _) -> task }

private fun EventItem.toUpNextState(now: Now): UpNextState? = (time as? EventTime.Timed)?.let {
    UpNextState(
        title = title,
        start = it.start.toLocalDateTime(now.zone).time,
        end = it.end.toLocalDateTime(now.zone).time,
        untilStart = it.start - now.instant
    )
}
