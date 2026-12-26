package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** What the app says besides reminders. The user wakes up at 7:00 and sleeps at 23:30. */
@OptIn(ExperimentalCoroutinesApi::class)
class NudgesTest {
    private val clock = FakeClock(at(24, "05:00"))
    private val settings = InMemorySettingsRepository()
    private val phone = FakePhone()
    private val tracked = mutableListOf<String>()
    private lateinit var quests: Quests
    private lateinit var engine: NoticeEngine

    private fun at(day: Int, time: String) = Instant.parse("2026-12-${day}T$time:00Z")

    private fun runEngine(test: suspend TestScope.() -> Unit) = runTest {
        quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock, settings = settings)
        engine = testEngine(quests, settings, phone, onEvent = tracked::add)
        engine.startIn(backgroundScope)
        send(Command.OpenApp)
        test()
    }

    private suspend fun TestScope.send(command: Command) {
        quests.send(command)
        runCurrent()
    }

    private suspend fun TestScope.add(typed: String) =
        send(Command.Add(parseQuickAdd(typed, quests.today()).toNewTask()))

    private suspend fun ringAt(day: Int, time: String) {
        clock.instant = at(day, time)
        engine.tick()
    }

    @Test
    fun aDayHasAMorningAndAnEvening() = runEngine {
        add("File taxes !")
        assertEquals(at(24, "07:30"), phone.alarm)
        ringAt(24, "07:30")
        assertEquals(at(24, "22:30"), phone.alarm)
        ringAt(24, "22:30")
        assertEquals(
            listOf(
                "Lock in | 1 main quest today. lock in?",
                "Wrap-up | 0 W's today. 1 left, wrap up?"
            ),
            phone.said
        )
        assertEquals(at(25, "04:00"), phone.alarm)
        assertEquals(listOf("notice_sent {kind=lock_in}", "notice_sent {kind=wrap_up}"), tracked)
    }

    @Test
    fun anEmptyDayIsQuiet() = runEngine {
        engine.tick()
        assertEquals(at(25, "04:00"), phone.alarm)
    }

    @Test
    fun aRitualThatIsDoneNeedsNoNudge() = runEngine {
        add("File taxes !")
        ringAt(24, "07:30")
        assertEquals(setOf("LOCK_IN"), phone.kept)
        send(Command.FinishRitual(Ritual.LOCK_IN, seconds = 20))
        assertEquals(emptySet(), phone.kept)

        send(Command.FinishRitual(Ritual.WRAP_UP, seconds = 20))
        assertEquals(at(25, "04:00"), phone.alarm)
    }

    /** The phone was off. A reminder still counts then, but "lock in" at night doesn't. */
    @Test
    fun aNudgeThatComesTooLateIsLeftOut() = runEngine {
        add("Gym 7:15am")
        ringAt(24, "13:00")
        assertEquals(listOf("Gym, now. | Side Quest · 7:15 am"), phone.said)
        ringAt(24, "23:30")
        assertEquals(1, phone.said.size)
    }

    @Test
    fun theThirdPushAsksForADecisionInTheMorning() = runEngine {
        add("Submit form")
        for (day in 25..27) {
            ringAt(day, "04:00")
            send(Command.OpenApp)
        }
        phone.said.clear()
        assertEquals(at(27, "07:00"), phone.alarm)
        ringAt(27, "07:00")
        assertEquals(
            listOf("Final Boss | “Submit form” is the final boss. decide today."),
            phone.said
        )
    }

    @Test
    fun nobodyIsAskedForeverToComeBack() = runEngine {
        add("Gym")
        for (day in 25..31) {
            ringAt(day, "04:00")
            ringAt(day, "07:30")
        }
        assertEquals(3, phone.said.size)
    }

    @Test
    fun remindersMayGoOverTheLimitButNothingElse() = runEngine {
        repeat(6) { add("Task $it 6am") }
        add("Gym 7:30am")
        ringAt(24, "06:00")
        ringAt(24, "07:30")
        assertEquals(7, phone.said.size)
        assertEquals("notice_capped {kind=lock_in}", tracked.last())

        val crowd = quests.snapshots.first().state.tasks.filter { it.title.startsWith("Task") }
        for (task in crowd) send(Command.SendToVault(task.id))
        ringAt(25, "04:00")
        ringAt(25, "07:30")
        assertEquals("notice_sent {kind=lock_in}", tracked.last())
    }

    @Test
    fun aKindCanBeTurnedOff() = runEngine {
        add("Gym")
        settings.update { it.copy(mutedNotices = setOf(NoticeKind.LOCK_IN)) }
        runCurrent()
        assertEquals(at(24, "22:30"), phone.alarm)
        settings.update { it.copy(mutedNotices = emptySet()) }
        runCurrent()
        assertEquals(at(24, "07:30"), phone.alarm)
    }

    @Test
    fun theStoppedPanelIsNewsOnceADayAndNeverAtNight() = runEngine {
        engine.panelStopped()
        assertEquals(emptyList(), phone.said)
        clock.instant = at(24, "09:00")
        engine.panelStopped()
        clock.instant = at(25, "08:59")
        engine.panelStopped()
        assertEquals(
            listOf("Edge panel stopped | Panel got switched off by your phone. Fix it?"),
            phone.said
        )
        clock.instant = at(25, "09:00")
        engine.panelStopped()
        assertEquals(2, phone.said.size)

        settings.update { it.copy(mutedNotices = setOf(NoticeKind.PANEL_STOPPED)) }
        clock.instant = at(26, "10:00")
        engine.panelStopped()
        assertEquals(2, phone.said.size)
    }

    @Test
    fun everyTickRemembersTheDay() = runEngine {
        add("Gym 6am")
        ringAt(24, "06:00")
        assertEquals(1, phone.log.sent)
        assertEquals(quests.snapshots.first().now.today, phone.log.sentOn)
    }
}
