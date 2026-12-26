package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

private val LOOK_AHEAD = 12.hours

/** The timed event that runs now, or else the next one within 12 hours. */
fun upNext(events: List<EventItem>, now: Instant): EventItem? = events.filter { it.isShown }
    .mapNotNull { event -> (event.time as? EventTime.Timed)?.let { event to it } }
    .filter { (_, time) -> time.end > now && time.start <= now + LOOK_AHEAD }
    .minByOrNull { (_, time) -> time.start }
    ?.first

/** The all-day events of [date], such as a birthday or a holiday. */
fun allDayEvents(events: List<EventItem>, date: LocalDate): List<EventItem> =
    events.filter { event ->
        val time = event.time as? EventTime.AllDay
        event.isShown && time != null && date in time.start..<time.end
    }

/** Neither declined nor only a place to work at. */
internal val EventItem.isShown: Boolean
    get() = response != EventResponse.DECLINED && type != EventType.WORKING_LOCATION
