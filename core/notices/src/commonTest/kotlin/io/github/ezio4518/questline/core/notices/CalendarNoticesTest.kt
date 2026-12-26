package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** What the app says because of the calendar. The user wakes up at 7:00 and sleeps at 23:30. */
@OptIn(ExperimentalCoroutinesApi::class)
class CalendarNoticesTest {
    private val clock = FakeClock(at("05:00"))
    private val settings = InMemorySettingsRepository()
    private val phone = FakePhone()
    private val calendar = MutableStateFlow<CalendarSnapshot>(CalendarSnapshot.Reading)
    private lateinit var quests: Quests
    private lateinit var engine: NoticeEngine

    private fun at(time: String, day: Int = 24) = Instant.parse("2026-12-${day}T$time:00Z")

    private fun event(title: String, time: String) = EventItem(
        id = EventId(title),
        calendarId = CalendarId("me"),
        title = title,
        time = EventTime.Timed(at(time), at(time) + 30.minutes),
        type = EventType.DEFAULT,
        response = EventResponse.ACCEPTED
    )

    private fun runEngine(vararg events: EventItem, test: suspend TestScope.() -> Unit) = runTest {
        quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock, settings = settings)
        engine = testEngine(quests, settings, phone, calendar)
        calendar.value = CalendarSnapshot.Connected(events.toList())
        engine.startIn(backgroundScope)
        quests.send(Command.OpenApp)
        runCurrent()
        test()
    }

    private suspend fun sayEvents() = settings.update { it.copy(mutedNotices = emptySet()) }

    private suspend fun ringAt(time: String, day: Int = 24) {
        clock.instant = at(time, day)
        engine.tick()
    }

    @Test
    fun nothingIsSaidBeforeAMeetingUntilTheUserWantsIt() = runEngine(event("Standup", "09:00")) {
        assertEquals(at("04:00", day = 25), phone.alarm)
        sayEvents()
        runCurrent()
        assertEquals(at("08:50"), phone.alarm)
        ringAt("08:50")
        assertEquals(listOf("Standup in 10 | 9:00 am"), phone.said)
    }

    @Test
    fun aLateAlarmSaysWhatIsLeft() = runEngine(event("Standup", "09:00")) {
        sayEvents()
        runCurrent()
        ringAt("08:57")
        assertEquals(listOf("Standup in 3 | 9:00 am"), phone.said)
        ringAt("09:00")
        assertEquals(emptySet(), phone.kept)
    }

    @Test
    fun aMeetingThatMovesTakesItsNoticeAlong() = runEngine(event("Standup", "09:00")) {
        sayEvents()
        runCurrent()
        ringAt("08:50")
        assertEquals(1, phone.kept.size)
        calendar.value = CalendarSnapshot.Connected(listOf(event("Standup", "11:00")))
        runCurrent()
        assertEquals(emptySet(), phone.kept)
        assertEquals(at("10:50"), phone.alarm)
    }

    @Test
    fun theNightIsQuiet() = runEngine(event("Flight", "06:00"), event("Standup", "07:10")) {
        sayEvents()
        runCurrent()
        assertEquals(at("07:00"), phone.alarm)
    }

    @Test
    fun theMorningCountsTheMeetings() =
        runEngine(event("Standup", "09:00"), event("Design review", "14:00")) {
            quests.send(Command.Add(parseQuickAdd("File taxes !", quests.today()).toNewTask()))
            runCurrent()
            ringAt("07:30")
            assertEquals(
                listOf("Lock in | 1 main quest today, 2 meetings. lock in?"),
                phone.said
            )
        }

    @Test
    fun aCalendarThatStoppedIsNewsEveryMorning() = runEngine {
        calendar.value = CalendarSnapshot.Broken(CalendarProblem.NOT_ALLOWED)
        runCurrent()
        assertEquals(at("07:00"), phone.alarm)
        ringAt("07:00")
        ringAt("09:00")
        ringAt("04:00", day = 25)
        assertEquals(
            listOf("Calendar needs reconnecting | Questline can't see your meetings any more."),
            phone.said
        )
        ringAt("07:00", day = 25)
        assertEquals(2, phone.said.size)

        calendar.value = CalendarSnapshot.Connected(emptyList())
        runCurrent()
        assertEquals(emptySet(), phone.kept)
    }

    /** The phone's calendar store can hang, and then the reminders still have to come. */
    @Test
    fun aReminderDoesNotWaitForTheCalendar() = runEngine {
        quests.send(Command.Add(parseQuickAdd("Gym 8am", quests.today()).toNewTask()))
        runCurrent()
        calendar.value = CalendarSnapshot.Reading
        ringAt("08:00")
        assertEquals("Gym, now. | Side Quest · 8:00 am", phone.said.first())
    }
}
