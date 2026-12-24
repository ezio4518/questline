package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.LocalDate

/** The open tasks of one tier, from top to bottom. */
fun List<Task>.openIn(tier: Tier, date: LocalDate): List<Task> =
    filter { it.status == TaskStatus.Open && it.tier == tier && it.plannedDate == date }
        .sortedBy { it.rank }

/** Shows "Main Quest is stacked. Cut one?". It never blocks anything. */
fun mainQuestIsStacked(tasks: List<Task>, today: LocalDate, settings: Settings): Boolean =
    tasks.openIn(Tier.MAIN, today).size > settings.mainQuestCap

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
