package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.Task
import kotlin.time.Instant

/** Something that the app says by itself, while nobody has it open. */
sealed interface Notice {
    val kind: NoticeKind

    /** Two with the same key are about the same thing, so the newer one replaces the older one. */
    val key: String get() = kind.name

    /** @property pushAsks whether a push needs an answer first, which only the app can ask for. */
    data class Reminder(val task: Task, val pushAsks: Boolean = false) : Notice {
        override val kind get() = NoticeKind.REMINDER
        override val key get() = task.id.value
    }

    data class LockIn(val main: Int) : Notice {
        override val kind get() = NoticeKind.LOCK_IN
    }

    data class WrapUp(val done: Int, val left: Int) : Notice {
        override val kind get() = NoticeKind.WRAP_UP
    }

    /** @property titles the tasks that need a decision, at least one. */
    data class FinalBoss(val titles: List<String>) : Notice {
        override val kind get() = NoticeKind.FINAL_BOSS
    }

    /** Comes from the phone and is in no [agenda]. */
    data object PanelStopped : Notice {
        override val kind get() = NoticeKind.PANEL_STOPPED
    }
}

/**
 * A [notice] and when it is due.
 *
 * @property until when it is too late to say it, for example because the phone was off.
 */
data class Planned(val at: Instant, val notice: Notice, val until: Instant = Instant.DISTANT_FUTURE)

/**
 * What may be said when there is [room] for so many today, and then the rest. A reminder always may,
 * because the user asked for it, but it takes up room.
 */
fun List<Notice>.fitInto(room: Int): Pair<List<Notice>, List<Notice>> {
    val (reminders, others) = partition { it is Notice.Reminder }
    val left = (room - reminders.size).coerceAtLeast(0)
    return reminders + others.take(left) to others.drop(left)
}
