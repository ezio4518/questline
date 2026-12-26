package io.github.ezio4518.questline.system

import io.github.ezio4518.questline.core.model.EventTime
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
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
}
