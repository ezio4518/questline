package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

/** The day and the reminders when the clocks change, or the phone travels. */
class ClockChangeTest {
    private val clock = FakeClock(Instant.DISTANT_PAST)
    private var zone = TimeZone.of("Europe/Berlin")
    private val phone = FakePhone()
    private lateinit var quests: Quests
    private lateinit var engine: NoticeEngine

    private fun startAt(time: String, test: suspend TestScope.() -> Unit) = runTest {
        val settings = InMemorySettingsRepository()
        val logger = RecordingLogger()
        clock.instant = Instant.parse(time)
        quests = Quests(InMemoryTaskRepository(), settings, backgroundScope, logger, clock) { zone }
        engine = NoticeEngine(quests, settings, phone, phone, phone, logger)
        quests.send(Command.OpenApp)
        test()
    }

    private suspend fun add(typed: String) =
        quests.send(Command.Add(parseQuickAdd(typed, quests.today()).toNewTask()))

    private suspend fun tickAt(time: String) {
        clock.instant = Instant.parse(time)
        engine.tick()
    }

    /** 04:00 is one hour nearer, because 02:00 to 03:00 is left out. */
    @Test
    fun theDayTurnsAtFourWhenTheClocksGoForward() = startAt("2027-03-27T20:00:00+01:00") {
        engine.tick()
        assertEquals(Instant.parse("2027-03-28T04:00:00+02:00"), phone.alarm)
        tickAt("2027-03-28T04:00:00+02:00")
        assertEquals("2027-03-28", quests.today().toString())
        assertEquals(Instant.parse("2027-03-29T04:00:00+02:00"), phone.alarm)
    }

    /** 02:30 comes twice that night, but the reminder rings only once. */
    @Test
    fun aReminderInTheRepeatedHourRingsOnce() = startAt("2027-10-30T20:00:00+02:00") {
        add("Check the oven 2:30am")
        engine.tick()
        tickAt("2027-10-31T02:30:00+02:00")
        tickAt("2027-10-31T02:30:00+01:00")
        assertEquals(1, phone.said.size)
        assertEquals(Instant.parse("2027-10-31T04:00:00+01:00"), phone.alarm)
    }

    @Test
    fun aReminderGoesWithTheTravellerToTheNewZone() = startAt("2026-12-24T10:00:00+01:00") {
        add("Gym 7pm")
        engine.tick()
        assertEquals(Instant.parse("2026-12-24T19:00:00+01:00"), phone.alarm)
        zone = TimeZone.of("Asia/Kolkata")
        engine.tick()
        assertEquals(Instant.parse("2026-12-24T19:00:00+05:30"), phone.alarm)
    }

    /** Flying west, the day that began already comes a second time. It must not turn twice. */
    @Test
    fun theDayTurnsOnceWhenTheZoneGoesBack() = startAt("2026-12-24T10:00:00+01:00") {
        add("Gym")
        engine.tick()
        tickAt("2026-12-25T04:00:00+01:00")
        zone = TimeZone.of("America/New_York")
        engine.tick()
        tickAt("2026-12-25T04:00:00-05:00")
        val gym = quests.snapshots.first().state.tasks.single()
        assertEquals(1, gym.pushCount)
        assertEquals("2026-12-25", gym.plannedDate.toString())
    }
}
