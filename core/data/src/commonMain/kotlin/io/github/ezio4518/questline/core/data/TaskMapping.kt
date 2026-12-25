package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek

internal fun Task.toEntity(now: Instant): TaskEntity {
    val done = status as? TaskStatus.Done
    return TaskEntity(
        id = id.value,
        title = title,
        tier = tier,
        rank = rank.value,
        plannedDate = plannedDate,
        dueDate = dueDate,
        reminderTime = reminderTime,
        notes = notes,
        estimateMin = estimateMin,
        repeatRule = repeatRule?.toText(),
        pushCount = pushCount,
        needsDecision = needsDecision,
        overdue = overdue,
        untouchedDays = untouchedDays,
        status = when (status) {
            TaskStatus.Open -> StoredStatus.OPEN
            is TaskStatus.Done -> StoredStatus.DONE
            is TaskStatus.Dropped -> StoredStatus.DROPPED
        },
        outcome = done?.outcome,
        closedAt = done?.at ?: (status as? TaskStatus.Dropped)?.at,
        repeatOf = repeatOf?.value,
        linkedEventId = linkedEventId?.value,
        source = source,
        sourceId = sourceId,
        createdAt = createdAt,
        updatedAt = now
    )
}

internal fun TaskEntity.toModel(): Task = Task(
    id = TaskId(id),
    title = title,
    tier = tier,
    rank = Rank(rank),
    createdAt = createdAt,
    plannedDate = plannedDate,
    dueDate = dueDate,
    reminderTime = reminderTime,
    notes = notes,
    estimateMin = estimateMin,
    repeatRule = repeatRule?.toRepeatRule(),
    pushCount = pushCount,
    status = when (status) {
        StoredStatus.OPEN -> TaskStatus.Open
        StoredStatus.DONE -> TaskStatus.Done(checkNotNull(closedAt), checkNotNull(outcome))
        StoredStatus.DROPPED -> TaskStatus.Dropped(checkNotNull(closedAt))
    },
    linkedEventId = linkedEventId?.let(::EventId),
    source = source,
    sourceId = sourceId,
    needsDecision = needsDecision,
    overdue = overdue,
    untouchedDays = untouchedDays,
    repeatOf = repeatOf?.let(::TaskId)
)

private fun RepeatRule.toText(): String = days.sorted().joinToString(",") { it.name }

private fun String.toRepeatRule() = RepeatRule(split(",").map(DayOfWeek::valueOf).toSet())
