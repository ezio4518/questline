package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlinx.datetime.LocalDate

/**
 * The bar at the bottom of a screen, and the sheet that it opens.
 *
 * @param hint says where a task goes when no day is typed.
 */
@Composable
fun QuickAdder(
    today: LocalDate,
    onAdd: (QuickAdd) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = QuestlineTheme.words.quickAddDefault
) {
    var isAdding by rememberSaveable { mutableStateOf(false) }
    QuickAddBar(
        onClick = { isAdding = true },
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                ScaffoldDefaults.contentWindowInsets
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(horizontal = Spacing.l, vertical = Spacing.m)
    )
    if (isAdding) {
        QuickAddSheet(
            today = today,
            hint = hint,
            onAdd = {
                isAdding = false
                onAdd(it)
            },
            onDismiss = { isAdding = false }
        )
    }
}

/** Looks like a text field, and only opens the real one. */
@Composable
fun QuickAddBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(QuestlineIcons.Add, contentDescription = null, tint = colors.primary)
            Text(
                text = QuestlineTheme.words.addTask,
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

/**
 * Keeps what the user types, also when the phone is turned, and opens the keyboard at once.
 *
 * @param start stands in the field at first.
 * @param notes come with the task and can't be changed here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    today: LocalDate,
    onAdd: (QuickAdd) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String = QuestlineTheme.words.quickAddDefault,
    start: QuickAddInput = QuickAddInput(),
    notes: String? = null
) {
    var input by rememberSaveable(stateSaver = QuickAddInput.Saver) {
        mutableStateOf(start)
    }
    val focus = remember { FocusRequester() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        QuickAddForm(
            input = input,
            today = today,
            onInputChange = { input = it },
            onAdd = onAdd,
            onCancel = onDismiss,
            hint = hint,
            notes = notes,
            modifier = Modifier.padding(bottom = Spacing.l),
            fieldModifier = Modifier.focusRequester(focus)
        )
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}

@Preview
@Composable
private fun QuickAddBarPreview() {
    QuestlineTheme { QuickAddBar(onClick = {}) }
}
