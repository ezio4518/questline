package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.DayRecord
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.PushEventId
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.TaskId
import kotlin.time.Instant

internal fun PushEvent.toEntity(now: Instant) = PushEventEntity(
    id = id.value,
    taskId = taskId.value,
    at = at,
    fromDate = fromDate,
    toDate = toDate,
    auto = auto,
    updatedAt = now
)

internal fun PushEventEntity.toModel() = PushEvent(
    id = PushEventId(id),
    taskId = TaskId(taskId),
    at = at,
    fromDate = fromDate,
    toDate = toDate,
    auto = auto
)

internal fun ChecklistItem.toEntity(now: Instant) = ChecklistItemEntity(
    id = id.value,
    taskId = taskId.value,
    title = title,
    rank = rank.value,
    done = done,
    updatedAt = now
)

internal fun ChecklistItemEntity.toModel() = ChecklistItem(
    id = ChecklistItemId(id),
    taskId = TaskId(taskId),
    title = title,
    rank = Rank(rank),
    done = done
)

internal fun DayState.toEntity() = DayStateEntity(
    lastRolloverDate,
    lastActiveDate,
    lastSweepDate,
    lastLockInDate,
    lastWrapUpDate
)

internal fun DayStateEntity.toModel() = DayState(
    lastRolloverDate,
    lastActiveDate,
    lastSweepDate,
    lastLockInDate,
    lastWrapUpDate
)

internal fun DayRecord.toEntity() = DayRecordEntity(date, mainTotal, mainDone)

internal fun DayRecordEntity.toModel() = DayRecord(date, mainTotal, mainDone)
