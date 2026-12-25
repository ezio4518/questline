package io.github.ezio4518.questline.core.words

import kotlin.time.Duration
import kotlinx.datetime.LocalTime

private const val NOON = 12
private const val MINUTES_PER_HOUR = 60

/** `7:00 pm`. */
fun LocalTime.text(): String = "${clock()} ${half()}"

/**
 * `2:00 – 2:45 pm`, and `11:30 am – 12:15 pm` when the halves of the day differ. An [end] before
 * [start] is on the next day, so it names both halves too.
 */
fun timeRangeText(start: LocalTime, end: LocalTime): String {
    val from = if (start.half() == end.half() && start <= end) start.clock() else start.text()
    return "$from – ${end.text()}"
}

private fun LocalTime.clock(): String {
    val shown = if (hour % NOON == 0) NOON else hour % NOON
    return "$shown:${minute.toString().padStart(2, '0')}"
}

private fun LocalTime.half(): String = if (hour < NOON) "am" else "pm"

/** `45m`, `1h` or `3h 25m`. */
fun minutesText(minutes: Int): String {
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    return when {
        hours == 0 -> "${rest}m"
        rest == 0 -> "${hours}h"
        else -> "${hours}h ${rest}m"
    }
}

/** The free time of the whole day. */
fun freeTimeText(free: Duration): String = "${minutesText(free.inWholeMinutes.toInt())} free today"

/** The sum of all estimates. */
fun plannedTimeText(minutes: Int): String = "${minutesText(minutes)} planned"

/** The chip of the next event. Only the last hour before it counts down. */
fun countdownText(untilStart: Duration): String? {
    val minutes = untilStart.inWholeMinutes
    return when {
        minutes < 1 -> "Now"
        minutes < MINUTES_PER_HOUR -> "in $minutes min"
        else -> null
    }
}

internal fun daysText(days: Int): String = if (days == 1) "1 day" else "$days days"
