package io.github.ezio4518.questline.feature.rituals

import io.github.ezio4518.questline.core.data.Snapshot
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.State
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

/** One day with something in every section of both rituals: Thursday 24 December, 10 pm. */
internal fun sampleDay(): Snapshot {
    val now = Now(Instant.parse("2026-12-24T22:00:00Z"), TimeZone.UTC, LocalTime(4, 0))
    val tomorrow = now.today.plus(1, DateTimeUnit.DAY)
    fun task(rank: Char, title: String, tier: Tier) = Task(
        id = TaskId(title),
        title = title,
        tier = tier,
        rank = Rank(rank.toString()),
        createdAt = now.instant - 48.hours,
        plannedDate = now.today
    )
    val done = TaskStatus.Done(now.instant - 3.hours, Outcome.ON_TIME)
    return Snapshot(
        State(
            tasks = listOf(
                task('a', "Submit visa form", Tier.MAIN).copy(pushCount = 2, overdue = true),
                task('b', "Finish Q4 planning doc", Tier.MAIN).copy(estimateMin = 90),
                task('c', "Reply to CA about taxes", Tier.SIDE)
                    .copy(pushCount = 1, estimateMin = 15),
                task('d', "Book cab for airport run", Tier.SIDE),
                task('e', "Pay electricity bill", Tier.MAIN).copy(status = done),
                task('f', "Order protein and creatine", Tier.BONUS),
                task('g', "Fly to Goa", Tier.MAIN).copy(plannedDate = tomorrow)
            )
        ),
        now
    )
}
