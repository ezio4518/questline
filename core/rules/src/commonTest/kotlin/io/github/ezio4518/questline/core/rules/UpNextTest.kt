package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class UpNextTest {
    private val now = context().now.instant

    private fun event(
        id: String,
        time: EventTime,
        type: EventType = EventType.DEFAULT,
        response: EventResponse = EventResponse.ACCEPTED
    ) = EventItem(EventId(id), CalendarId("primary"), "Title of $id", time, type, response)

    private fun timed(startsIn: Duration, lasts: Duration = 30.minutes) =
        EventTime.Timed(now + startsIn, now + startsIn + lasts)

    private fun next(vararg events: EventItem) = upNext(events.toList(), now)?.id?.value

    @Test
    fun picksTheNearestEvent() {
        assertEquals("near", next(event("far", timed(3.hours)), event("near", timed(1.hours))))
    }

    @Test
    fun aRunningEventStaysUntilItEnds() {
        val running = event("running", timed((-10).minutes))
        assertEquals("running", next(event("later", timed(1.hours)), running))
        assertNull(next(event("over", timed((-30).minutes))))
    }

    @Test
    fun looksTwelveHoursAhead() {
        assertEquals("edge", next(event("edge", timed(12.hours))))
        assertNull(next(event("too far", timed(12.hours + 1.minutes))))
    }

    @Test
    fun skipsWhatIsNoAppointment() {
        val soon = timed(1.hours)
        assertNull(next(event("declined", soon, response = EventResponse.DECLINED)))
        assertNull(next(event("office", soon, type = EventType.WORKING_LOCATION)))
        assertNull(next(event("birthday", EventTime.AllDay(day(0), day(1)))))
    }

    @Test
    fun anAllDayEventEndsBeforeItsLastDate() {
        val trip = event("trip", EventTime.AllDay(day(0), day(2)))
        val meeting = event("meeting", timed(1.hours))
        val events = listOf(trip, meeting)
        assertEquals(emptyList(), allDayEvents(events, day(-1)))
        assertEquals(listOf(trip), allDayEvents(events, day(0)))
        assertEquals(listOf(trip), allDayEvents(events, day(1)))
        assertEquals(emptyList(), allDayEvents(events, day(2)))
    }
}
