package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Settings
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * One reading of the clock. The rules never look at a clock themselves, so a test can pick any
 * moment and every rule in one decision sees the same one.
 */
data class Now(val instant: Instant, val zone: TimeZone, val dayBoundary: LocalTime) {
    /**
     * The app's day. At 02:00 on Friday with a 04:00 boundary it is still Thursday.
     *
     * It compares instants and not clock times, so the day can't flip back when the clocks do.
     */
    val today: LocalDate = instant.toLocalDateTime(zone).date.let { date ->
        if (instant >= dayStart(date)) date else date.minus(1, DateTimeUnit.DAY)
    }

    val tomorrow: LocalDate
        get() = today.plus(1, DateTimeUnit.DAY)

    /** When [today] began. */
    val dayStart: Instant
        get() = dayStart(today)

    /** When the next rollover is due. */
    val nextDayStart: Instant
        get() = dayStart(tomorrow)

    /**
     * When [time] is on the app's day [date]. A time before the day boundary belongs to the night
     * after it, as in "at 01:00" on Thursday.
     */
    fun instantAt(date: LocalDate, time: LocalTime): Instant {
        val onDate = if (time < dayBoundary) date.plus(1, DateTimeUnit.DAY) else date
        return onDate.atTime(time).toInstant(zone)
    }

    /** Whether the user sleeps, going by [settings]. */
    fun isNight(settings: Settings): Boolean {
        val wake = instantAt(today, settings.wake)
        val sleep = instantAt(today, settings.sleep)
        return if (wake < sleep) instant !in wake..<sleep else instant in sleep..<wake
    }

    private fun dayStart(date: LocalDate): Instant = date.atTime(dayBoundary).toInstant(zone)
}
