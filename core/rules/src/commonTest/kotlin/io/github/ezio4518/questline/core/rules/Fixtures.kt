package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant

/** A Thursday. */
internal val TODAY = LocalDate(2026, 12, 24)

internal val KOLKATA = TimeZone.of("Asia/Kolkata")

internal fun day(offset: Int): LocalDate = TODAY.plus(offset, DateTimeUnit.DAY)

/** 10:00 on the day that is [offset] days after [TODAY]. */
internal fun context(offset: Int = 0): RuleContext {
    var ids = 0
    val instant = day(offset).atTime(LocalTime(10, 0)).toInstant(KOLKATA)
    return RuleContext(Now(instant, KOLKATA, LocalTime(4, 0))) { "new-$offset-${++ids}" }
}

internal fun task(id: String, tier: Tier = Tier.SIDE, planned: LocalDate? = TODAY) = Task(
    id = TaskId(id),
    title = "Title of $id",
    tier = tier,
    rank = Rank("i"),
    createdAt = Instant.fromEpochSeconds(0),
    plannedDate = planned
)

internal fun State.task(id: String): Task = tasks.single { it.id == TaskId(id) }

/** The open tasks of one list from top to bottom, as the user sees them. */
internal fun State.ids(tier: Tier, date: LocalDate): List<String> =
    tasks.filter { it.tier == tier && it.plannedDate == date }.sortedBy { it.rank }
        .map { it.id.value }
