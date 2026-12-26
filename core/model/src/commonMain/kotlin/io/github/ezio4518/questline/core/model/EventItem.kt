package io.github.ezio4518.questline.core.model

import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/**
 * A read-only copy of an event in the user's calendar. It never becomes a [Task] by itself.
 *
 * @property id all the days of a repeating event share it.
 * @property hasGuests whether anybody but the user is invited.
 * @property takesTime false when the user marked it as free time.
 */
data class EventItem(
    val id: EventId,
    val calendarId: CalendarId,
    val title: String,
    val time: EventTime,
    val type: EventType,
    val response: EventResponse,
    val optional: Boolean = false,
    val takesTime: Boolean = true,
    val hasGuests: Boolean = false
)

/** All that the phone's calendar app needs to open one day of an event. */
data class EventLink(val id: EventId, val start: Instant, val end: Instant)

/** All-day events hold dates and timed events hold instants. In both, the end is exclusive. */
sealed interface EventTime {
    data class Timed(val start: Instant, val end: Instant) : EventTime {
        init {
            require(end >= start) { "An event can't end before it starts" }
        }
    }

    data class AllDay(val start: LocalDate, val end: LocalDate) : EventTime {
        init {
            require(end > start) { "An all-day event covers at least one day" }
        }
    }
}

/** Google's `eventType` values. */
enum class EventType { DEFAULT, FOCUS_TIME, OUT_OF_OFFICE, WORKING_LOCATION, BIRTHDAY, FROM_GMAIL }

/** The user's own answer to the invite, from Google's `responseStatus`. */
enum class EventResponse { NEEDS_ACTION, ACCEPTED, TENTATIVE, DECLINED }
