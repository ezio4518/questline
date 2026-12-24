package io.github.ezio4518.questline.core.model

import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/**
 * One line of a task's push history. Lines are only ever added, so the history stays whole when
 * [Task.pushCount] goes back to 0.
 *
 * @property auto true when the day rollover pushed the task, false when the user did.
 */
data class PushEvent(
    val id: PushEventId,
    val taskId: TaskId,
    val at: Instant,
    val fromDate: LocalDate,
    val toDate: LocalDate,
    val auto: Boolean
) {
    init {
        require(toDate > fromDate) { "A push must move to a later day, got $fromDate to $toDate" }
    }
}
