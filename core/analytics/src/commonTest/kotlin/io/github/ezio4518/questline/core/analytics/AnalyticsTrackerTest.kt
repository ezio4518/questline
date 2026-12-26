package io.github.ezio4518.questline.core.analytics

import io.github.ezio4518.questline.core.data.CalendarState
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.PanelProblem
import io.github.ezio4518.questline.core.model.PhoneBrand
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.model.WordingMode
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsTrackerTest {
    private val clock = FakeClock(Instant.parse("2026-12-24T10:00:00Z"))
    private val settings = InMemorySettingsRepository()
    private val tracked = mutableListOf<String>()
    private lateinit var quests: Quests
    private lateinit var tracker: AnalyticsTracker

    private fun runTracked(test: suspend TestScope.() -> Unit) = runTest {
        quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock, settings = settings)
        tracker = AnalyticsTracker(quests, settings) { tracked += it.toString() }
        tracker.startIn(backgroundScope)
        runCurrent()
        send(Command.OpenApp)
        test()
    }

    private suspend fun TestScope.send(command: Command) {
        quests.send(command)
        runCurrent()
    }

    private suspend fun TestScope.add(typed: String): Task {
        val snapshot = quests.snapshots.first()
        send(Command.Add(parseQuickAdd(typed, snapshot.now.today).toNewTask()))
        return quests.snapshots.first().state.tasks.last()
    }

    private suspend fun TestScope.trackedBy(command: Command): List<String> {
        tracked.clear()
        send(command)
        return tracked.toList()
    }

    @Test
    fun anAddedTaskIsCountedWithoutItsTitle() = runTracked {
        add("Submit visa form 9am !")

        assertEquals(
            listOf("task_created {surface=app, tier=main, parsed_tokens_count=2}"),
            tracked
        )
    }

    @Test
    fun theLastMainTaskAlsoSweeps() = runTracked {
        val task = add("Gym !")

        assertEquals(
            listOf(
                "task_completed {surface=app, outcome=on_time, tier=main, push_count=0}",
                "clean_sweep {main_count=1}"
            ),
            trackedBy(Command.Complete(task.id))
        )
    }

    @Test
    fun aRitualIsCountedWithItsTime() = runTracked {
        assertEquals(
            listOf("ritual_completed {ritual=lock_in, duration_s=40}"),
            trackedBy(Command.FinishRitual(Ritual.LOCK_IN, seconds = 40))
        )
    }

    @Test
    fun aPageOfTheFirstStartIsCountedAsDoneOrSkipped() = runTracked {
        tracker.introStepLeft(IntroStep.PHONE, isDone = true)
        tracker.introStepLeft(IntroStep.FIRST_TASK, isDone = false)

        assertEquals(
            listOf(
                "onboarding_step {step=phone, action=done}",
                "onboarding_step {step=first_task, action=skipped}"
            ),
            tracked
        )
    }

    @Test
    fun aPushThatOnlyAsksIsNoPush() = runTracked {
        val task = add("Gym !")

        assertEquals(emptyList(), trackedBy(Command.Push(task.id)))
        assertEquals(
            listOf("task_pushed {surface=app, tier=main, push_count_after=1}"),
            trackedBy(Command.Push(task.id, confirmed = true))
        )
    }

    @Test
    fun theNightPushesUpToTheThirdTimeAndTheChoiceIsCountedToo() = runTracked {
        val task = add("Gym")
        tracked.clear()

        repeat(3) {
            clock.instant += 1.days
            send(Command.OpenApp)
        }

        val pushes = tracked.filter { it.startsWith("task_pushed") }
        assertEquals(
            listOf(
                "task_pushed {surface=rollover, tier=side, push_count_after=1}",
                "task_pushed {surface=rollover, tier=side, push_count_after=2}",
                "task_pushed {surface=rollover, tier=main, push_count_after=3}"
            ),
            pushes
        )
        assertEquals(
            listOf("final_boss_resolved {choice=vault}"),
            trackedBy(Command.SendToVault(task.id))
        )
    }

    @Test
    fun aDayWithAMainTaskIsClosed() = runTracked {
        add("Gym !")
        clock.instant += 1.days

        val closed = trackedBy(Command.OpenApp).filter { it.startsWith("day_closed") }

        assertEquals(listOf("day_closed {main_total=1, main_done=0}"), closed)
    }

    @Test
    fun aMoveSaysWhetherItCrossedTheDivider() = runTracked {
        val task = add("Gym")

        assertEquals(
            listOf("task_reordered {surface=app, crossed_divider=true}"),
            trackedBy(Command.Move(task.id, Tier.MAIN, below = null))
        )
        assertEquals(emptyList(), trackedBy(Command.SendToVault(task.id)))
    }

    @Test
    fun nothingIsTrackedAfterTheUserSaysNo() = runTracked {
        settings.update { it.copy(wording = WordingMode.CLASSIC) }
        runCurrent()
        assertEquals(listOf("wording_mode_changed {mode=classic}"), tracked)

        settings.update { it.copy(shareUsage = false, wording = WordingMode.GEN_Z) }
        add("Gym")

        assertEquals(1, tracked.size)
    }

    @Test
    fun aProblemOfThePanelNamesTheBrandOnly() = runTracked {
        tracker.panelHasProblem(PanelProblem.STOPPED, PhoneBrand.XIAOMI)
        assertEquals(listOf("panel_health_issue {reason=stopped, device_brand=xiaomi}"), tracked)
    }

    @Test
    fun aVisitToThePanelTellsHowLongItTook() = runTracked {
        tracker.panelVisited(firstActionMs = 900)
        tracker.panelVisited(firstActionMs = null)
        assertEquals(
            listOf(
                "panel_opened {time_to_first_action_ms=900, closed_without_action=false}",
                "panel_opened {closed_without_action=true}"
            ),
            tracked
        )
    }

    @Test
    fun theCalendarIsCountedWhenItComesAndGoes() = runTracked {
        val calendar = MutableStateFlow(CalendarState(CalendarSnapshot.Reading))
        tracker.watch(calendar, backgroundScope)
        tracked.clear()
        fun turn(snapshot: CalendarSnapshot, vararg chosen: String) {
            calendar.value =
                CalendarState(snapshot, chosen = chosen.map(::CalendarId).toSet())
            runCurrent()
        }

        turn(CalendarSnapshot.Off)
        turn(CalendarSnapshot.Connected(emptyList()), "work", "home")
        turn(CalendarSnapshot.Connected(emptyList()), "work")
        turn(CalendarSnapshot.Off)

        val granted = "calendar_connected {state=granted, calendars_count=2}"
        val revoked = "calendar_connected {state=revoked, calendars_count=0}"
        assertEquals(listOf(granted, revoked), tracked)
    }
}
