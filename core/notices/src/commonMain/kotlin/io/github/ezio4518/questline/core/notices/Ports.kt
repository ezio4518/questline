package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Notice
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/**
 * A [notice] in the words of the user.
 *
 * @property kindName what the settings of the phone call notifications like this one.
 */
data class NoticeCard(
    val notice: Notice,
    val kindName: String,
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
    PUSH_IN_APP,

    /** Opens the app, like a tap on the notification itself. */
    OPEN
}

/** Port for the notifications of the phone. */
interface Notifier {
    /** Shows [card], or puts it in the place of the older one about the same thing. */
    fun show(card: NoticeCard, isSilent: Boolean)

    fun hide(notice: Notice)

    /** Takes away all but the ones with these [keys]. */
    fun keep(keys: Set<String>)
}

/** Port for the one alarm that wakes the app. */
fun interface AlarmClock {
    /** Replaces the alarm before. */
    fun wakeAt(instant: Instant)
}

/**
 * What has to outlive the app.
 *
 * @property next the moment that the alarm is set for. Once it is over, what was due since then
 * hasn't been said yet.
 * @property lastSound when a notification last made a sound.
 * @property sentOn the day that [sent] counts for.
 * @property panelSaid when the app last said that the panel stopped.
 */
data class NoticeLog(
    val next: Instant? = null,
    val snoozed: Map<TaskId, Instant> = emptyMap(),
    val lastSound: Instant? = null,
    val sentOn: LocalDate? = null,
    val sent: Int = 0,
    val panelSaid: Instant? = null
)

/** Port for the place where the [NoticeLog] is kept. */
interface NoticeLogStore {
    suspend fun read(): NoticeLog

    suspend fun write(log: NoticeLog)
}
