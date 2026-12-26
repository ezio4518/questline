package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.core.words.DetailsTexts
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.core.words.minutesText
import io.github.ezio4518.questline.core.words.text
import io.github.ezio4518.questline.core.words.textSeenFrom
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import io.github.ezio4518.questline.feature.components.theme.mainRow
import kotlinx.datetime.LocalDate

/**
 * The quick-add line, with everything it understood shown live.
 *
 * The caller keeps [input] and passes the new one back after [onInputChange]. Only the place of the
 * cursor lives here.
 *
 * @param fieldModifier for the text field alone, such as a request for the keyboard.
 * @param hint says where the task goes when no day is typed.
 * @param notes come with the task and can't be changed here.
 */
@Composable
fun QuickAddForm(
    input: QuickAddInput,
    today: LocalDate,
    onInputChange: (QuickAddInput) -> Unit,
    onAdd: (QuickAdd) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    hint: String = QuestlineTheme.words.quickAddDefault,
    notes: String? = null
) {
    val words = QuestlineTheme.words
    val read = remember(input, today) { input.read(today) }
    Column(
        // On a phone held sideways the keyboard leaves less height than the form needs.
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Text(words.newTask, style = MaterialTheme.typography.titleLarge)
        Text(
            text = words.quickAddHelp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        QuickAddField(
            input = input,
            read = read,
            onInputChange = onInputChange,
            onAdd = onAdd,
            modifier = fieldModifier
        )
        Understood(input.text, read, today, hint, onTokenRemove = {
            onInputChange(input.without(it))
        })
        notes?.let {
            Text(
                text = "${DetailsTexts.NOTES}: $it",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                overflow = TextOverflow.Ellipsis,
                maxLines = 2,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Row(
            modifier = Modifier.align(Alignment.End),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            TextButton(onClick = onCancel) { Text(words.cancel) }
            Button(onClick = { onAdd(read) }, enabled = read.canBeAdded) { Text(words.add) }
        }
    }
}

@Composable
private fun QuickAddField(
    input: QuickAddInput,
    read: QuickAdd,
    onInputChange: (QuickAddInput) -> Unit,
    onAdd: (QuickAdd) -> Unit,
    modifier: Modifier = Modifier
) {
    val words = QuestlineTheme.words
    val colors = MaterialTheme.colorScheme
    val addIfPossible = { if (read.canBeAdded) onAdd(read) }
    // With a plain String the cursor jumps to the start of the text when the phone is turned.
    var typed by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(input.text.withCursorAtEnd())
    }
    OutlinedTextField(
        value = typed.takeIf { it.text == input.text } ?: input.text.withCursorAtEnd(),
        onValueChange = {
            typed = it
            if (it.text != input.text) onInputChange(input.edited(it.text))
        },
        // A real keyboard doesn't send ImeAction.Done. Its Enter would only start a new line.
        modifier = modifier.fillMaxWidth().onPreviewKeyEvent { event ->
            if (event.isEnter && event.type == KeyEventType.KeyDown) addIfPossible()
            event.isEnter
        },
        placeholder = { Text(words.quickAddExample) },
        supportingText = if (read.isTooLong) {
            { Text(words.titleTooLong) }
        } else {
            null
        },
        isError = read.isTooLong,
        visualTransformation = TokenHighlight(
            ranges = read.tokens.map { it.range },
            style = SpanStyle(color = colors.primary, background = colors.mainRow)
        ),
        // Autocorrect would turn `tmrw` into another word.
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { addIfPossible() }),
        maxLines = 3,
        shape = MaterialTheme.shapes.small
    )
}

private fun String.withCursorAtEnd() = TextFieldValue(this, TextRange(length))

private val KeyEvent.isEnter: Boolean get() = key == Key.Enter || key == Key.NumPadEnter

/** A chip for each part that was understood. A tap puts the part back into the title. */
@Composable
private fun Understood(
    text: String,
    read: QuickAdd,
    today: LocalDate,
    hint: String,
    onTokenRemove: (QuickAdd.Token) -> Unit
) {
    val words = QuestlineTheme.words
    val colors = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (read.tokens.isEmpty()) {
            Text(
                text = hint,
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        for (token in read.tokens) {
            val label = read.label(token, text, words, today)
            InputChip(
                selected = false,
                onClick = { onTokenRemove(token) },
                label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                modifier = Modifier.semantics { contentDescription = words.removeToken(label) },
                trailingIcon = {
                    Icon(
                        imageVector = QuestlineIcons.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = CircleShape,
                colors = InputChipDefaults.inputChipColors(
                    containerColor = colors.surfaceContainerHighest,
                    labelColor = colors.onSurface
                ),
                border = null
            )
        }
    }
}

private fun QuickAdd.label(
    token: QuickAdd.Token,
    typed: String,
    words: Words,
    today: LocalDate
): String = when (token.kind) {
    QuickAdd.Kind.DATE -> plannedDate.textSeenFrom(today)
    QuickAdd.Kind.TIME -> reminderTime?.text()
    QuickAdd.Kind.TIER -> words.tier(QuickAdd.tierOf(typed.substring(token.range)))
    QuickAdd.Kind.REPEAT -> repeatRule?.text()
    QuickAdd.Kind.ESTIMATE -> estimateMin?.let(::minutesText)
}.orEmpty()

/** Colours the understood parts inside the text field, and leaves the text itself alone. */
private data class TokenHighlight(val ranges: List<IntRange>, val style: SpanStyle) :
    VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = buildAnnotatedString {
            append(text)
            ranges.filter { it.last < text.length }
                .forEach { addStyle(style, start = it.first, end = it.last + 1) }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

@Preview
@Composable
private fun QuickAddFormPreview() {
    var input by remember { mutableStateOf(QuickAddInput("pay rent tmrw 9am !")) }
    QuestlineTheme {
        QuickAddForm(
            input = input,
            today = LocalDate(2026, 12, 24),
            onInputChange = { input = it },
            onAdd = {},
            onCancel = {}
        )
    }
}
