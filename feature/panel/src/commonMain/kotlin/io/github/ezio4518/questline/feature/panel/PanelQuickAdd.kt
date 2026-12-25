package io.github.ezio4518.questline.feature.panel

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.feature.components.QuickAddForm
import io.github.ezio4518.questline.feature.components.QuickAddInput
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlinx.datetime.LocalDate

/** The quick-add line above the keyboard, which opens with it. */
@Composable
internal fun PanelQuickAdd(
    draft: QuickAddInput,
    today: LocalDate,
    onDraftChange: (QuickAddInput?) -> Unit,
    onAdd: (QuickAdd) -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = remember { FocusRequester() }
    val cancel = { onDraftChange(null) }
    PanelSheet(cancel, modifier) {
        QuickAddForm(
            input = draft,
            today = today,
            onInputChange = onDraftChange,
            onAdd = onAdd,
            onCancel = cancel,
            modifier = Modifier.padding(vertical = Spacing.l),
            fieldModifier = Modifier.focusRequester(focus)
        )
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}
