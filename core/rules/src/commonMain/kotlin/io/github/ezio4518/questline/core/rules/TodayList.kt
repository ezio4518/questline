package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** The open tasks of one tier, from top to bottom. */
fun List<Task>.openIn(tier: Tier, date: LocalDate): List<Task> =
    filter { it.status == TaskStatus.Open && it.tier == tier && it.plannedDate == date }
        .sortedBy { it.rank }

/** The open tasks that Today shows in one tier: what earlier days left behind, then [today]'s. */
fun List<Task>.openToday(tier: Tier, today: LocalDate): List<Task> =
    filter { it.tier == tier && it.isLeftFromBefore(today) }
        .sortedWith(compareBy({ it.plannedDate }, { it.rank })) + openIn(tier, today)

/** Shows "Main Quest is stacked. Cut one?". It never blocks anything. */
fun mainQuestIsStacked(tasks: List<Task>, today: LocalDate, settings: Settings): Boolean =
    tasks.openToday(Tier.MAIN, today).size > settings.mainQuestCap

/** Whether the row gets the red tag. */
fun Task.showsOverdue(today: LocalDate): Boolean =
    status == TaskStatus.Open && (overdue || dueDate?.let { it < today } ?: false)

/**
 * An open task from a day that is over. With auto-rollover off these stay where they are, and Today
 * has to show them for the user to decide.
 */
fun Task.isLeftFromBefore(today: LocalDate): Boolean {
    val planned = plannedDate
    return status == TaskStatus.Open && planned != null && planned < today
}

/** The tasks without a day, the newest first. */
fun List<Task>.inVault(): List<Task> =
    filter { it.status == TaskStatus.Open && it.plannedDate == null }
        .sortedByDescending { it.createdAt }

const val UPCOMING_DAYS = 7

/**
 * The [UPCOMING_DAYS] days after [today], also the free ones, and each later day that has a task.
 * Without those, a task planned further ahead would be nowhere to be found.
 */
fun List<Task>.upcoming(today: LocalDate): Map<LocalDate, List<Task>> {
    val planned = filter { it.status == TaskStatus.Open }
        .sortedWith(compareBy({ it.tier }, { it.rank }))
        .groupBy { it.plannedDate }
    val soon = (1..UPCOMING_DAYS).map { today.plus(it, DateTimeUnit.DAY) }
    val later = planned.keys.filterNotNull().filter { it > soon.last() }.sorted()
    return (soon + later).associateWith { planned[it].orEmpty() }
}
