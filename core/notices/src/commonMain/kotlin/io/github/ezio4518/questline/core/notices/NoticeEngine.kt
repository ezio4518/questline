package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.Snapshot
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.Notice
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.Thresholds
import io.github.ezio4518.questline.core.rules.agenda
import io.github.ezio4518.questline.core.rules.fitInto
import io.github.ezio4518.questline.core.words.words
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

private val SNOOZE = 1.hours

/** Notifications this close together make one sound. */
private val ONE_SOUND = 5.minutes

private val PANEL_AGAIN = 24.hours

private val CALENDAR_WAIT = 3.seconds

/**
 * Says what is due and sets the alarm for what comes next. Only one alarm is ever set, because
 * every change of a task can move all that comes after it.
 */
class NoticeEngine(
    private val quests: Quests,
    private val settings: SettingsRepository,
    private val calendar: Flow<CalendarSnapshot>,
    private val store: NoticeLogStore,
    private val phone: PhoneOutlets,
    private val reports: NoticeReports
) {
    private val oneAtATime = Mutex()
    private val thresholds = Thresholds()

    /** For as long as the app runs, every change sets the alarm again. */
    fun startIn(scope: CoroutineScope) {
        scope.launch {
            combine(quests.snapshots, settings.settings, calendar) { snapshot, settings, calendar ->
                Triple(snapshot.state, settings.mutedNotices, calendar)
            }.distinctUntilChanged().collect { tick() }
        }
    }

    /** To be called when the alarm rings, and after everything that makes the phone forget it. */
    suspend fun tick() = update { it }

    /** Reminds of [id] again in an hour. */
    suspend fun snooze(id: TaskId) {
        val until = quests.snapshots.first().now.instant + SNOOZE
        update { it.copy(snoozed = it.snoozed + (id to until)) }
    }

    /** The phone stopped the panel, and only the user can bring it back. */
    suspend fun panelStopped() = oneAtATime.withLock {
        val settings = settings.settings.first()
        val now = quests.snapshots.first().now
        val log = store.read()
        val isNews = !now.instant.isWithin(PANEL_AGAIN, after = log.panelSaid)
        val isWanted = NoticeKind.PANEL_STOPPED !in settings.mutedNotices
        if (isNews && isWanted && !now.isNight(settings.rules)) {
            val after = say(listOf(Notice.PanelStopped), log, now, settings)
            store.write(after.copy(panelSaid = now.instant))
        }
    }

    /** What [panelStopped] said is no longer true. */
    fun panelIsBack() = phone.notifier.hide(Notice.PanelStopped)

    private suspend fun update(change: (NoticeLog) -> NoticeLog) = oneAtATime.withLock {
        val (state, now) = openedDay()
        val settings = settings.settings.first()
        val log = change(store.read())
        val (past, coming) = agenda(state, now, log.snoozed, thresholds, readCalendar())
            .filter { it.notice.kind !in settings.mutedNotices }
            .partition { it.at <= now.instant }

        phone.notifier.keep(past.map { it.notice.key }.toSet() + Notice.PanelStopped.key)
        val waitsSince = log.next
        val due = past.filter {
            waitsSince != null && it.at >= waitsSince && now.instant < it.until
        }
        if (due.isNotEmpty()) reports.due(due.size, late = now.instant - due.first().at)
        val after = say(due.map { it.notice }, log, now, settings)

        val next = coming.minOfOrNull { it.at }?.coerceAtMost(now.nextDayStart) ?: now.nextDayStart
        val stillSnoozed = coming.mapNotNull { (it.notice as? Notice.Reminder)?.task?.id }
        store.write(
            after.copy(next = next, snoozed = log.snoozed.filterKeys(stillSnoozed::contains))
        )
        phone.alarm.wakeAt(next)
    }

    /** A process that the alarm just started has not read it yet. No reminder waits long for it. */
    private suspend fun readCalendar(): CalendarSnapshot = withTimeoutOrNull(CALENDAR_WAIT) {
        calendar.first { it != CalendarSnapshot.Reading }
    } ?: CalendarSnapshot.Reading

    /** The first tick after the day boundary moves on what yesterday left behind. */
    private suspend fun openedDay(): Snapshot {
        val before = quests.snapshots.first()
        val opened = before.state.day.lastRolloverDate
        if (opened != null && opened >= before.now.today) return before

        quests.send(Command.StartDay, Surface.NOTIFICATION)
        val after = quests.snapshots.first()
        if (after.state.day.lastRolloverDate == after.now.today) {
            reports.dayOpened(late = after.now.instant - after.now.dayStart)
        }
        return after
    }

    /** Says as much of [due] as the day has room for, and returns the log after that. */
    private suspend fun say(
        due: List<Notice>,
        log: NoticeLog,
        now: Now,
        settings: AppSettings
    ): NoticeLog {
        val sentBefore = if (log.sentOn == now.today) log.sent else 0
        val (sent, capped) = due.fitInto(room = thresholds.noticesPerDay - sentBefore)
        val isQuiet = now.instant.isWithin(ONE_SOUND, after = log.lastSound)
        sent.forEachIndexed { index, notice ->
            phone.notifier.show(
                settings.wording.words.card(notice),
                isSilent = isQuiet || index > 0
            )
        }
        reports.said(sent, capped)
        return log.copy(
            lastSound = if (isQuiet || sent.isEmpty()) log.lastSound else now.instant,
            sentOn = now.today,
            sent = sentBefore + sent.size
        )
    }
}

/** False when [after] is in the future, as after the user set the clock back. */
private fun Instant.isWithin(time: Duration, after: Instant?): Boolean =
    after != null && this - after in Duration.ZERO..<time
