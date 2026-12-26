package io.github.ezio4518.questline.feature.today

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.allDayEvents
import io.github.ezio4518.questline.core.rules.dayRecord
import io.github.ezio4518.questline.core.rules.doneToday
import io.github.ezio4518.questline.core.rules.freeTime
import io.github.ezio4518.questline.core.rules.mainQuestIsStacked
import io.github.ezio4518.questline.core.rules.openIn
import io.github.ezio4518.questline.core.rules.openToday
import io.github.ezio4518.questline.core.rules.ritualFor
import io.github.ezio4518.questline.core.rules.streak
import io.github.ezio4518.questline.core.rules.upNext
import io.github.ezio4518.questline.core.rules.visibleStreak
import io.github.ezio4518.questline.core.words.CalendarTexts
import io.github.ezio4518.questline.feature.components.Section
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.UpNextState
import io.github.ezio4518.questline.feature.components.toRowState
import kotlin.time.Duration
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

/**
 * Everything the Today screen shows, worked out already. The screen only draws it.
 *
 * @property streak null while it is too short to show.
 * @property calendarProblem why the calendar can't be shown, or null.
 * @property freeTime null without a calendar.
 * @property stackedCap the user's cap when the first tier holds more tasks than that.
 * @property ritual the one that Today offers now, or null.
 * @property tomorrow what is planned for the next day already.
 * @property isSwept true once every task of the first tier is done.
 */
@Immutable
data class TodayState(
    val date: LocalDate,
    val name: String?,
    val streak: Int?,
    val allDay: List<String>,
    val calendarProblem: CalendarProblem?,
    val upNext: UpNextState?,
    val freeTime: Duration?,
    val mainDone: Int,
    val mainTotal: Int,
    val stackedCap: Int?,
    val tiers: List<Section<Tier>>,
    val done: List<TaskRowState>,
    val ritual: Ritual? = null,
    val tomorrow: List<TaskRowState> = emptyList()
) {
    val isSwept: Boolean
        get() {
            val nothingLeft = tiers.none { it.key == Tier.MAIN && it.tasks.isNotEmpty() }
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
        allDay = allDayEvents(events.orEmpty(), today).map { it.shownTitle }.distinct(),
        calendarProblem = (calendar as? CalendarSnapshot.Broken)?.problem,
        upNext = upNext(events.orEmpty(), now.instant)?.toUpNextState(now),
        freeTime = freeTime(events, today, state.settings, now.zone),
        mainDone = record.mainDone,
        mainTotal = record.mainTotal,
        stackedCap = state.settings.mainQuestCap.takeIf { isStacked },
        tiers = Tier.entries.map { tier ->
            Section(tier, state.tasks.openToday(tier, today).map { it.toRowState(today) })
        },
        done = state.tasks.doneToday(now).map { it.toRowState(today) },
        ritual = ritualFor(state, now),
        tomorrow = Tier.entries.flatMap { state.tasks.openIn(it, now.tomorrow) }
            .map { it.toRowState(today) }
    )
}

private fun EventItem.toUpNextState(now: Now): UpNextState? = (time as? EventTime.Timed)?.let {
    UpNextState(
        link = EventLink(id, it.start, it.end),
        title = shownTitle,
        start = it.start.toLocalDateTime(now.zone).time,
        end = it.end.toLocalDateTime(now.zone).time,
        untilStart = it.start - now.instant
    )
}

private val EventItem.shownTitle: String get() = title.ifBlank { CalendarTexts.NO_TITLE }
