package io.github.ezio4518.questline.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.DayRecord
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.after
import io.github.ezio4518.questline.core.rules.decide
import io.github.ezio4518.questline.core.rules.toNewTask
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant

// Made-up data, so that the screen can be used before there is a database and a calendar. The
// changes go through the real rules. All of this file goes away once the database is there.

/**
 * [TodayScreen] with the fake data of the current day. Turning the phone keeps the changes, and a
 * restart brings the first state back.
 */
@Composable
fun FakeTodayScreen(modifier: Modifier = Modifier) {
    val fake = retain {
        val now = Now(Clock.System.now(), TimeZone.currentSystemDefault(), Settings().dayBoundary)
        FakeToday(now)
    }
    TodayScreen(
        today = fake.today,
        onDoneChange = { id, done ->
            fake.send(if (done) Command.Complete(id) else Command.Reopen(id))
        },
        onAdd = { fake.send(Command.Add(it.toNewTask())) },
        modifier = modifier
    )
}

/** Holds the state and sends every change through [decide]. The clock stands still. */
@Stable
internal class FakeToday(private val now: Now) {
    private var state by mutableStateOf(fakeState(now))
    private val calendar = CalendarSnapshot.Connected(fakeEvents(now))
    private var lastId = 0

    val today: TodayState
        get() = todayState(state, calendar, now, NAME)

    fun send(command: Command) {
        val context = RuleContext(now) { "new-${++lastId}" }
        state = state.after(decide(state, command, context))
    }
}

/** The same day on every run, for previews and screenshots: Thursday 24 December, 1:22 pm. */
internal fun sampleToday(): TodayState = FakeToday(sampleNow()).today

internal fun sampleNow(): Now {
    val zone = TimeZone.of("Asia/Kolkata")
    val instant = LocalDate(2026, 12, 24).atTime(LocalTime(13, 22)).toInstant(zone)
    return Now(instant, zone, Settings().dayBoundary)
}

private const val NAME = "Gufran"

internal fun fakeState(now: Now): State {
    val today = now.today
    fun task(rank: Char, title: String, tier: Tier) = Task(
        id = TaskId("fake-$rank"),
        title = title,
        tier = tier,
        rank = Rank(rank.toString()),
        createdAt = now.instant - 48.hours,
        plannedDate = today
    )
    return State(
        tasks = listOf(
            task('a', "Submit visa form", Tier.MAIN).copy(pushCount = 2, overdue = true),
            task('b', "Finish Q4 planning doc", Tier.MAIN).copy(estimateMin = 60),
            task('c', "Gym, legs day", Tier.MAIN).copy(reminderTime = LocalTime.parse("19:00")),
            task('d', "Pay electricity bill", Tier.MAIN)
                .copy(status = TaskStatus.Done(now.instant - 1.minutes, Outcome.ON_TIME)),
            task('e', "Reply to CA about taxes", Tier.SIDE).copy(pushCount = 1),
            task('f', "Book cab for airport run", Tier.SIDE)
                .copy(reminderTime = LocalTime.parse("17:30")),
            task('g', "Morning run 5k", Tier.SIDE)
                .copy(status = TaskStatus.Done(now.instant - 2.minutes, Outcome.EARLY)),
            task('h', "Order protein and creatine", Tier.BONUS),
            task('i', "Watch the Compose layouts talk", Tier.BONUS)
        ),
        records = (1..4).map { daysAgo ->
            DayRecord(today.minus(daysAgo, DateTimeUnit.DAY), mainTotal = 3, mainDone = 3)
        }
    )
}

private fun fakeEvents(now: Now): List<EventItem> {
    fun event(title: String, time: EventTime, type: EventType = EventType.DEFAULT) = EventItem(
        id = EventId(title),
        calendarId = CalendarId("primary"),
        title = title,
        time = time,
        type = type,
        response = EventResponse.ACCEPTED
    )

    val reviewStart = now.instant + 38.minutes
    val focusStart = now.instant + 158.minutes
    val allDay = EventTime.AllDay(now.today, now.today.plus(1, DateTimeUnit.DAY))
    return listOf(
        event("Ananya's birthday", allDay, EventType.BIRTHDAY),
        event("Design review", EventTime.Timed(reviewStart, reviewStart + 45.minutes)),
        event(
            "Focus block",
            EventTime.Timed(focusStart, focusStart + 90.minutes),
            EventType.FOCUS_TIME
        )
    )
}
