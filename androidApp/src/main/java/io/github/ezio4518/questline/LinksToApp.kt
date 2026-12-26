package io.github.ezio4518.questline

import android.content.Context
import android.content.Intent
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Notice
import io.github.ezio4518.questline.panel.PanelLinks
import io.github.ezio4518.questline.system.NoticeLinks
import io.github.ezio4518.questline.system.eventIntent
import io.github.ezio4518.questline.system.openIfPossible

private const val TASK = "task"
private const val RITUAL = "ritual"
private const val NOTICE = "notice"
private const val PUSH = "push"

/** The ways into the app from outside of it. [MainActivity] reads them with the values below. */
internal class LinksToApp(private val context: Context) : NoticeLinks {
    /** Final Boss needs no place of its own, because the app opens with that question anyway. */
    override fun to(notice: Notice): Intent = when (notice) {
        is Notice.Reminder -> context.appIntent(notice.task.id)
        is Notice.LockIn -> context.appIntent().putExtra(RITUAL, Ritual.LOCK_IN.name)
        is Notice.WrapUp -> context.appIntent().putExtra(RITUAL, Ritual.WRAP_UP.name)
        is Notice.EventSoon -> eventIntent(notice.event)
        is Notice.FinalBoss, Notice.CalendarBroken, Notice.PanelStopped -> context.appIntent()
    }.putExtra(NOTICE, notice.kind.name)

    override fun toPush(id: TaskId): Intent = context.appIntent(id).setAction(PUSH)
}

/** The ways out of the edge panel. */
internal class LinksFromPanel(private val context: Context) : PanelLinks {
    override fun intentFor(task: TaskId?): Intent = context.appIntent(task)

    override fun open(event: EventLink) = context.openIfPossible(eventIntent(event))
}

/** Opens the app, above it the details of [task] when there is one. */
internal fun Context.appIntent(task: TaskId? = null): Intent =
    Intent(this, MainActivity::class.java).putExtra(TASK, task?.value)

internal val Intent.task: TaskId? get() = getStringExtra(TASK)?.let(::TaskId)

internal val Intent.asksForPush: Boolean get() = action == PUSH

internal val Intent.ritual: Ritual?
    get() = Ritual.entries.find { it.name == getStringExtra(RITUAL) }

/** The kind of the notification that was tapped. */
internal val Intent.notice: NoticeKind?
    get() = NoticeKind.entries.find { it.name == getStringExtra(NOTICE) }
