package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarInfo
import io.github.ezio4518.questline.core.model.EventItem
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

/** Port for the calendars that the phone itself keeps up to date. The app only reads them. */
interface PhoneCalendar {
    /** Something in the calendars is new. It says nothing while the app may not read them. */
    fun changes(): Flow<Unit>

    /** Null while the app may not read them. */
    suspend fun calendars(): List<CalendarInfo>?

    /** Every event that touches the time between [from] and [to]. Null as in [calendars]. */
    suspend fun events(calendars: Set<CalendarId>, from: Instant, to: Instant): List<EventItem>?
}
