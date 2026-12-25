package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Notice
import kotlin.time.Instant

/** A [notice] in the words of the user. */
data class NoticeCard(
    val notice: Notice,
    val title: String,
    val text: String,
    val buttons: List<NoticeButton> = emptyList()
)

data class NoticeButton(val action: NoticeAction, val label: String)

enum class NoticeAction {
    DONE,
    SNOOZE,
    PUSH,

    /** Opens the app, which asks what the push needs to know. */
    PUSH_IN_APP
}

/** Port for the notifications of the phone. */
interface Notifier {
    /** Shows [card], or puts it in the place of the older one about the same thing. */
    fun show(card: NoticeCard, isSilent: Boolean)

    /** Takes away the reminders of all tasks but [tasks]. */
    fun keepReminders(tasks: Set<TaskId>)
}

/** Port for the one alarm that wakes the app. */
fun interface AlarmClock {
    /** Replaces the alarm before. Null for none. */
    fun wakeAt(instant: Instant?)
}

/**
 * What has to outlive the app.
 *
 * @property next the moment that the alarm is set for. Once it is over, what was due since then
 * hasn't been said yet.
 * @property lastSound when a notification last made a sound.
 */
data class NoticeLog(
    val next: Instant? = null,
    val snoozed: Map<TaskId, Instant> = emptyMap(),
    val lastSound: Instant? = null
)

/** Port for the place where the [NoticeLog] is kept. */
interface NoticeLogStore {
    suspend fun read(): NoticeLog

    suspend fun write(log: NoticeLog)
}
