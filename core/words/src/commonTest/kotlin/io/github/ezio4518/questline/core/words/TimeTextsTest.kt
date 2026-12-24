package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.RepeatRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class TimeTextsTest {
    @Test
    fun midnightAndNoonAreTwelve() {
        assertEquals("12:05 am", LocalTime(0, 5).text())
        assertEquals("12:00 pm", LocalTime(12, 0).text())
        assertEquals("7:30 pm", LocalTime(19, 30).text())
    }

    @Test
    fun aRangeSaysAmOrPmOnce() {
        assertEquals("2:00 – 2:45 pm", timeRangeText(LocalTime(14, 0), LocalTime(14, 45)))
        assertEquals("11:30 am – 12:15 pm", timeRangeText(LocalTime(11, 30), LocalTime(12, 15)))
        assertEquals("2:00 pm – 1:00 pm", timeRangeText(LocalTime(14, 0), LocalTime(13, 0)))
    }

    @Test
    fun datesNearTodayHaveAName() {
        val today = LocalDate(2026, 12, 31)
        assertEquals("Thursday 31 Dec", today.longText())
        assertEquals("Today", today.textSeenFrom(today))
        assertEquals("Tomorrow", LocalDate(2027, 1, 1).textSeenFrom(today))
        assertEquals("Sat 2 Jan", LocalDate(2027, 1, 2).textSeenFrom(today))
    }

    @Test
    fun repeats() {
        val all = DayOfWeek.entries.toSet()
        val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        assertEquals("Every day", RepeatRule(all).text())
        assertEquals("Weekdays", RepeatRule(all - weekend).text())
        assertEquals("Every Monday", RepeatRule(setOf(DayOfWeek.MONDAY)).text())
        assertEquals("Every Saturday, Sunday", RepeatRule(weekend).text())
    }

    @Test
    fun lengths() {
        assertEquals("45m", minutesText(45))
        assertEquals("1h", minutesText(60))
        assertEquals("3h 25m free today", freeTimeText(3.hours + 25.minutes))
        assertEquals("0m free today", freeTimeText(0.minutes))
    }

    @Test
    fun theCountdownStartsInTheLastHour() {
        assertNull(countdownText(1.hours))
        assertEquals("in 59 min", countdownText(1.hours - 1.seconds))
        assertEquals("in 1 min", countdownText(1.minutes))
        assertEquals("Now", countdownText(59.seconds))
        assertEquals("Now", countdownText((-10).minutes))
    }
}
