package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.DayRecord

/**
 * How many days in a row ended in a Clean sweep. A day with no Main Quest neither breaks nor adds
 * to it.
 *
 * [today] adds a day once it is swept, and can't break the streak before it is over.
 */
fun streak(closedDays: List<DayRecord>, today: DayRecord): Int {
    val before = closedDays.filter { it.mainTotal > 0 && it.date < today.date }
        .sortedByDescending { it.date }
        .takeWhile { it.isCleanSweep }
        .size
    return if (today.isCleanSweep) before + 1 else before
}

/** The streak for the Today header, or null while it is too short to show. */
fun visibleStreak(streak: Int, thresholds: Thresholds = Thresholds()): Int? =
    streak.takeIf { it >= thresholds.showStreakFrom }
