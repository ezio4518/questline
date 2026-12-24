package io.github.ezio4518.questline.core.model

import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/** A read-only copy of a Google Calendar event. It never becomes a [Task] by itself. */
data class EventItem(
    val id: EventId,
    val calendarId: CalendarId,
    val title: String,
    val time: EventTime,
    val type: EventType,
    val response: EventResponse,
    val optional: Boolean = false
)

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
