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
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

class DecideTest {
    private val openedToday = DayState(lastRolloverDate = TODAY, lastActiveDate = TODAY)

    private fun state(vararg tasks: Task) = State(tasks.toList(), day = openedToday)

    private fun State.run(command: Command, offset: Int = 0) =
        after(decide(this, command, context(offset)))

    private fun State.shownBy(command: Command) =
        decide(this, command, context()).filterIsInstance<Effect.Show>()

    private val a = TaskId("a")
    private val finalBoss = task("a", Tier.MAIN)
        .copy(pushCount = 3, needsDecision = true, overdue = true)

    /** The outcome table of the product spec, section 5. */
    @Test
    fun theOutcomeComparesWithTheDueDate() {
        val table = mapOf(
            null to Outcome.ON_TIME,
            day(1) to Outcome.EARLY,
            TODAY to Outcome.ON_TIME,
            day(-1) to Outcome.LATE
        )
        for ((due, expected) in table) {
            val state = state(task("a").copy(dueDate = due))
            val effects = decide(state, Command.Complete(a), context())

            assertTrue(CelebrateDone(a, expected, doneToday = 1) in effects, "due $due")
            assertEquals(
                TaskStatus.Done(context().now.instant, expected),
                state.after(effects).task("a").status
            )
        }
    }

    @Test
    fun quickAddLandsAtTheBottomOfSideQuest() {
        val state = state(task("a")).run(
            Command.Add(parseQuickAdd("gym 7am 30m", TODAY).toNewTask())
        )

        assertEquals(listOf("a", "new-0-1"), state.ids(Tier.SIDE, TODAY))
        val gym = state.task("new-0-1")
        assertEquals("gym", gym.title)
        assertEquals(LocalTime(7, 0), gym.reminderTime)
        assertEquals(30, gym.estimateMin)
    }

    @Test
    fun aWrongTaskIsRefusedAndNotACrash() {
        val table = mapOf(
            NewTask(TaskDetails(" "), TODAY) to Refusal.TITLE_BLANK,
            NewTask(TaskDetails("x".repeat(141)), TODAY) to Refusal.TITLE_TOO_LONG,
            NewTask(TaskDetails("a", estimateMin = 4), null) to Refusal.ESTIMATE_OUT_OF_RANGE,
            NewTask(TaskDetails("a", estimateMin = 481), null) to Refusal.ESTIMATE_OUT_OF_RANGE,
            NewTask(TaskDetails("a"), day(-1)) to Refusal.DATE_IN_PAST
        )
        for ((new, reason) in table) {
            assertEquals(
                listOf<Effect>(Refuse(reason)),
                decide(state(), Command.Add(new), context())
            )
        }
        assertEquals(
            listOf<Effect>(Refuse(Refusal.TITLE_BLANK)),
            decide(state(task("a")), Command.Edit(a) { TaskDetails("") }, context())
        )
    }

    @Test
    fun eachFinalBossChoiceEndsTheQuestion() {
        val today = state(finalBoss, task("b", Tier.MAIN).copy(rank = Rank("a")))
            .run(Command.DoItToday(a))
        assertEquals(listOf("a", "b"), today.ids(Tier.MAIN, TODAY))
        assertEquals(3, today.task("a").pushCount)

        val picked = state(finalBoss).run(Command.PickDate(a, day(3)))
        assertEquals(day(3), picked.task("a").plannedDate)
        assertEquals(0, picked.task("a").pushCount)
        assertEquals(Tier.MAIN, picked.task("a").tier)

        val vault = state(finalBoss).run(Command.SendToVault(a))
        assertNull(vault.task("a").plannedDate)
        assertEquals(0, vault.task("a").pushCount)

        val dropped = state(finalBoss).run(Command.LetGo(a))
        assertEquals(TaskStatus.Dropped(context().now.instant), dropped.task("a").status)

        for (state in listOf(today, picked, vault, dropped)) {
            assertFalse(state.task("a").needsDecision)
        }
        assertFalse(picked.task("a").overdue)
        assertFalse(vault.task("a").overdue)
    }

    @Test
    fun finalBossCanNotBeDodged() {
        val moves = listOf(Command.Push(a, confirmed = true), Command.Move(a, Tier.BONUS, null))
        for (command in moves) {
            assertEquals(listOf<Effect>(AskFinalBoss(a)), state(finalBoss).shownBy(command))
            assertEquals(TODAY, state(finalBoss).run(command).task("a").plannedDate)
        }
    }

    @Test
    fun aTaskKeptForTodayAsksAgainOnTheNextPush() {
        val kept = state(finalBoss).run(Command.DoItToday(a))

        assertEquals(listOf<Effect>(AskFinalBoss(a)), kept.shownBy(Command.Push(a)))
        assertEquals(emptyList(), decide(kept, Command.DoItToday(a), context()))
    }

    @Test
    fun theVaultComesBackAsSideQuest() {
        val state = state(task("b"), task("a", Tier.MAIN, planned = null))
            .run(Command.PickDate(a, TODAY))

        assertEquals(listOf("b", "a"), state.ids(Tier.SIDE, TODAY))
        assertEquals(
            listOf<Effect>(Refuse(Refusal.DATE_IN_PAST)),
            state.shownBy(Command.PickDate(a, day(-1)))
        )
    }

