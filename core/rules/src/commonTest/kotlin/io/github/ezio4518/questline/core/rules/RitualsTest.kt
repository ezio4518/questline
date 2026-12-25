package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class RitualsTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    private fun at(time: String) =
        Now(Instant.parse("2026-12-${time}Z"), TimeZone.UTC, dayBoundary = LocalTime(4, 0))

    private fun task(id: String, tier: Tier = Tier.SIDE, date: LocalDate? = today) = Task(
        id = TaskId(id),
        title = id,
        tier = tier,
        rank = Rank("n"),
        createdAt = Instant.parse("2026-12-20T10:00:00Z"),
        plannedDate = date
    )

    private fun state(vararg tasks: Task, day: DayState = DayState(lastRolloverDate = today)) =
        State(tasks = tasks.toList(), day = day)

    @Test
    fun eachRitualHasItsTime() {
        val expected = mapOf(
            "24T04:00:00" to Ritual.LOCK_IN,
            "24T12:59:00" to Ritual.LOCK_IN,
            "24T13:00:00" to null,
            "24T20:29:00" to null,
            "24T20:30:00" to Ritual.WRAP_UP,
            "25T03:59:00" to Ritual.WRAP_UP
        )
        assertEquals(
            expected,
            expected.mapValues { (time, _) ->
                ritualFor(state(task("a")), at(time))
            }
        )
    }

    @Test
    fun aBedtimeAfterMidnightMovesTheEvening() {
        val late = state(task("a")).copy(settings = Settings(sleep = LocalTime(1, 30)))
        assertEquals(null, ritualFor(late, at("24T22:29:00")))
        assertEquals(Ritual.WRAP_UP, ritualFor(late, at("24T22:30:00")))
    }

    @Test
    fun aRitualIsOverOnceItIsDone() {
        for ((ritual, time) in mapOf(
            Ritual.LOCK_IN to "24T08:00:00",
            Ritual.WRAP_UP to "24T22:00:00"
        )) {
            val before = state(task("a"))
            val context = RuleContext(at(time)) { "new" }
            val after = before.after(decide(before, Command.FinishRitual(ritual, 20), context))
            assertEquals(ritual, ritualFor(before, at(time)))
            assertEquals(null, ritualFor(after, at(time)))
        }
    }

    @Test
    fun anEmptyDayHasNoRitual() {
        val now = at("24T22:00:00")
        assertEquals(null, ritualFor(state(task("a", date = null)), at("24T08:00:00")))
        assertEquals(null, ritualFor(state(), now))
        val done = task("a").copy(status = TaskStatus.Done(now.instant, Outcome.ON_TIME))
        assertEquals(Ritual.WRAP_UP, ritualFor(state(done), now))
    }

    @Test
    fun carriedOverIsWhatAnEarlierDayLeft() {
        val tasks = listOf(
            task("new"),
            task("pushed").copy(pushCount = 1),
            task("main", Tier.MAIN).copy(overdue = true),
            task("boss", Tier.MAIN).copy(pushCount = 3, needsDecision = true),
            task("bonus", Tier.BONUS, yesterday),
            task("left", date = yesterday),
            task("later", date = LocalDate(2026, 12, 25)).copy(pushCount = 1)
        )
        assertEquals(listOf("main", "left", "pushed"), tasks.carriedOver(today).map { it.id.value })
    }

    @Test
    fun theNightGoesFromSleepToWake() {
        val times = listOf("24T06:59:00", "24T07:00:00", "24T23:29:00", "24T23:30:00")
        assertEquals(listOf(true, false, false, true), times.map { at(it).isNight(Settings()) })
        val nightShift = Settings(wake = LocalTime(16, 0), sleep = LocalTime(8, 0))
        val shift = listOf("24T07:59:00", "24T08:00:00", "24T15:59:00", "24T16:00:00")
        assertEquals(listOf(false, true, true, false), shift.map { at(it).isNight(nightShift) })
    }

    @Test
    fun mainTomorrowIsAPushAndStillCounts() {
        fun pushed(count: Int): Task {
            val before = state(task("a").copy(pushCount = count))
            val command = Command.Push(TaskId("a"), toMain = true)
            val context = RuleContext(at("24T22:00:00")) { "new" }
            return before.after(decide(before, command, context)).tasks.single()
        }
        assertEquals(Tier.MAIN to 1, pushed(0).let { it.tier to it.pushCount })
        assertEquals(LocalDate(2026, 12, 25), pushed(0).plannedDate)
        assertEquals(true, pushed(2).needsDecision)
        assertEquals(today, pushed(2).plannedDate)
    }
}
