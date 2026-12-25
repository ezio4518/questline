package io.github.ezio4518.questline.feature.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.words.DetailsTexts
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.RowGroup
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

@Composable
internal fun Checklist(
    steps: List<ChecklistItem>,
    canEdit: Boolean,
    actions: StepActions,
    modifier: Modifier = Modifier
) {
    RowGroup(DetailsTexts.CHECKLIST, modifier) {
        for (step in steps) Step(step, canEdit, actions)
        if (canEdit && steps.size < ChecklistItem.MAX_PER_TASK) NewStep(steps.size, actions.onAdd)
    }
}

@Composable
private fun Step(step: ChecklistItem, canEdit: Boolean, actions: StepActions) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .toggleable(step.done, canEdit, Role.Checkbox) { actions.onTick(step.id, it) }
                .heightIn(min = 48.dp)
                .padding(start = Spacing.l, top = Spacing.s, bottom = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = step.done, onCheckedChange = null, enabled = canEdit)
            Text(
                text = step.title,
                color = if (step.done) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (step.done) TextDecoration.LineThrough else null,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        if (canEdit) {
            IconButton(onClick = { actions.onRemove(step.id) }) {
                Icon(QuestlineIcons.Close, QuestlineTheme.words.removeToken(step.title))
            }
        }
    }
}

/**
 * It keeps the keyboard open, because a list is rarely one step. Each of the [count] steps above
 * pushes the field down, so it comes back above the keyboard.
 */
@Composable
private fun NewStep(count: Int, onAdd: (String) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    var hasFocus by remember { mutableStateOf(false) }
    val intoView = remember { BringIntoViewRequester() }
    LaunchedEffect(count) { if (hasFocus) intoView.bringIntoView() }
    val add = {
        if (typed.isNotBlank()) {
            onAdd(typed)
            typed = ""
        }
    }
    TextField(
        value = typed,
        onValueChange = { typed = it },
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(intoView)
            .onFocusChanged { hasFocus = it.isFocused },
        placeholder = { Text(DetailsTexts.ADD_STEP) },
        trailingIcon = {
            IconButton(onClick = add, enabled = typed.isNotBlank()) {
                Icon(QuestlineIcons.Add, QuestlineTheme.words.add)
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { add() }),
        singleLine = true,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}
