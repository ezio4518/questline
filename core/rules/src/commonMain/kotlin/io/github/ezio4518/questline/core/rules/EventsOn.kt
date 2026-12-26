package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventTime
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus

/** What the calendar has on [date]: the all-day events, and then the others by their start. */
fun eventsOn(events: List<EventItem>, date: LocalDate, zone: TimeZone): List<EventItem> {
    val start = date.atStartOfDayIn(zone)
    val end = date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
    val timed = events.mapNotNull { event -> (event.time as? EventTime.Timed)?.let { event to it } }
        .filter { (event, time) -> event.isShown && time.touches(start, end) }
        .sortedBy { (_, time) -> time.start }
        .map { (event, _) -> event }
    return allDayEvents(events, date) + timed
}

private fun EventTime.Timed.touches(from: Instant, to: Instant) =
    start < to && (start >= from || end > from)
