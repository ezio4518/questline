package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.events
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.toLocalDateTime

private val HEADS_UP = 10.minutes

private const val SECONDS_PER_MINUTE = 60

/** One for each event that is still to come, but none in the night. */
internal fun CalendarSnapshot.headsUps(settings: Settings, now: Now): List<Planned> =
    events.orEmpty().filter { it.isShown }.mapNotNull { it.headsUp(now) }
        .filterNot { now.copy(instant = it.at).isNight(settings) }

private fun EventItem.headsUp(now: Now): Planned? {
    val time = (time as? EventTime.Timed)?.takeIf { it.start > now.instant } ?: return null
    // The alarm can be late, and then less than the ten minutes are left.
    val left = minOf(HEADS_UP, time.start - now.instant).inWholeSeconds
    val notice = Notice.EventSoon(
        event = EventLink(id, time.start, time.end),
        title = title,
        startTime = time.start.toLocalDateTime(now.zone).time,
        minutes = ((left + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt()
    )
    return Planned(time.start - HEADS_UP, notice, until = time.start)
}

/** Zero also when nobody knows, because then there is nothing to say about them. */
internal fun CalendarSnapshot.meetingsToday(now: Now): Int =
    eventsOn(events.orEmpty(), now.today, now.zone).count { it.time is EventTime.Timed }
