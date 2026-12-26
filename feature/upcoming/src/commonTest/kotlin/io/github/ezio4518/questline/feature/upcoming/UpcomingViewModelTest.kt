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
        val night = EventItem(
            id = EventId("1"),
            calendarId = CalendarId("me"),
            title = "Night train",
            time = EventTime.Timed(
                Instant.parse("2026-12-25T22:00:00Z"),
                Instant.parse("2026-12-26T06:00:00Z")
            ),
            type = EventType.DEFAULT,
            response = EventResponse.ACCEPTED
        )
        val calendar = flowOf(CalendarSnapshot.Connected(listOf(night)))
        val viewModel = UpcomingViewModel(quests, calendar, main)
        backgroundScope.launch { viewModel.state.collect() }
        runCurrent()

        val meetings = assertNotNull(viewModel.state.value).meetings
        val busy = meetings.filterValues { it.isNotEmpty() }.keys
        assertEquals(setOf(LocalDate(2026, 12, 25), LocalDate(2026, 12, 26)), busy)
    }
}
