package io.github.ezio4518.questline.feature.settings

import androidx.compose.runtime.Composable
import io.github.ezio4518.questline.core.model.NoticeHealth
import io.github.ezio4518.questline.core.words.NoticeTexts
import io.github.ezio4518.questline.feature.components.RowGroup
import io.github.ezio4518.questline.feature.components.ValueRow

/** What the phone allows. Both are switches on a screen of Android. */
@Composable
internal fun NoticeRows(
    health: NoticeHealth,
    alarmsNeedPermission: Boolean,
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
    }
}
