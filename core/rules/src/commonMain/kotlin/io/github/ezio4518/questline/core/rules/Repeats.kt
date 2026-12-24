package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.RepeatRule
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** The first day of this repeat that is [date] or later. */
fun RepeatRule.onOrAfter(date: LocalDate): LocalDate =
    generateSequence(date) { it.plus(1, DateTimeUnit.DAY) }.first { it.dayOfWeek in days }

/** The first day of this repeat that is later than [date]. */
fun RepeatRule.after(date: LocalDate): LocalDate = onOrAfter(date.plus(1, DateTimeUnit.DAY))
