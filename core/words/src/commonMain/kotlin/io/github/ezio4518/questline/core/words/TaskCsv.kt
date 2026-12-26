package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskStatus
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Excel reads a file without it in the encoding of the country, and breaks Hindi and emojis. */
private const val UTF_8_MARK = "\uFEFF"
private const val LINE_END = "\r\n"

private const val QUOTE = "\""
private val NEEDS_QUOTES = setOf(',', '"', '\r', '\n')

/** A spreadsheet runs a cell that starts with one of them, and a title can come from anywhere. */
private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')

private class Column(val name: String, val of: (Task) -> Any?)

/** One line for each task, for a person to read in a spreadsheet. */
fun tasksAsCsv(tasks: List<Task>, words: Words, zone: TimeZone): String {
    val columns = listOf(
        Column("Title") { it.title },
        Column("List") { words.tier(it.tier) },
        Column("Status") { it.status.text() },
        Column("Planned") { it.plannedDate ?: words.vault.takeIf { _ -> it.isOpen } },
        Column("Due") { it.dueDate },
        Column("Reminder") { it.reminderTime },
        Column("Minutes") { it.estimateMin },
        Column("Pushes") { it.pushCount },
        Column("Closed") { it.status.closedAt(zone) },
        Column("Created") { it.createdAt.toLocalDateTime(zone).toMinute() },
        Column("Notes") { it.notes }
    )
    val lines = tasks.map { task -> columns.map { it.of(task) } }
    return (listOf(columns.map { it.name }) + lines)
        .joinToString(separator = "", prefix = UTF_8_MARK) { line ->
            line.joinToString(",", postfix = LINE_END) { it?.toString().orEmpty().asCell() }
        }
}

private val Task.isOpen: Boolean get() = status == TaskStatus.Open

private fun TaskStatus.text() = when (this) {
    TaskStatus.Open -> "Open"
    is TaskStatus.Done -> when (outcome) {
        Outcome.EARLY -> "Done early"
        Outcome.ON_TIME -> "Done"
        Outcome.LATE -> "Done late"
    }

    is TaskStatus.Dropped -> "Let go"
}

private fun TaskStatus.closedAt(zone: TimeZone) = when (this) {
    TaskStatus.Open -> null
    is TaskStatus.Done -> at
    is TaskStatus.Dropped -> at
}?.toLocalDateTime(zone)?.toMinute()

/** `2026-12-26 09:05`, which a spreadsheet understands as a time. */
private fun LocalDateTime.toMinute(): String = "$date ${hour.twoDigits()}:${minute.twoDigits()}"

private fun Int.twoDigits() = toString().padStart(2, '0')

private fun String.asCell(): String {
    val safe = if (firstOrNull() in FORMULA_STARTS) "'$this" else this
    if (safe.none { it in NEEDS_QUOTES }) return safe
    return QUOTE + safe.replace(QUOTE, QUOTE + QUOTE) + QUOTE
}
