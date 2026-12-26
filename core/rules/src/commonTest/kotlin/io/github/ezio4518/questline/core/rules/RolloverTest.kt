package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.DayRecord
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class RolloverTest {
    private val done = TaskStatus.Done(context().now.instant, Outcome.ON_TIME)

    /** The user was here on [TODAY], and that day is still open. */
    private fun usedToday(vararg tasks: Task) =
        State(tasks.toList(), day = DayState(lastRolloverDate = TODAY, lastActiveDate = TODAY))

    private fun State.alarm(offset: Int) = after(openDay(userIsHere = false, this, context(offset)))

    private fun State.open(offset: Int) = after(openDay(userIsHere = true, this, context(offset)))

    @Test
    fun unfinishedTasksComeToTheNextDay() {
        data class Row(val tier: Tier, val before: Int, val tierAfter: Tier, val after: Int)

        val table = listOf(
            Row(Tier.SIDE, 0, Tier.SIDE, 1),
            Row(Tier.SIDE, 1, Tier.MAIN, 2),
            Row(Tier.SIDE, 2, Tier.MAIN, 3),
            Row(Tier.MAIN, 0, Tier.MAIN, 1),
            Row(Tier.MAIN, 1, Tier.MAIN, 2),
            Row(Tier.MAIN, 2, Tier.MAIN, 3),
            Row(Tier.MAIN, 3, Tier.MAIN, 3),
            Row(Tier.BONUS, 0, Tier.BONUS, 0),
            Row(Tier.BONUS, 2, Tier.BONUS, 2)
        )
        for (row in table) {
            val state = usedToday(task("a", row.tier).copy(pushCount = row.before)).alarm(1)
            val task = state.task("a")

            assertEquals(day(1), task.plannedDate, "$row")
            assertEquals(row.tierAfter, task.tier, "$row")
            assertEquals(row.after, task.pushCount, "$row")
            assertEquals(row.tier == Tier.MAIN, task.overdue, "$row")
            assertEquals(row.after == 3, task.needsDecision, "$row")
        }
    }

    @Test
    fun aTaskThatASyncBringsLateComesAlongWithoutClosingTheDayAgain() {
        val opened = usedToday(task("a", Tier.MAIN).copy(status = done)).alarm(1)
        assertEquals(listOf(DayRecord(TODAY, 1, 1)), opened.records)

        val synced = opened.copy(tasks = opened.tasks + task("late", Tier.MAIN)).open(1)

        assertEquals(day(1), synced.task("late").plannedDate)
        assertEquals(1, synced.task("late").pushCount)
        assertEquals(opened.records, synced.records)
        assertEquals(synced, synced.open(1))
    }

    @Test
    fun aRolloverRunsOnceADayHoweverOftenItIsCalled() {
        val first = usedToday(task("a")).alarm(1)

        assertEquals(emptyList(), openDay(userIsHere = false, first, context(1)))
        val opened = first.open(1)
        assertEquals(first.tasks, opened.tasks)
        assertEquals(first.pushes, opened.pushes)
        assertEquals(emptyList(), openDay(userIsHere = true, opened, context(1)))
        assertEquals(1, opened.task("a").pushCount)
    }

    @Test
    fun rolledTasksLandAboveThePlannedOnesAndKeepTheirOrder() {
        val state = usedToday(
            task("main1", Tier.MAIN).copy(rank = Rank("a")),
            task("main2", Tier.MAIN).copy(rank = Rank("b")),
            task("twice").copy(pushCount = 1),
            task("plannedMain", Tier.MAIN, day(1)),
            task("side1").copy(rank = Rank("a")),
            task("side2").copy(rank = Rank("b")),
            task("plannedSide", planned = day(1))
        ).alarm(1)

        assertEquals(
            listOf("main1", "main2", "twice", "plannedMain"),
            state.ids(Tier.MAIN, day(1))
        )
        assertEquals(listOf("side1", "side2", "plannedSide"), state.ids(Tier.SIDE, day(1)))
    }

    @Test
    fun rolledTasksStayAboveRepeatingOnes() {
        val daily = task("daily").copy(repeatRule = RepeatRule(DayOfWeek.entries.toSet()))

        val state = usedToday(daily, task("rolled").copy(rank = Rank("z"))).alarm(1)

        assertEquals(listOf("rolled", "daily"), state.ids(Tier.SIDE, day(1)))
    }

    @Test
    fun theHistorySaysThatTheDayDidIt() {
        val push = usedToday(task("a")).alarm(1).pushes.single()

        assertTrue(push.auto)
        assertEquals(TODAY to day(1), push.fromDate to push.toDate)
    }

    @Test
    fun theThirdPushAlertsTheUser() {
        val state = usedToday(task("a", Tier.MAIN).copy(pushCount = 2))

        val effects = openDay(userIsHere = false, state, context(1))

        assertEquals(listOf<Effect>(AskFinalBoss(TaskId("a"))), effects.shown())
    }

    @Test
    fun bonusGoesToTheVaultAfterThreeUntouchedDays() {
        var state = usedToday(task("a", Tier.BONUS))
        val plannedAfter = mutableListOf<LocalDate?>()
        for (offset in 1..3) {
            state = state.open(offset)
            plannedAfter += state.task("a").plannedDate
        }

        assertEquals(listOf(day(1), day(2), null), plannedAfter)
        assertEquals(0, state.task("a").untouchedDays)
        assertEquals(emptyList(), state.pushes)
    }

    @Test
    fun aRepeatingTaskStartsEachDayFresh() {
        val daily = task("a", Tier.MAIN).copy(repeatRule = RepeatRule(DayOfWeek.entries.toSet()))
        var state = usedToday(daily)
        for (offset in 1..5) state = state.open(offset)

        val task = state.task("a")
        assertEquals(day(5), task.plannedDate)
        assertEquals(0, task.pushCount)
        assertFalse(task.overdue)
    }

    @Test
    fun doneDroppedLaterAndVaultTasksStayWhereTheyAre() {
        val tasks = listOf(
            task("done").copy(status = done),
            task("dropped").copy(status = TaskStatus.Dropped(Instant.fromEpochSeconds(0))),
            task("later", planned = day(4)),
            task("vault", planned = null)
        )

        assertEquals(tasks, usedToday(*tasks.toTypedArray()).alarm(1).tasks)
    }

    @Test
    fun aWeekAwayPushesOnce() {
        var state = usedToday(task("a"))
        for (offset in 1..7) state = state.alarm(offset)
        assertEquals(1, state.task("a").pushCount, "the alarm waits from the second day on")

        val effects = openDay(userIsHere = true, state, context(8))
        state = state.after(effects)

        assertEquals(2, state.task("a").pushCount)
        assertEquals(day(8), state.task("a").plannedDate)
        assertEquals(1, effects.shown().size)
    }

    @Test
    fun catchUpNeedsTwoMissedDays() {
        for ((offset, shows) in mapOf(1 to false, 2 to false, 3 to true, 4 to true)) {
            val effects = openDay(userIsHere = true, usedToday(task("a")), context(offset))

            assertEquals(shows, effects.any { it is ShowCatchUp }, "back after $offset days")
            assertEquals(1, usedToday(task("a")).after(effects).task("a").pushCount)
        }
    }

    @Test
    fun catchUpGroupsTasksByTheirDay() {
        val state = usedToday(task("a"), task("b", planned = day(2)), task("c", Tier.MAIN))

        val catchUp = openDay(true, state, context(4)).filterIsInstance<ShowCatchUp>().single()

        assertEquals(
            listOf(
                TODAY to listOf(TaskId("c"), TaskId("a")),
                day(2) to listOf(TaskId("b"))
            ),
            catchUp.tasksByDay.toList()
        )
    }

    @Test
    fun aRestoredPhoneCatchesUpOnce() {
        val state = State(listOf(task("a")))

        val effects = openDay(userIsHere = true, state, context(9))

        assertEquals(1, state.after(effects).task("a").pushCount)
        assertTrue(effects.any { it is ShowCatchUp })
        assertEquals(emptyList(), openDay(userIsHere = false, state, context(9)))
    }

    @Test
    fun theFirstOpeningOnlyRemembersTheDay() {
        val effects = openDay(userIsHere = true, State(), context())

        assertEquals(listOf<Effect>(SaveDay(DayState(TODAY, TODAY))), effects)
    }

    @Test
    fun flyingWestDoesNotRunTheDayAgain() {
        val state = usedToday(task("a")).open(1)

        assertEquals(state, state.open(0))
    }

    @Test
    fun aClosedDayKeepsItsMainQuestScore() {
        val state = usedToday(
            task("done", Tier.MAIN).copy(status = done),
            task("open", Tier.MAIN),
            task("dropped", Tier.MAIN)
                .copy(status = TaskStatus.Dropped(Instant.fromEpochSeconds(0))),
            task("side").copy(status = done)
        ).alarm(1)

        assertEquals(listOf(DayRecord(TODAY, mainTotal = 2, mainDone = 1)), state.records)
    }

    @Test
    fun autoRolloverCanBeSwitchedOff() {
        val task = task("a")
        val state = usedToday(task).copy(settings = Settings(autoRollover = false)).alarm(1)

        assertEquals(listOf(task), state.tasks)
        assertEquals(day(1), state.day.lastRolloverDate)
    }

    @Test
    fun withoutEscalationTasksStillMove() {
        val state = usedToday(task("a", Tier.MAIN).copy(pushCount = 2))
            .copy(settings = Settings(escalation = false)).alarm(1)

        assertEquals(day(1), state.task("a").plannedDate)
        assertEquals(2, state.task("a").pushCount)
        assertNull(openDay(false, state, context(1)).firstOrNull())
    }

    @Test
    fun finalBossStopsAskingOnceEscalationIsOff() {
        val waiting = task("a", Tier.MAIN).copy(pushCount = 3, needsDecision = true)
        val state = usedToday(waiting).copy(settings = Settings(escalation = false))

        val effects = openDay(userIsHere = false, state, context(1))

        assertEquals(emptyList(), effects.shown())
        assertFalse(state.after(effects).task("a").needsDecision)
        val pushed = state.after(push(waiting, confirmed = true, state, context()))
        assertEquals(day(1), pushed.task("a").plannedDate)
    }

    private fun List<Effect>.shown() = filterIsInstance<Effect.Show>()
}
