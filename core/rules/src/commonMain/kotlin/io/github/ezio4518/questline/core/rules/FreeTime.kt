package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import io.github.ezio4518.questline.core.model.Settings
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant

private const val ROUND_TO_MINUTES = 5L

/**
 * The time from wake to sleep on [date] that no event takes, rounded down to 5 minutes.
 *
 * [events] is null when the calendar isn't connected or its access has expired. The answer is then
 * null too, because an unknown day must never look like a free one.
 */
fun freeTime(
    events: List<EventItem>?,
    date: LocalDate,
    settings: Settings,
    zone: TimeZone
): Duration? {
    if (events == null) return null
    val sleepDate =
        if (settings.sleep > settings.wake) date else date.plus(1, DateTimeUnit.DAY)
    val wake = date.atTime(settings.wake).toInstant(zone)
    val sleep = sleepDate.atTime(settings.sleep).toInstant(zone)

    var free = Duration.ZERO
    var freeFrom = wake
    for (event in events.mapNotNull { it.busyTime() }.sortedBy { it.start }) {
        val start = event.start.coerceIn(wake, sleep)
        if (start > freeFrom) free += start - freeFrom
        freeFrom = maxOf(freeFrom, event.end.coerceIn(wake, sleep))
    }
    free += sleep - freeFrom
    return (free.inWholeMinutes / ROUND_TO_MINUTES * ROUND_TO_MINUTES).minutes
}

/** Null for an event that takes no time of the day: all-day, declined, or only a work location. */
private fun EventItem.busyTime(): EventTime.Timed? = (time as? EventTime.Timed)
    ?.takeIf { response != EventResponse.DECLINED && type != EventType.WORKING_LOCATION }
