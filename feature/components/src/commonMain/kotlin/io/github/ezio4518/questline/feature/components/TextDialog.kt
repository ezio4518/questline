package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.window.DialogProperties
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

private const val MAX_LINES = 8

/**
 * A field to change a text in. A tap beside it doesn't close it, because that would lose what was
 * typed.
 *
 * @param isOneLine the keyboard saves with its Done key, and no line break gets in.
 * @param canSave false for a text that is no answer yet.
 * @param problem what to say about a text that can't be saved, or null.
 * @param message stands above the field.
 */
@Composable
fun TextDialog(
    title: String,
    text: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isOneLine: Boolean = false,
    canSave: (String) -> Boolean = { true },
    problem: (String) -> String? = { null },
    message: String? = null,
    saveText: String = QuestlineTheme.words.save
) {
    val words = QuestlineTheme.words
    val focus = remember { FocusRequester() }
    var typed by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(text, TextRange(text.length)))
    }
    val wrong = problem(typed.text)
    val isReady = wrong == null && canSave(typed.text)
    val save = { if (isReady) onSave(typed.text.trim()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = save, enabled = isReady) { Text(saveText) }
        },
        modifier = modifier,
        dismissButton = { TextButton(onClick = onDismiss) { Text(words.cancel) } },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                message?.let { Text(it) }
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    supportingText = wrong?.let { { Text(it) } },
                    isError = wrong != null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = if (isOneLine) ImeAction.Done else ImeAction.Default
                    ),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    singleLine = isOneLine,
                    maxLines = if (isOneLine) 1 else MAX_LINES
                )
            }
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        properties = DialogProperties(dismissOnClickOutside = false)
    )
}
