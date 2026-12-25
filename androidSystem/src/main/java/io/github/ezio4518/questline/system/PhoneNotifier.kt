package io.github.ezio4518.questline.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.notices.NoticeAction
import io.github.ezio4518.questline.core.notices.NoticeCard
import io.github.ezio4518.questline.core.notices.Notifier
import io.github.ezio4518.questline.core.rules.Notice
import io.github.ezio4518.questline.core.words.NoticeTexts

private const val REMINDERS = "reminders"

/** Every reminder has this id, and the task as its tag. */
private const val REMINDER_ID = 1
private const val SUMMARY_ID = 2

class PhoneNotifier(private val context: Context, private val links: NoticeLinks) : Notifier {
    private val manager = context.getSystemService(NotificationManager::class.java)

    override fun show(card: NoticeCard, isSilent: Boolean) = when (val notice = card.notice) {
        is Notice.Reminder -> {
            manager.createNotificationChannel(
                NotificationChannel(
                    REMINDERS,
                    NoticeTexts.REMINDERS,
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
            val others = shownReminders() - notice.task.id.value
            manager.notify(notice.task.id.value, REMINDER_ID, reminder(card, notice, isSilent))
            if (others.isNotEmpty()) manager.notify(SUMMARY_ID, summary())
            Unit
        }
    }

    override fun keepReminders(tasks: Set<TaskId>) {
        val (stay, go) = shownReminders().partition { tag -> tasks.any { it.value == tag } }
        go.forEach { manager.cancel(it, REMINDER_ID) }
        if (stay.isEmpty()) manager.cancel(SUMMARY_ID)
    }

    private fun shownReminders(): Set<String> =
        manager.activeNotifications.filter { it.id == REMINDER_ID }.mapNotNull { it.tag }.toSet()

    private fun reminder(card: NoticeCard, notice: Notice.Reminder, isSilent: Boolean) =
        NotificationCompat.Builder(context, REMINDERS)
            .setSmallIcon(R.drawable.ic_notice)
            .setContentTitle(card.title)
            .setContentText(card.text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setGroup(REMINDERS)
            .setSilent(isSilent)
            .setAutoCancel(true)
            .setContentIntent(activity(links.toTask(notice.task.id), notice.task.id))
            .apply {
                card.buttons.forEach { (action, label) ->
                    addAction(0, label, onTap(action, notice.task.id))
                }
            }
            .build()

    /** The line above a group. Android shows no group without one. It never makes a sound. */
    private fun summary(): Notification = NotificationCompat.Builder(context, REMINDERS)
        .setSmallIcon(R.drawable.ic_notice)
        .setContentTitle(NoticeTexts.REMINDERS)
        .setGroup(REMINDERS)
        .setGroupSummary(true)
        .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
        .setAutoCancel(true)
        .build()

    private fun onTap(action: NoticeAction, task: TaskId): PendingIntent = when (action) {
        // Android doesn't let a receiver open a screen, so this one goes straight to the app.
        NoticeAction.PUSH_IN_APP -> activity(links.toPush(task), task)
        else -> PendingIntent.getBroadcast(
            context,
            0,
            NoticeButtonReceiver.intent(context, action, task).markedWith(task),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun activity(intent: Intent, task: TaskId): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        intent.markedWith(task),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}

/** Android takes two intents for the same one when only their extras differ, but not their data. */
private fun Intent.markedWith(task: TaskId): Intent =
    setData(Uri.fromParts("questline", task.value, null))
