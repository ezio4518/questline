package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.rules.Notice
import io.github.ezio4518.questline.core.words.NoticeTexts
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.core.words.text

internal fun Words.card(notice: Notice): NoticeCard {
    val name = NoticeTexts.name(notice.kind, this)
    return when (notice) {
        is Notice.Reminder -> NoticeCard(
            notice = notice,
            kindName = name,
            title = notices.reminder(notice.task.title),
            text = listOfNotNull(tier(notice.task.tier), notice.task.reminderTime?.text())
                .joinToString(" · "),
            buttons = reminderButtons(notice)
        )

        is Notice.LockIn ->
            NoticeCard(notice, name, rituals.name(Ritual.LOCK_IN), rituals.lockInLine(notice.main))

        is Notice.WrapUp -> NoticeCard(
            notice = notice,
            kindName = name,
            title = rituals.name(Ritual.WRAP_UP),
            text = rituals.wrapUpLine(notice.done, notice.left)
        )

        is Notice.FinalBoss ->
            NoticeCard(notice, name, notices.finalBoss, notices.finalBossLine(notice.titles))

        Notice.PanelStopped -> NoticeCard(
            notice = notice,
            kindName = name,
            title = NoticeTexts.PANEL,
            text = NoticeTexts.PANEL_STOPPED,
            buttons = listOf(NoticeButton(NoticeAction.OPEN, NoticeTexts.FIX))
        )
    }
}

private fun Words.reminderButtons(notice: Notice.Reminder) = listOf(
    NoticeButton(NoticeAction.DONE, done),
    NoticeButton(NoticeAction.SNOOZE, NoticeTexts.SNOOZE),
    NoticeButton(if (notice.pushAsks) NoticeAction.PUSH_IN_APP else NoticeAction.PUSH, push)
)
