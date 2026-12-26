package io.github.ezio4518.questline.system

import android.database.Cursor
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Instances
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

internal val EVENT_COLUMNS = arrayOf(
    Instances.EVENT_ID,
    Instances.CALENDAR_ID,
    Instances.TITLE,
    Instances.BEGIN,
    Instances.END,
    Instances.ALL_DAY,
    Instances.STATUS,
    Instances.SELF_ATTENDEE_STATUS,
    Instances.AVAILABILITY
)

/** @property guest the mail address, which is also the name of that user's own calendar. */
internal data class OptionalGuest(val eventId: Long, val guest: String) {
    companion object {
        val COLUMNS = arrayOf(Attendees.EVENT_ID, Attendees.ATTENDEE_EMAIL)
    }
}

internal fun Cursor.toOptionalGuest() =
    OptionalGuest(number(Attendees.EVENT_ID), text(Attendees.ATTENDEE_EMAIL))

/** The event with a note when the owner of its calendar is among the optional [guests]. */
internal fun EventItem.markedOptional(guests: List<OptionalGuest>): EventItem = copy(
    optional = guests.any {
        it.eventId.toString() == id.value &&
            calendarId.value.endsWith("/${it.guest}", ignoreCase = true)
    }
)

/** Null for an event that was called off. */
internal fun Cursor.toEventItem(calendars: Map<Long, CalendarId>): EventItem? {
    val calendar = calendars[number(Instances.CALENDAR_ID)]
    val isCalledOff = number(Instances.STATUS) == Instances.STATUS_CANCELED.toLong()
    if (calendar == null || isCalledOff) return null
    return EventItem(
        id = EventId(number(Instances.EVENT_ID).toString()),
        calendarId = calendar,
        title = text(Instances.TITLE).trim(),
        time = eventTime(
            begin = Instant.fromEpochMilliseconds(number(Instances.BEGIN)),
            end = Instant.fromEpochMilliseconds(number(Instances.END)),
            isAllDay = number(Instances.ALL_DAY) == 1L
        ),
        // Android's store doesn't say what kind of event it is.
        type = EventType.DEFAULT,
        response = eventResponse(number(Instances.SELF_ATTENDEE_STATUS).toInt()),
        takesTime = number(Instances.AVAILABILITY) != Instances.AVAILABILITY_FREE.toLong()
    )
}

/** An all-day event is stored from midnight to midnight in UTC, wherever the phone is. */
internal fun eventTime(begin: Instant, end: Instant, isAllDay: Boolean): EventTime {
    if (!isAllDay) return EventTime.Timed(begin, maxOf(begin, end))
    val first = begin.toLocalDateTime(TimeZone.UTC).date
    val last = end.toLocalDateTime(TimeZone.UTC).date
    return EventTime.AllDay(first, maxOf(last, first.plus(1, DateTimeUnit.DAY)))
}

/** An event without guests has no answer, and it is the user's own. */
internal fun eventResponse(status: Int): EventResponse = when (status) {
    Attendees.ATTENDEE_STATUS_DECLINED -> EventResponse.DECLINED
    Attendees.ATTENDEE_STATUS_INVITED -> EventResponse.NEEDS_ACTION
    Attendees.ATTENDEE_STATUS_TENTATIVE -> EventResponse.TENTATIVE
    else -> EventResponse.ACCEPTED
}

internal fun Cursor.text(column: String): String =
    getString(getColumnIndexOrThrow(column)).orEmpty()

internal fun Cursor.number(column: String): Long = getLong(getColumnIndexOrThrow(column))