    @Test
    fun cleanSweepShowsOnceADay() {
        val main = task("a", Tier.MAIN)
        val both = state(main, main.copy(id = TaskId("b"), rank = Rank("a")), task("side"))
        assertFalse(both.shownBy(Command.Complete(a)).any { it is CelebrateCleanSweep })

        val oneLeft = both.run(Command.Complete(TaskId("b")))
        assertTrue(CelebrateCleanSweep(mainCount = 2) in oneLeft.shownBy(Command.Complete(a)))

        val again = oneLeft.run(Command.Complete(a)).run(Command.Reopen(a))
        assertFalse(again.shownBy(Command.Complete(a)).any { it is CelebrateCleanSweep })
    }

    @Test
    fun aTaskDoneAheadDoesNotSweepItsDay() {
        val ahead = state(task("a", Tier.MAIN, day(1))).run(Command.Complete(a))
            .run(Command.OpenApp, 1)
        assertEquals(DayRecord(day(1), 0, 0), ahead.tasks.dayRecord(day(1), context(1).now))
        assertEquals(emptyList(), ahead.run(Command.OpenApp, 2).records)

        val onItsDay = state(task("a", Tier.MAIN, day(1))).run(Command.OpenApp, 1)
            .run(Command.Complete(a), 1)
        assertEquals(DayRecord(day(1), 1, 1), onItsDay.tasks.dayRecord(day(1), context(1).now))
    }

    @Test
    fun aSideQuestDoesNotSweep() {
        val shown = state(task("a")).shownBy(Command.Complete(a))

        assertFalse(shown.any { it is CelebrateCleanSweep })
    }

    @Test
    fun aRepeatingTaskLeavesTheNextOne() {
        val mondays = task("a", planned = day(-3))
            .copy(repeatRule = RepeatRule(setOf(DayOfWeek.MONDAY)))
        val done = state(mondays).run(Command.Complete(a))

        val next = done.task("new-0-1")
        assertEquals(day(4), next.plannedDate)
        assertEquals(TaskStatus.Open, next.status)
        assertEquals(a, next.repeatOf)

        val reopened = done.run(Command.Reopen(a))
        assertEquals(listOf("a"), reopened.tasks.map { it.id.value })
        assertEquals(TODAY, reopened.task("a").plannedDate)
        assertEquals(TaskStatus.Open, reopened.task("a").status)
    }

    @Test
    fun theNextRepeatIsNeverInThePast() {
        val old = task("a", planned = day(-10))
            .copy(repeatRule = RepeatRule(setOf(DayOfWeek.MONDAY)))

        assertEquals(day(4), state(old).run(Command.Complete(a)).task("new-0-1").plannedDate)
    }

    @Test
    fun reopeningAnOldRepeatDoesNotStartASecondSeries() {
        val daily = task("a").copy(repeatRule = RepeatRule(DayOfWeek.entries.toSet()))
        val twoDone = state(daily).run(Command.Complete(a))
            .run(Command.Complete(TaskId("new-0-1")), 1)

        val reopened = twoDone.run(Command.Reopen(a), 1)

        assertEquals(TaskStatus.Open, reopened.task("a").status)
        val series = reopened.tasks.filter {
            it.status == TaskStatus.Open && it.repeatRule != null
        }
        assertEquals(listOf("new-1-1"), series.map { it.id.value })
    }

    @Test
    fun deletingAFinishedRepeatDoesNotCutTheSeries() {
        val daily = task("a").copy(repeatRule = RepeatRule(DayOfWeek.entries.toSet()))
        val twoDone = state(daily).run(Command.Complete(a))
            .run(Command.Complete(TaskId("new-0-1")), 1)

        val state = twoDone.run(Command.Delete(TaskId("new-0-1")), 1).run(Command.Reopen(a), 1)

        assertEquals(1, state.tasks.count { it.status == TaskStatus.Open })
    }

    @Test
    fun aDragChangesTierAndPlace() {
        val state = state(
            task("a").copy(rank = Rank("a")),
            task("b", Tier.MAIN).copy(rank = Rank("a")),
            task("c", Tier.MAIN).copy(rank = Rank("b"))
        )
        val table = mapOf(
            null to listOf("a", "b", "c"),
            "b" to listOf("b", "a", "c"),
            "c" to listOf("b", "c", "a")
        )
        for ((below, expected) in table) {
            val moved = state.run(Command.Move(a, Tier.MAIN, below?.let(::TaskId)))
            assertEquals(expected, moved.ids(Tier.MAIN, TODAY), "below $below")
        }
    }

    @Test
    fun aDragBetweenEqualRanksStillWorks() {
        // Two phones can give two tasks the same rank before they sync.
        val state = state(task("a").copy(rank = Rank("z")), task("b"), task("c"))

        val moved = state.run(Command.Move(a, Tier.SIDE, TaskId("b")))

        assertTrue(moved.task("a").rank > moved.task("b").rank)
    }

