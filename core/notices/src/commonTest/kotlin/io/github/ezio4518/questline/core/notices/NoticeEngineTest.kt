package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.RecordingLogger
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class NoticeEngineTest {
    private val clock = FakeClock(at("10:00"))
    private val settings = InMemorySettingsRepository()
    private val phone = FakePhone()
    private lateinit var quests: Quests
    private lateinit var engine: NoticeEngine

    private fun at(time: String) = Instant.parse("2026-12-24T$time:00Z")

    private fun runEngine(test: suspend TestScope.() -> Unit) = runTest {
        quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock, settings = settings)
        engine = NoticeEngine(quests, settings, phone, phone, phone, RecordingLogger()).also {
            it.startIn(backgroundScope)
        }
        quests.send(Command.OpenApp)
        test()
    }

    private suspend fun TestScope.send(command: Command) {
        quests.send(command)
        runCurrent()
    }

    private suspend fun TestScope.add(typed: String): TaskId {
        val today = quests.snapshots.first().now.today
        send(Command.Add(parseQuickAdd(typed, today).toNewTask()))
        return quests.snapshots.first().state.tasks.last().id
    }

    private suspend fun ringAt(time: String) {
        clock.instant = at(time)
        engine.tick()
    }

    @Test
    fun theAlarmIsSetForTheNextReminder() = runEngine {
        add("Dinner 8pm")
        assertEquals(at("20:00"), phone.alarm)
        val gym = add("Gym 7pm")
        assertEquals(at("19:00"), phone.alarm)
        send(Command.Complete(gym))
        assertEquals(at("20:00"), phone.alarm)
    }

    @Test
    fun aReminderIsSaidOnce() = runEngine {
        add("Gym 7pm")
        ringAt("19:00")
        engine.tick()
        assertEquals(listOf("Gym, now. | Side Quest · 7:00 pm"), phone.said)
        assertEquals(null, phone.alarm)
    }

    @Test
    fun aTimeThatIsAlreadyOverDoesNotRing() = runEngine {
        add("Gym 7am")
        engine.tick()
        assertEquals(emptyList(), phone.said)
    }

    /** The phone was off, or Android took its time, and then the user changes something. */
    @Test
    fun aLateAlarmIsNotLostWhenSomethingElseChanges() = runEngine {
        add("Gym 7pm")
        clock.instant = at("19:20")
        add("Call mum")
        assertEquals(listOf("Gym, now. | Side Quest · 7:00 pm"), phone.said)
    }

    @Test
    fun remindersCloseTogetherMakeOneSound() = runEngine {
        add("Gym 7pm")
        add("Water plants 7pm")
        add("Dinner 19:04")
        add("Read 19:30")
        ringAt("19:00")
        ringAt("19:04")
        ringAt("19:30")
        assertEquals(listOf(false, true, true, false), phone.silent)
    }

    @Test
    fun snoozeRingsAgainInAnHour() = runEngine {
        val gym = add("Gym 7pm")
        ringAt("19:00")
        engine.snooze(gym)
        assertEquals(at("20:00"), phone.alarm)
        assertEquals(emptySet(), phone.kept)
        ringAt("20:00")
        assertEquals(2, phone.said.size)
        assertEquals(emptyMap(), phone.log.snoozed)
    }

    @Test
    fun aTaskThatIsDoneTakesItsReminderAway() = runEngine {
        val gym = add("Gym 7pm")
        ringAt("19:00")
        assertEquals(setOf(gym), phone.kept)
        send(Command.Complete(gym))
        assertEquals(emptySet(), phone.kept)
    }
}

private class FakePhone :
    NoticeLogStore,
    AlarmClock,
    Notifier {
    var log = NoticeLog()
    var alarm: Instant? = null
    var kept = emptySet<TaskId>()
    val said = mutableListOf<String>()
    val silent = mutableListOf<Boolean>()

    override suspend fun read() = log

    override suspend fun write(log: NoticeLog) {
        this.log = log
    }

    override fun wakeAt(instant: Instant?) {
        alarm = instant
    }

    override fun show(card: NoticeCard, isSilent: Boolean) {
        said += "${card.title} | ${card.text}"
        silent += isSilent
    }

    override fun keepReminders(tasks: Set<TaskId>) {
        kept = tasks
    }
}
