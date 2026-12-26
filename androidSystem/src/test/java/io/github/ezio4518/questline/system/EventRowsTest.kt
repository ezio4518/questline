package io.github.ezio4518.questline.system

import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventRowsTest {
    private val christmas = LocalDate(2026, 12, 25)

    @Test
    fun anAllDayEventKeepsItsDateInEveryTimeZone() {
        val begin = Instant.parse("2026-12-25T00:00:00Z")
        val end = Instant.parse("2026-12-26T00:00:00Z")
        val expected = EventTime.AllDay(christmas, LocalDate(2026, 12, 26))
        assertEquals(expected, eventTime(begin, end, isAllDay = true))
    }

    @Test
    fun anAllDayEventWithoutAnEndLastsOneDay() {
        val begin = Instant.parse("2026-12-25T00:00:00Z")
        val expected = EventTime.AllDay(christmas, LocalDate(2026, 12, 26))
        assertEquals(expected, eventTime(begin, begin, isAllDay = true))
    }

    @Test
    fun anEventNeverEndsBeforeItStarts() {
        val begin = Instant.parse("2026-12-25T10:00:00Z")
        val end = Instant.parse("2026-12-25T09:00:00Z")
        assertEquals(EventTime.Timed(begin, begin), eventTime(begin, end, isAllDay = false))
    }

    @Test
    fun onlyTheUsersOwnAnswerMakesAnEventOptional() {
        val event = EventItem(
            id = EventId("7"),
            calendarId = CalendarId("me@mail.com/me@mail.com"),
            title = "All hands",
            time = EventTime.AllDay(christmas, LocalDate(2026, 12, 26)),
            type = EventType.DEFAULT,
            response = EventResponse.ACCEPTED
        )
        val user = Guest("7", "Me@mail.com", isOptional = false)
        val asha = Guest("7", "asha@mail.com", isOptional = true)

        assertFalse(event.with(listOf(user, asha)).optional)
        assertTrue(event.with(listOf(user.copy(isOptional = true))).optional)
        assertTrue(event.with(listOf(user, asha)).hasGuests)
        assertFalse(event.with(listOf(user)).hasGuests)
    }
}
