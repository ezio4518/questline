package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import io.github.ezio4518.questline.core.model.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant

class FreeTimeTest {
    /** Awake for 10 hours, which makes the sums easy to read. */
    private val settings = Settings(wake = LocalTime(8, 0), sleep = LocalTime(18, 0))

    private fun event(from: LocalTime, to: LocalTime) = EventItem(
        id = EventId("event"),
        calendarId = CalendarId("primary"),
        title = "Event",
        time = EventTime.Timed(
            TODAY.atTime(from).toInstant(KOLKATA),
            TODAY.atTime(to).toInstant(KOLKATA)
        ),
        type = EventType.DEFAULT,
        response = EventResponse.ACCEPTED
    )

    private fun free(vararg events: EventItem) = freeTime(events.toList(), TODAY, settings, KOLKATA)

    @Test
    fun anEventMarkedAsFreeTakesNoTime() {
        val lunch = event(LocalTime(13, 0), LocalTime(14, 0)).copy(takesTime = false)
        assertEquals(10.hours, free(lunch))
    }

    @Test
    fun takesEventsOutOfTheWakingDay() {
        val at9 = LocalTime(9, 0)
        val at10 = LocalTime(10, 0)
        val at11 = LocalTime(11, 0)
        val at12 = LocalTime(12, 0)
        val table: List<Triple<String, List<EventItem>, Duration>> = listOf(
            Triple("no events", listOf(), 10.hours),
            Triple("one", listOf(event(at9, at10)), 9.hours),
            Triple("two apart", listOf(event(at11, at12), event(at9, at10)), 8.hours),
            Triple("overlapping", listOf(event(at9, at11), event(at10, at12)), 7.hours),
            Triple("one inside another", listOf(event(at9, at12), event(at10, at11)), 7.hours),
            Triple("before waking", listOf(event(LocalTime(5, 0), LocalTime(7, 0))), 10.hours),
            Triple("across waking", listOf(event(LocalTime(7, 0), at9)), 9.hours),
            Triple("across sleep", listOf(event(LocalTime(17, 0), LocalTime(20, 0))), 9.hours),
            Triple("all day long", listOf(event(LocalTime(0, 0), LocalTime(23, 0))), 0.hours)
        )
        for ((name, events, expected) in table) {
            assertEquals(expected, free(*events.toTypedArray()), name)
        }
    }

    @Test
    fun roundsDownToFiveMinutes() {
        val table = mapOf(1 to 595, 5 to 595, 6 to 590, 10 to 590)
        for ((minutes, expected) in table) {
            val event = event(LocalTime(9, 0), LocalTime(9, minutes))
            assertEquals(expected.minutes, free(event), "event of $minutes minutes")
        }
    }

    @Test
    fun someEventsTakeNoTime() {
        val meeting = event(LocalTime(9, 0), LocalTime(10, 0))
        val birthday = meeting.copy(time = EventTime.AllDay(TODAY, day(1)))

        assertEquals(10.hours, free(birthday))
        assertEquals(10.hours, free(meeting.copy(response = EventResponse.DECLINED)))
        assertEquals(10.hours, free(meeting.copy(type = EventType.WORKING_LOCATION)))
        assertEquals(9.hours, free(meeting.copy(type = EventType.FOCUS_TIME)))
        assertEquals(9.hours, free(meeting.copy(response = EventResponse.TENTATIVE)))
        assertEquals(9.hours, free(meeting.copy(optional = true)))
    }

    @Test
    fun sleepCanBeAfterMidnight() {
        val nightOwl = Settings(wake = LocalTime(10, 0), sleep = LocalTime(1, 0))

        assertEquals(15.hours, freeTime(emptyList(), TODAY, nightOwl, KOLKATA))
    }

    @Test
    fun isUnknownWithoutACalendar() {
        assertNull(freeTime(null, TODAY, settings, KOLKATA))
    }

    @Test
    fun countsRealHoursWhenClocksChange() {
        val awakeAllNight = Settings(wake = LocalTime(0, 0), sleep = LocalTime(12, 0))
        val clocksGoForward = LocalDate(2027, 3, 14)

        assertEquals(
            11.hours,
            freeTime(emptyList(), clocksGoForward, awakeAllNight, TimeZone.of("America/New_York"))
        )
    }
}
