package io.github.ezio4518.questline.core.model

import kotlinx.datetime.DayOfWeek

/** Covers every V1 repeat: all seven days, the five weekdays, or a single day such as Monday. */
data class RepeatRule(val days: Set<DayOfWeek>) {
    init {
        require(days.isNotEmpty()) { "A repeat needs at least one day" }
    }
}
