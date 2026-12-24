package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.DayRecord
import kotlin.test.Test
import kotlin.test.assertEquals

class StreakTest {
    /** W is a Clean sweep, L a miss, and - a day with no Main Quest. The last letter is today. */
    @Test
    fun countsCleanSweepsInARow() {
        val table = mapOf(
            "W" to 1,
            "L" to 0,
            "-" to 0,
            "WWW" to 3,
            "WWL" to 2,
            "WW-" to 2,
            "W-W" to 2,
            "W--WW" to 3,
            "WLW" to 1,
            "WWLL" to 0,
            "LWW-W" to 3
        )
        for ((days, expected) in table) {
            val records = days.mapIndexed { index, letter -> record(index, letter) }
            assertEquals(expected, streak(records.dropLast(1).shuffled(), records.last()), days)
        }
    }

    @Test
    fun isHiddenUntilTheThirdDay() {
        val shown = (0..4).map { visibleStreak(it) }

        assertEquals(listOf(null, null, null, 3, 4), shown)
    }

    private fun record(index: Int, letter: Char) = when (letter) {
        'W' -> DayRecord(day(index), mainTotal = 2, mainDone = 2)
        'L' -> DayRecord(day(index), mainTotal = 2, mainDone = 1)
        else -> DayRecord(day(index), mainTotal = 0, mainDone = 0)
    }
}
