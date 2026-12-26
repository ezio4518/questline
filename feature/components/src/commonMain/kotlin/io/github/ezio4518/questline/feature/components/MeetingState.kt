package io.github.ezio4518.questline.feature.components

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.rules.eventsOn
import io.github.ezio4518.questline.core.words.CalendarTexts
import io.github.ezio4518.questline.core.words.timeRangeText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

/**
 * One event on one day.
 *
 * @property detail its time, and whether the user has to be there.
 */
@Immutable
data class MeetingState(
    val link: EventLink,
    val date: LocalDate,
    val title: String,
    val detail: String,
    val isOptional: Boolean = false
)

/** What can be done with an event. The event itself stays as it is in the calendar. */
@Immutable
class MeetingActions(
    val onOpen: (EventLink) -> Unit = {},
    val onPrepare: (MeetingState) -> Unit = {}
)

/** Null when it isn't known, because that must not look like a day without meetings. */
fun CalendarSnapshot.meetingsOn(date: LocalDate, zone: TimeZone): List<MeetingState>? =
    (this as? CalendarSnapshot.Connected)?.let { calendar ->
        eventsOn(calendar.events, date, zone).map { it.toMeetingState(date, zone) }
    }

val EventItem.shownTitle: String get() = title.ifBlank { CalendarTexts.NO_TITLE }

private fun EventItem.toMeetingState(date: LocalDate, zone: TimeZone): MeetingState {
    val (link, times) = when (val time = time) {
        is EventTime.Timed -> {
            val start = time.start.toLocalDateTime(zone).time
            val end = time.end.toLocalDateTime(zone).time
            EventLink(id, time.start, time.end) to timeRangeText(start, end)
        }

        // Calendar apps count all-day events in UTC.
        is EventTime.AllDay -> {
            val start = time.start.atStartOfDayIn(TimeZone.UTC)
            EventLink(id, start, time.end.atStartOfDayIn(TimeZone.UTC)) to CalendarTexts.ALL_DAY
        }
    }
    val detail = if (optional) "$times · ${CalendarTexts.OPTIONAL}" else times
    return MeetingState(link, date, shownTitle, detail, optional)
}
