package io.github.ezio4518.questline.core.model

import kotlinx.datetime.LocalDate

/**
 * How a day's Main Quest ended. It is saved when the day closes, because rollover then moves the
 * unfinished tasks away and the tasks alone can't tell any more.
 */
data class DayRecord(val date: LocalDate, val mainTotal: Int, val mainDone: Int) {
    init {
        require(mainDone in 0..mainTotal) { "Done $mainDone of $mainTotal is not possible" }
    }

    val isCleanSweep: Boolean
        get() = mainTotal > 0 && mainDone == mainTotal
}
