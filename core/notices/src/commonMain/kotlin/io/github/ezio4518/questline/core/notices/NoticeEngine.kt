package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.Snapshot
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.info
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.Notice
import io.github.ezio4518.questline.core.rules.Planned
import io.github.ezio4518.questline.core.rules.agenda
import io.github.ezio4518.questline.core.words.NoticeTexts
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.core.words.text
import io.github.ezio4518.questline.core.words.words
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private enum class Event { NOTICES_DUE, DAY_OPENED }

private enum class Field { COUNT, LATE_S }

private val SNOOZE = 1.hours

/** Reminders this close together make one sound. */
private val ONE_SOUND = 5.minutes

/**
 * Says what is due and sets the alarm for what comes next. Only one alarm is ever set, because
 * every change of a task can move all that comes after it.
 */
class NoticeEngine(
    private val quests: Quests,
    private val settings: SettingsRepository,
    private val store: NoticeLogStore,
    private val alarm: AlarmClock,
    private val notifier: Notifier,
    private val logger: Logger
) {
    private val oneAtATime = Mutex()

    /** For as long as the app runs, every change sets the alarm again. */
    fun startIn(scope: CoroutineScope) {
        scope.launch {
            quests.snapshots.map { it.state }.distinctUntilChanged().collect { tick() }
        }
    }

    /** To be called when the alarm rings, and after everything that makes the phone forget it. */
    suspend fun tick() = update { it }

    /** Reminds of [id] again in an hour. */
    suspend fun snooze(id: TaskId) {
        val until = quests.snapshots.first().now.instant + SNOOZE
        update { it.copy(snoozed = it.snoozed + (id to until)) }
    }

    private suspend fun update(change: (NoticeLog) -> NoticeLog) = oneAtATime.withLock {
        val (state, now) = openedDay()
        val log = change(store.read())
        val (past, coming) = agenda(state, now, log.snoozed).partition { it.at <= now.instant }

        notifier.keepReminders(
            past.mapNotNull {
                (it.notice as? Notice.Reminder)?.task?.id
            }.toSet()
        )
        val waitsSince = log.next
        val due = if (waitsSince == null) emptyList() else past.filter { it.at >= waitsSince }
        if (due.isNotEmpty()) {
            logger.info(Event.NOTICES_DUE) {
                put(Field.COUNT, due.size)
                put(Field.LATE_S, (now.instant - due.first().at).inWholeSeconds)
            }
        }
        val lastSound = say(due, log.lastSound, now.instant)

        val next = coming.minOfOrNull { it.at }?.coerceAtMost(now.nextDayStart) ?: now.nextDayStart
        val stillSnoozed = coming.mapNotNull { (it.notice as? Notice.Reminder)?.task?.id }
        store.write(NoticeLog(next, log.snoozed.filterKeys(stillSnoozed::contains), lastSound))
        alarm.wakeAt(next)
    }

    /** The first tick after the day boundary moves on what yesterday left behind. */
    private suspend fun openedDay(): Snapshot {
        val before = quests.snapshots.first()
        val opened = before.state.day.lastRolloverDate
        if (opened != null && opened >= before.now.today) return before

        quests.send(Command.StartDay, Surface.NOTIFICATION)
        val after = quests.snapshots.first()
        if (after.state.day.lastRolloverDate == after.now.today) {
            logger.info(Event.DAY_OPENED) {
                put(Field.LATE_S, (after.now.instant - after.now.dayStart).inWholeSeconds)
            }
        }
        return after
    }

    /** Returns when the last sound was. */
    private suspend fun say(due: List<Planned>, lastSound: Instant?, now: Instant): Instant? {
        if (due.isEmpty()) return lastSound
        val words = settings.settings.first().wording.words
        val isQuiet = lastSound != null && now - lastSound in ZERO_TO_ONE_SOUND
        due.forEachIndexed { index, planned ->
            notifier.show(words.card(planned.notice), isSilent = isQuiet || index > 0)
        }
        return if (isQuiet) lastSound else now
    }

    private companion object {
        /** After the user sets the clock back, the last sound can be in the future. */
        val ZERO_TO_ONE_SOUND = 0.minutes..<ONE_SOUND
    }
}

private fun Words.card(notice: Notice): NoticeCard = when (notice) {
    is Notice.Reminder -> NoticeCard(
        notice = notice,
        title = reminder(notice.task.title),
        text = listOfNotNull(tier(notice.task.tier), notice.task.reminderTime?.text())
            .joinToString(" · "),
        buttons = listOf(
            NoticeButton(NoticeAction.DONE, done),
            NoticeButton(NoticeAction.SNOOZE, NoticeTexts.SNOOZE),
            NoticeButton(if (notice.pushAsks) NoticeAction.PUSH_IN_APP else NoticeAction.PUSH, push)
        )
    )
}
