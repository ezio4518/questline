package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.RepeatRule
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

private const val SHORT_NAME = 3

/** `Thursday 24 Dec`. */
fun LocalDate.longText(): String = "${dayOfWeek.text()} $day ${shortMonth()}"

/** `Today`, `Tomorrow` or `Fri 25 Dec`. */
fun LocalDate.textSeenFrom(today: LocalDate): String = when (this) {
    today -> "Today"
    today.plus(1, DateTimeUnit.DAY) -> "Tomorrow"
    else -> "${dayOfWeek.text().take(SHORT_NAME)} $day ${shortMonth()}"
}

/** `Tomorrow` or `Friday`, for a heading with [shortText] beside it. */
fun LocalDate.dayNameSeenFrom(today: LocalDate): String =
    if (this == today.plus(1, DateTimeUnit.DAY)) "Tomorrow" else dayOfWeek.text()

/** `25 Dec`. */
fun LocalDate.shortText(): String = "$day ${shortMonth()}"

/** `today`, `tomorrow` or `Fri 25 Dec`. */
internal fun LocalDate.inSentence(today: LocalDate): String =
    textSeenFrom(today).let { if (' ' in it) it else it.lowercase() }

/** `Mon`, or `21 Dec` when that is a week ago or more. */
internal fun LocalDate.shortSeenFrom(today: LocalDate): String =
    if (daysUntil(today) < DayOfWeek.entries.size) {
        dayOfWeek.text().take(SHORT_NAME)
    } else {
        "$day ${shortMonth()}"
    }

private fun LocalDate.shortMonth(): String = month.name.take(SHORT_NAME).capitalized()

private fun DayOfWeek.text(): String = name.capitalized()

private fun String.capitalized(): String = lowercase().replaceFirstChar { it.uppercase() }

/** `Every day`, `Weekdays` or `Every Monday`. */
fun RepeatRule.text(): String = when {
    days.size == DayOfWeek.entries.size -> "Every day"
    days == WEEKDAYS -> "Weekdays"
    else -> days.sorted().joinToString(prefix = "Every ") { it.text() }
}

private val WEEKDAYS =
    DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
