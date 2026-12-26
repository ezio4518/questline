package io.github.ezio4518.questline.core.model

/** One calendar of the phone. [isMain] is true for the one that has the name of its account. */
data class CalendarInfo(
    val id: CalendarId,
    val name: String,
    val account: String,
    val isMain: Boolean
)

/** What the app knows of the user's events. Only [Connected] may ever look like a free day. */
sealed interface CalendarSnapshot {
    data object Off : CalendarSnapshot

    data object Reading : CalendarSnapshot

    data class Broken(val problem: CalendarProblem) : CalendarSnapshot

    /** @property asked the same as in [CalendarSettings]. */
    data class Connected(val events: List<EventItem>, val asked: Set<EventId> = emptySet()) :
        CalendarSnapshot
}

/** Why a calendar that is on can't be shown. */
enum class CalendarProblem { NOT_ALLOWED, NO_CALENDAR }

/** Null while the events aren't known, for whatever reason. */
val CalendarSnapshot.events: List<EventItem>?
    get() = (this as? CalendarSnapshot.Connected)?.events

/** Null unless the user can put it right. */
val CalendarSnapshot.problem: CalendarProblem?
    get() = (this as? CalendarSnapshot.Broken)?.problem
