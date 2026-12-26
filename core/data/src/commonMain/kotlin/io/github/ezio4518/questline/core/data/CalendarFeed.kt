package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarInfo
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSettings
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** For an event that started yesterday, and for the week that Upcoming shows. */
private val BACK = 1.days
private val AHEAD = 9.days

/** Moves the two above along with the clock. */
private val READ_AGAIN = 1.hours

/**
 * @property calendars all that the phone has.
 * @property chosen the ones among them whose events are in [snapshot].
 */
data class CalendarState(
    val snapshot: CalendarSnapshot,
    val calendars: List<CalendarInfo> = emptyList(),
    val chosen: Set<CalendarId> = emptySet()
)

/**
 * The events around now, read again whenever the phone has something new.
 *
 * @param scope lives as long as the app.
 */
class CalendarFeed(
    private val phone: PhoneCalendar,
    settings: SettingsRepository,
    scope: CoroutineScope,
    private val clock: Clock = Clock.System
) {
    private val checks = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<CalendarState> =
        combine(settings.settings.map { it.calendar }.distinctUntilChanged(), checks, ::Pair)
            .flatMapLatest { (calendar) ->
                if (calendar.isOn) {
                    merge(phone.changes(), everyHour()).conflate().map { read(calendar) }
                } else {
                    flowOf(CalendarState(CalendarSnapshot.Off))
                }
            }.stateIn(scope, SharingStarted.Eagerly, CalendarState(CalendarSnapshot.Reading))

    val snapshots: Flow<CalendarSnapshot> = state.map { it.snapshot }.distinctUntilChanged()

    /** Android doesn't say when the user gave the permission, so this is for every return. */
    fun check() = checks.update { it + 1 }

    private suspend fun read(settings: CalendarSettings): CalendarState {
        val calendars = phone.calendars()
        val chosen = calendars.orEmpty().choose(settings.chosen)
        val now = clock.now()
        val events = calendars?.let { phone.events(chosen, from = now - BACK, to = now + AHEAD) }
        return when {
            calendars == null || events == null -> broken(CalendarProblem.NOT_ALLOWED)
            calendars.isEmpty() -> broken(CalendarProblem.NO_CALENDAR)
            else -> CalendarState(
                CalendarSnapshot.Connected(events, settings.asked),
                calendars,
                chosen
            )
        }
    }

    private fun broken(problem: CalendarProblem) = CalendarState(CalendarSnapshot.Broken(problem))

    private fun everyHour(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(READ_AGAIN)
        }
    }
}

/** An account can leave the phone, and with it the calendars that the user picked. */
private fun List<CalendarInfo>.choose(wanted: Set<CalendarId>?): Set<CalendarId> {
    val picked = filter { wanted != null && it.id in wanted }
    return picked.ifEmpty { filter { it.isMain } }.ifEmpty { this }.map { it.id }.toSet()
}
