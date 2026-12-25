package io.github.ezio4518.questline.feature.settings

import androidx.compose.runtime.Composable
import io.github.ezio4518.questline.core.model.NoticeHealth
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.words.NoticeTexts
import io.github.ezio4518.questline.feature.components.RowGroup
import io.github.ezio4518.questline.feature.components.SwitchRow
import io.github.ezio4518.questline.feature.components.ValueRow
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme

/** What the app may say. The first two are switches on a screen of Android. */
@Composable
internal fun NoticeRows(
    health: NoticeHealth,
    muted: Set<NoticeKind>,
    alarmsNeedPermission: Boolean,
    onChange: OnChange,
    onOpen: () -> Unit,
    onAlarmsOpen: () -> Unit
) {
    RowGroup(NoticeTexts.TITLE) {
        ValueRow(
            title = NoticeTexts.ON_THIS_PHONE,
            value = if (health.isAllowed) NoticeTexts.ALLOWED else NoticeTexts.BLOCKED,
            onClick = onOpen,
            detail = NoticeTexts.ON_THIS_PHONE_DETAIL.takeIf { !health.isAllowed }
        )
        if (alarmsNeedPermission) {
            ValueRow(
                title = NoticeTexts.EXACT,
                value = if (health.isExact) NoticeTexts.EXACT_ON else NoticeTexts.EXACT_OFF,
                onClick = onAlarmsOpen,
                detail = NoticeTexts.EXACT_DETAIL.takeIf { !health.isExact }
            )
        }
        for (kind in NoticeKind.entries) {
            SwitchRow(
                title = NoticeTexts.name(kind, QuestlineTheme.words),
                checked = kind !in muted,
                onCheckedChange = { on ->
                    onChange {
                        val others = it.mutedNotices - kind
                        it.copy(mutedNotices = if (on) others else others + kind)
                    }
                },
                detail = NoticeTexts.detail(kind)
            )
        }
    }
}
