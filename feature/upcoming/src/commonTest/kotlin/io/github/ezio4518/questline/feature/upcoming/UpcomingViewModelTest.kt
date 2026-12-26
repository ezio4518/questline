package io.github.ezio4518.questline.feature.upcoming

import io.github.ezio4518.questline.core.model.CalendarId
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
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class UpcomingViewModelTest {
    private val main = StandardTestDispatcher()
    private val today = LocalDate(2026, 12, 24)

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aTaskIsUnderItsDay() = runTest(main) {
        val clock = FakeClock(Instant.parse("2026-12-24T10:00:00Z"))
        val quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock)
        val viewModel = UpcomingViewModel(quests, flowOf(CalendarSnapshot.Off), main)
        backgroundScope.launch { viewModel.state.collect() }

        quests.send(Command.Add(parseQuickAdd("Pay rent tmrw", today).toNewTask()))
        quests.send(Command.Add(parseQuickAdd("Gym", today).toNewTask()))
        runCurrent()

        val days = assertNotNull(viewModel.state.value).days
        assertEquals(7, days.size)
        assertEquals(LocalDate(2026, 12, 25), days.first().key)
        assertEquals(listOf("Pay rent"), days.flatMap { it.tasks }.map { it.title })
    }

    @Test
    fun aMeetingIsUnderEveryDayItTouches() = runTest(main) {
        val clock = FakeClock(Instant.parse("2026-12-24T10:00:00Z"))
        val quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock)
        val night = event("Night train", "2026-12-25T22:00:00Z", "2026-12-26T06:00:00Z")
        val calendar = flowOf(CalendarSnapshot.Connected(listOf(night)))
        val viewModel = UpcomingViewModel(quests, calendar, main)
        backgroundScope.launch { viewModel.state.collect() }
        runCurrent()

        val meetings = assertNotNull(viewModel.state.value).meetings
        val busy = meetings.filterValues { it.isNotEmpty() }.keys
        assertEquals(setOf(LocalDate(2026, 12, 25), LocalDate(2026, 12, 26)), busy)
    }

    @Test
    fun aRepeatingEventAsksOnlyOnItsFirstDay() = runTest(main) {
        val clock = FakeClock(Instant.parse("2026-12-24T10:00:00Z"))
        val quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock)
        val events = listOf(25, 26).map {
            event("Call mum", "2026-12-${it}T10:00:00Z", "2026-12-${it}T11:00:00Z")
        }
        val calendar = MutableStateFlow(CalendarSnapshot.Connected(events))
        val viewModel = UpcomingViewModel(quests, calendar, main)
        backgroundScope.launch { viewModel.state.collect() }
        runCurrent()

        fun asking() = assertNotNull(viewModel.state.value).meetings.values.flatten()
            .filter { it.asksForTask }.map { it.date }
        assertEquals(listOf(LocalDate(2026, 12, 25)), asking())

        calendar.value = CalendarSnapshot.Connected(events, asked = setOf(EventId("1")))
        runCurrent()
        assertEquals(emptyList(), asking())
    }

    private fun event(title: String, start: String, end: String) = EventItem(
        id = EventId("1"),
        calendarId = CalendarId("me"),
        title = title,
        time = EventTime.Timed(Instant.parse(start), Instant.parse(end)),
        type = EventType.DEFAULT,
        response = EventResponse.ACCEPTED
    )
}
