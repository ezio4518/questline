package io.github.ezio4518.questline.core.testing

import io.github.ezio4518.questline.core.data.CalendarFeed
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarInfo
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSettings
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarFeedTest {
    private val clock = FakeClock(Instant.parse("2026-12-26T09:00:00Z"))
    private val settings =
        InMemorySettingsRepository(AppSettings(calendar = CalendarSettings(isOn = true)))
    private val own = calendar("me", isMain = true)
    private val family = calendar("family")
    private val phone = FakePhoneCalendar().apply {
        calendars = listOf(own, family)
        events = listOf(event("Design review", own), event("Dinner", family))
    }

    private fun calendar(name: String, isMain: Boolean = false) =
        CalendarInfo(CalendarId(name), name, account = "me", isMain)

    private fun event(title: String, calendar: CalendarInfo, startsIn: Duration = 1.hours) =
        EventItem(
            id = EventId(title),
            calendarId = calendar.id,
            title = title,
            time = EventTime.Timed(clock.instant + startsIn, clock.instant + startsIn + 1.hours),
            type = EventType.DEFAULT,
            response = EventResponse.ACCEPTED
        )

    private fun TestScope.open() =
        CalendarFeed(phone, settings, backgroundScope, clock).also { runCurrent() }

    private suspend fun choose(vararg calendars: CalendarInfo) = settings.update { old ->
        old.copy(calendar = old.calendar.choose(calendars.map { it.id }.toSet()))
    }

    private val CalendarFeed.titles: List<String>?
        get() = (state.value.snapshot as? CalendarSnapshot.Connected)?.events?.map { it.title }

    private val CalendarFeed.problem: CalendarProblem?
        get() = (state.value.snapshot as? CalendarSnapshot.Broken)?.problem

    @Test
    fun itReadsNothingWhileItIsOff() = runTest {
        settings.update { AppSettings() }
        assertEquals(CalendarSnapshot.Off, open().state.value.snapshot)
    }

    @Test
    fun itStartsWithTheMainCalendars() = runTest {
        val feed = open()
        assertEquals(listOf("Design review"), feed.titles)
        assertEquals(listOf(own, family), feed.state.value.calendars)
        assertEquals(setOf(own.id), feed.state.value.chosen)
    }

    @Test
    fun withoutAMainCalendarItShowsAllOfThem() = runTest {
        phone.calendars = listOf(own.copy(isMain = false), family)
        assertEquals(listOf("Design review", "Dinner"), open().titles)
    }

    @Test
    fun itFollowsTheChoiceOfTheUser() = runTest {
        val feed = open()
        choose(family)
        runCurrent()
        assertEquals(listOf("Dinner"), feed.titles)
    }

    @Test
    fun aChosenCalendarThatIsGoneDoesNotLeaveAnEmptyDay() = runTest {
        choose(calendar("old job"))
        assertEquals(listOf("Design review"), open().titles)
    }

    @Test
    fun withoutAnyChosenCalendarItIsOff() = runTest {
        val feed = open()
        choose()
        runCurrent()
        assertEquals(CalendarSnapshot.Off, feed.state.value.snapshot)
    }

    @Test
    fun aMovedEventIsReadAgain() = runTest {
        val feed = open()
        phone.events = listOf(event("Design review at 5", own))
        phone.changed()
        runCurrent()
        assertEquals(listOf("Design review at 5"), feed.titles)
    }

    @Test
    fun aPermissionThatIsGoneIsAProblemUntilItIsBack() = runTest {
        phone.isAllowed = false
        val feed = open()
        assertEquals(CalendarProblem.NOT_ALLOWED, feed.problem)

        phone.isAllowed = true
        feed.check()
        runCurrent()
        assertEquals(listOf("Design review"), feed.titles)
    }

    @Test
    fun aPhoneWithoutCalendarsIsAProblemToo() = runTest {
        phone.calendars = emptyList()
        assertEquals(CalendarProblem.NO_CALENDAR, open().problem)
    }

    @Test
    fun theDaysAheadMoveWithTheClock() = runTest {
        phone.events = listOf(event("Next week", own, startsIn = 9.days + 12.hours))
        val feed = open()
        assertEquals(emptyList(), feed.titles)

        clock.instant += 1.days
        advanceTimeBy(1.hours)
        runCurrent()
        assertEquals(listOf("Next week"), feed.titles)
    }
}
