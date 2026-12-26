package io.github.ezio4518.questline.core.analytics

import io.github.ezio4518.questline.core.data.CalendarState
import io.github.ezio4518.questline.core.data.CommandResult
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.PanelProblem
import io.github.ezio4518.questline.core.model.PhoneBrand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private enum class Connection { GRANTED, REVOKED }

private enum class StepAction { DONE, SKIPPED }

/** Tells [analytics] what happens in the app, for as long as the user agrees to that. */
class AnalyticsTracker(
    private val quests: Quests,
    private val settings: SettingsRepository,
    private val analytics: Analytics
) {
    /** To be called before the first command. A result that nobody listens to is gone. */
    fun startIn(scope: CoroutineScope) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            quests.results.collect { result ->
                if (result is CommandResult.Saved) track(result.decision.events(result.surface))
            }
        }
        scope.launch {
            settings.settings.map { it.wording }.distinctUntilChanged().drop(1).collect { mode ->
                track(
                    listOf(
                        AnalyticsEvent(EventName.WORDING_MODE_CHANGED) { put(Property.MODE, mode) }
                    )
                )
            }
        }
    }

    /** Counts each time that the calendar comes or goes while the app runs. */
    fun watch(calendar: Flow<CalendarState>, scope: CoroutineScope) {
        scope.launch {
            calendar.filter { it.snapshot != CalendarSnapshot.Reading }
                .distinctUntilChangedBy { it.isConnected }
                .drop(1)
                .collect { state ->
                    val event = AnalyticsEvent(EventName.CALENDAR_CONNECTED) {
                        put(Property.STATE, state.connection)
                        put(Property.CALENDARS_COUNT, state.chosen.size)
                    }
                    track(listOf(event))
                }
        }
    }

    /** @param firstActionMs how long the user looked before doing something, or null for nothing. */
    suspend fun panelVisited(firstActionMs: Int?) = track(
        listOf(
            AnalyticsEvent(EventName.PANEL_OPENED) {
                firstActionMs?.let { put(Property.TIME_TO_FIRST_ACTION_MS, it) }
                put(Property.CLOSED_WITHOUT_ACTION, firstActionMs == null)
            }
        )
    )

    suspend fun panelHasProblem(problem: PanelProblem, brand: PhoneBrand) = track(
        listOf(
            AnalyticsEvent(EventName.PANEL_HEALTH_ISSUE) {
                put(Property.REASON, problem)
                put(Property.DEVICE_BRAND, brand)
            }
        )
    )

    internal suspend fun permissionAnswered(permission: Permission, isGranted: Boolean) = track(
        listOf(
            AnalyticsEvent(EventName.PERMISSION_RESULT) {
                put(Property.PERMISSION, permission)
                put(Property.GRANTED, isGranted)
            }
        )
    )

    /** The user left a page of the first start. */
    suspend fun introStepLeft(step: IntroStep, isDone: Boolean) = track(
        listOf(
            AnalyticsEvent(EventName.ONBOARDING_STEP) {
                put(Property.STEP, step)
                put(Property.ACTION, if (isDone) StepAction.DONE else StepAction.SKIPPED)
            }
        )
    )

    suspend fun noticeSent(kind: NoticeKind) = trackNotice(EventName.NOTICE_SENT, kind)

    /** @param kind of the notification that led into the app. Its buttons count as commands. */
    suspend fun noticeOpened(kind: NoticeKind) = trackNotice(EventName.NOTICE_OPENED, kind)

    /** It wasn't sent, because the day had enough of them. */
    suspend fun noticeCapped(kind: NoticeKind) = trackNotice(EventName.NOTICE_CAPPED, kind)

    private suspend fun trackNotice(name: EventName, kind: NoticeKind) =
        track(listOf(AnalyticsEvent(name) { put(Property.KIND, kind) }))

    private suspend fun track(events: List<AnalyticsEvent>) {
        if (events.isNotEmpty() && settings.settings.first().shareUsage) {
            events.forEach(analytics::track)
        }
    }
}

private val CalendarState.isConnected: Boolean get() = snapshot is CalendarSnapshot.Connected

private val CalendarState.connection: Connection
    get() = if (isConnected) Connection.GRANTED else Connection.REVOKED