    @Test
    fun bonusFreezesTheCountUntilTheTaskLeavesIt() {
        val twice = state(task("a", Tier.MAIN).copy(pushCount = 2, overdue = true))

        val inBonus = twice.run(Command.Move(a, Tier.BONUS, null))
        assertEquals(2, inBonus.task("a").pushCount)
        assertFalse(inBonus.task("a").overdue)

        assertEquals(0, inBonus.run(Command.Move(a, Tier.SIDE, null)).task("a").pushCount)
        assertEquals(2, twice.run(Command.Move(a, Tier.SIDE, null)).task("a").pushCount)
    }

    @Test
    fun anEditCountsAsTouchingABonusTask() {
        val state = state(task("a", Tier.BONUS).copy(untouchedDays = 2, notes = "old"))
            .run(Command.Edit(a) { TaskDetails("New title") })

        assertEquals("New title", state.task("a").title)
        assertNull(state.task("a").notes)
        assertEquals(0, state.task("a").untouchedDays)
    }

    @Test
    fun aTaskThatStartsToRepeatLosesItsCount() {
        val daily = RepeatRule(DayOfWeek.entries.toSet())
        val state = state(finalBoss).run(Command.Edit(a) { TaskDetails("a", repeatRule = daily) })

        assertEquals(0, state.task("a").pushCount)
        assertFalse(state.task("a").needsDecision)
    }

    @Test
    fun aDuplicateStartsFresh() {
        val state = state(finalBoss.copy(notes = "n")).run(Command.Duplicate(a))

        val copy = state.task("new-0-1")
        assertEquals("Title of a" to "n", copy.title to copy.notes)
        assertEquals(0, copy.pushCount)
        assertEquals(listOf("a", "new-0-1"), state.ids(Tier.MAIN, TODAY))
    }

    @Test
    fun catchUpCanSendEverythingToTheVault() {
        val ids = listOf(a, TaskId("b"), TaskId("gone"))
        val state = state(finalBoss, task("b")).run(Command.SendAllToVault(ids))

        assertEquals(listOf(null, null), state.tasks.map { it.plannedDate })
        assertEquals(listOf(0, 0), state.tasks.map { it.pushCount })
    }

    @Test
    fun aLateTapOnAClosedOrMissingTaskDoesNothing() {
        val dropped = TaskStatus.Dropped(context().now.instant)
        val commands = listOf(
            Command.Complete(a),
            Command.Push(a),
            Command.SendToVault(a),
            Command.LetGo(a),
            Command.Reopen(a)
        )
        for (command in commands) {
            assertEquals(emptyList(), decide(state(), command, context()), "$command, gone")
            val closed = state(task("a").copy(status = dropped))
            assertEquals(emptyList(), decide(closed, command, context()), "$command, dropped")
        }
    }

    @Test
    fun deleteRemovesTheTask() {
        assertEquals(emptyList(), state(task("a")).run(Command.Delete(a)).tasks)
    }

    @Test
    fun finishingAnOldTaskDoesNotRewriteItsDay() {
        val missed = state(task("a", Tier.MAIN)).copy(settings = Settings(autoRollover = false))
            .run(Command.OpenApp, 1)

        val finishedLate = missed.run(Command.Complete(a), 1).run(Command.StartDay, 2)

        assertEquals(listOf(DayRecord(TODAY, mainTotal = 1, mainDone = 0)), finishedLate.records)
    }

    @Test
    fun moveAllToTodayTakesOnlyWhatIsLeftBehind() {
        val state = state(task("a"), task("b").copy(plannedDate = day(3)))
            .run(Command.MoveAllToToday(listOf(a, TaskId("b"), TaskId("gone"))), 2)

        assertEquals(day(2), state.task("a").plannedDate)
        assertEquals(0, state.task("a").pushCount)
        assertEquals(day(3), state.task("b").plannedDate)
    }

    @Test
    fun aTapOnANotificationCountsAsBeingHere() {
        // The app stays closed on the second day, and the user only pushes a reminder.
        val state = state(task("a"), task("b")).run(Command.StartDay, 1)
            .run(Command.Push(a, confirmed = true), 1)
        assertEquals(day(1), state.day.lastActiveDate)

        assertEquals(day(2), state.run(Command.StartDay, 2).task("b").plannedDate)
    }

    @Test
    fun aTapBeforeTheDayIsOpenKeepsTheGap() {
        val state = state(task("a"), task("b")).run(Command.Push(a), 3)

        assertEquals(TODAY, state.day.lastActiveDate)
        assertTrue(decide(state, Command.OpenApp, context(3)).any { it is ShowCatchUp })
    }

    @Test
    fun theDayCommandsReachTheRollover() {
        val state = state(task("a"))

        assertEquals(day(1), state.run(Command.StartDay, 1).task("a").plannedDate)
        assertEquals(TODAY, state.run(Command.StartDay, 2).task("a").plannedDate)
        assertEquals(day(2), state.run(Command.OpenApp, 2).task("a").plannedDate)
    }
}
