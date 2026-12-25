package io.github.ezio4518.questline.feature.components

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.showsOverdue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * What a row shows. It is smaller than [Task], so a change that nobody sees doesn't draw the row
 * again.
 *
 * @property outcome null while the task is open.
 */
@Immutable
data class TaskRowState(
    val id: TaskId,
    val title: String,
    val tier: Tier,
    val pushCount: Int = 0,
    val overdue: Boolean = false,
    val reminderTime: LocalTime? = null,
    val estimateMin: Int? = null,
    val outcome: Outcome? = null,
    val place: Place = if (outcome == null) Place.TODAY else Place.DONE
) {
    val isDone: Boolean get() = outcome != null

    internal val hasBadges: Boolean
        get() = isDone || overdue || pushCount > 0 || hasPlan

    private val hasPlan: Boolean get() = reminderTime != null || estimateMin != null
}

fun Task.toRowState(today: LocalDate): TaskRowState = TaskRowState(
    id = id,
    title = title,
    tier = tier,
    pushCount = pushCount,
    overdue = showsOverdue(today),
    reminderTime = reminderTime,
    estimateMin = estimateMin,
    outcome = (status as? TaskStatus.Done)?.outcome,
    place = place(today)
)

private fun Task.place(today: LocalDate): Place {
    val planned = plannedDate
    return when {
        status != TaskStatus.Open -> Place.DONE
        planned == null -> Place.VAULT
        planned > today -> Place.UPCOMING
        else -> Place.TODAY
    }
}
