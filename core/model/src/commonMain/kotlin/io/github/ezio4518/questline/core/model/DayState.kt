package io.github.ezio4518.questline.core.model

import kotlinx.datetime.LocalDate

/**
 * What the day rules remember between runs. All dates are the app's days.
 *
 * @property lastRolloverDate the day that the last rollover opened. Rollover compares it with
 * today, so running twice changes nothing. Null before the first one.
 * @property lastActiveDate the last day the user opened the app or the panel. The gap up to today
 * tells a normal morning from a Catch-up.
 * @property lastSweepDate the last day that showed Clean sweep, which shows once a day.
 * @property lastLockInDate the last day that the user planned in the morning.
 * @property lastWrapUpDate the last day that the user looked back on in the evening.
 */
data class DayState(
    val lastRolloverDate: LocalDate? = null,
    val lastActiveDate: LocalDate? = null,
    val lastSweepDate: LocalDate? = null,
    val lastLockInDate: LocalDate? = null,
    val lastWrapUpDate: LocalDate? = null
)
