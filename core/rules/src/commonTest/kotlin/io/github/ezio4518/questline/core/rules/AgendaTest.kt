package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Rank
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

class AgendaTest {
    private val thursday = LocalDate(2026, 12, 24)
    private val now = Now(
        Instant.parse("2026-12-24T10:00:00Z"),
        TimeZone.UTC,
        dayBoundary = LocalTime(4, 0)
    )

    private fun task(id: String, date: LocalDate?, time: String?) = Task(
        id = TaskId(id),
        title = "Gym",
        tier = Tier.SIDE,
        rank = Rank("n"),
        createdAt = now.instant,
        plannedDate = date,
        reminderTime = time?.let(LocalTime::parse)
    )

    private fun times(vararg tasks: Task, snoozed: Map<TaskId, Instant> = emptyMap()) =
        agenda(State(tasks = tasks.toList()), now, snoozed).map { it.at.toString() }

    @Test
    fun aReminderIsOnTheDayOfItsTask() {
        assertEquals(
            listOf("2026-12-24T07:00:00Z", "2026-12-25T07:00:00Z"),
            times(
                task("b", LocalDate(2026, 12, 25), "07:00"),
                task("a", thursday, "07:00"),
                task("noTime", thursday, null),
                task("inVault", null, "07:00")
            )
        )
    }

    @Test
    fun oneInTheNightIsAfterMidnight() {
        assertEquals(listOf("2026-12-25T01:00:00Z"), times(task("a", thursday, "01:00")))
        assertEquals(listOf("2026-12-24T04:00:00Z"), times(task("a", thursday, "04:00")))
    }

    @Test
    fun aClosedTaskIsQuiet() {
        val done = task("a", thursday, "19:00").copy(status = TaskStatus.Dropped(now.instant))
        assertEquals(emptyList(), times(done))
    }

    @Test
    fun aDayThatIsOverIsQuiet() {
        assertEquals(emptyList(), times(task("a", LocalDate(2026, 12, 23), "19:00")))
    }

    @Test
    fun aPushThatNeedsAnAnswerIsMarked() {
        val side = task("a", thursday, "19:00")
        fun asks(task: Task) = agenda(State(tasks = listOf(task)), now)
            .map { (it.notice as Notice.Reminder).pushAsks }.single()
        assertEquals(false, asks(side.copy(pushCount = 1)))
        assertEquals(true, asks(side.copy(pushCount = 2)))
        assertEquals(true, asks(side.copy(tier = Tier.MAIN)))
    }

    @Test
    fun snoozeMovesItUntilTheTaskGoesToAnotherDay() {
        val later = Instant.parse("2026-12-24T11:00:00Z")
        val snoozed = mapOf(TaskId("a") to later)
        assertEquals(
            listOf("2026-12-24T11:00:00Z"),
            times(task("a", thursday, "09:00"), snoozed = snoozed)
        )
        assertEquals(
            listOf("2026-12-25T09:00:00Z"),
            times(task("a", LocalDate(2026, 12, 25), "09:00"), snoozed = snoozed)
        )
    }

    /** At 02:30 the clocks jump to 03:30, so 02:30 doesn't exist on that day. */
    @Test
    fun aTimeThatTheClockSkipsStillRings() {
        val berlin = now.copy(zone = TimeZone.of("Europe/Berlin"))
        val planned = task("a", LocalDate(2027, 3, 27), "02:30")
        assertEquals(
            listOf("2027-03-28T01:30:00Z"),
            agenda(State(tasks = listOf(planned)), berlin).map { it.at.toString() }
        )
    }
}
