package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import kotlin.test.Test
import kotlin.test.assertEquals

class SoundsLikeTaskTest {
    private fun event(title: String) = EventItem(
        id = EventId("1"),
        calendarId = CalendarId("me"),
        title = title,
        time = EventTime.AllDay(day(0), day(1)),
        type = EventType.DEFAULT,
        response = EventResponse.ACCEPTED
    )

    @Test
    fun aVerbAndWhatToDoWithIt() {
        val titles = listOf("Pay rent", " BUY milk", "Call", "Payday party", "Lunch, call mum")
        assertEquals(
            listOf(true, true, false, false, false),
            titles.map { event(it).soundsLikeTask() }
        )
    }

    @Test
    fun aCallWithGuestsIsAMeeting() {
        assertEquals(false, event("Call with Asha").copy(hasGuests = true).soundsLikeTask())
    }
}
