package io.github.ezio4518.questline.feature.details

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.words.DetailsTexts
import io.github.ezio4518.questline.core.words.minutesText
import io.github.ezio4518.questline.core.words.text
import io.github.ezio4518.questline.core.words.textSeenFrom
import io.github.ezio4518.questline.feature.components.Place
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.RowGroup
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.TaskBadges
import io.github.ezio4518.questline.feature.components.TaskMenu
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.ValueRow
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlinx.datetime.LocalDate

/** All of one task. A done task only shows, until it is taken back. */
@Composable
fun DetailsScreen(
    state: DetailsState.Shown,
    onAction: (TaskAction) -> Unit,
    onEdit: ((TaskDetails) -> TaskDetails) -> Unit,
    steps: StepActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    messageBar: @Composable () -> Unit = {}
) {
    var editing by rememberSaveable { mutableStateOf<Field?>(null) }
    val task = state.task
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(task, onAction, onBack) },
        snackbarHost = messageBar
    ) { insets ->
        Column(
            modifier = Modifier
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl)
        ) {
            Title(task, onClick = { editing = Field.TITLE })
            Fields(state, onAction, onOpen = { editing = it })
            Notes(state.details.notes, !task.isDone, onClick = { editing = Field.NOTES })
            if (state.steps.isNotEmpty() || !task.isDone) {
                Checklist(state.steps, !task.isDone, steps)
            }
            if (state.pushes.isNotEmpty()) PushHistory(state.pushes, state.today)
            Buttons(task, onAction, Modifier.align(Alignment.End))
        }
    }
    editing?.takeIf { !task.isDone }?.let { field ->
        FieldDialog(
            field = field,
            details = state.details,
            today = state.today,
            onEdit = {
                editing = null
                onEdit(it)
            },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun TopBar(task: TaskRowState, onAction: (TaskAction) -> Unit, onBack: () -> Unit) {
    val words = QuestlineTheme.words
    val insets = ScaffoldDefaults.contentWindowInsets
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    Row(
        modifier = Modifier.windowInsetsPadding(insets).padding(horizontal = Spacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) { Icon(QuestlineIcons.Back, words.back) }
        Spacer(Modifier.weight(1f))
        TaskMenu(task, onAction, description = words.more)
    }
}

@Composable
private fun Title(task: TaskRowState, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            // A task has no tier in the Vault. It starts in Side Quest when it leaves.
            text = with(QuestlineTheme.words) {
                if (task.place == Place.VAULT) vault else tier(task.tier)
            },
            color = if (task.tier == Tier.MAIN &&
                task.place != Place.VAULT
            ) {
                colors.primary
            } else {
                colors.onSurfaceVariant
            },
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = task.title,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(!task.isDone, role = Role.Button, onClick = onClick)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium
        )
        TaskBadges(task)
    }
}

@Composable
private fun Fields(
    state: DetailsState.Shown,
    onAction: (TaskAction) -> Unit,
    onOpen: (Field) -> Unit
) {
    val words = QuestlineTheme.words
    val details = state.details
    val canEdit = !state.task.isDone

    @Composable
    fun FieldRow(field: Field, title: String, value: String?) =
        ValueRow(title, value ?: DetailsTexts.NONE, { onOpen(field) }, enabled = canEdit)

    RowGroup(DetailsTexts.DETAILS) {
        ValueRow(
            title = DetailsTexts.PLANNED,
            value = state.plannedDate?.textSeenFrom(state.today) ?: words.vault,
            onClick = { onAction(TaskAction.PickDate(state.task.id)) },
            enabled = canEdit
        )
        FieldRow(Field.DUE, DetailsTexts.DUE_DATE, details.dueDate?.textSeenFrom(state.today))
        FieldRow(Field.REMINDER, DetailsTexts.REMINDER, details.reminderTime?.text())
        FieldRow(Field.ESTIMATE, DetailsTexts.ESTIMATE, details.estimateMin?.let(::minutesText))
        FieldRow(Field.REPEAT, DetailsTexts.REPEAT, details.repeatRule?.text())
    }
}

@Composable
private fun Notes(notes: String?, canEdit: Boolean, onClick: () -> Unit) {
    if (notes == null && !canEdit) return
    RowGroup(DetailsTexts.NOTES) {
        Text(
            text = notes ?: DetailsTexts.ADD_NOTES,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(canEdit, role = Role.Button, onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(Spacing.l),
            color = with(MaterialTheme.colorScheme) {
                if (notes == null) onSurfaceVariant else onSurface
            },
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun PushHistory(pushes: List<PushEvent>, today: LocalDate) {
    RowGroup(DetailsTexts.PUSH_HISTORY) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            for (push in pushes) {
                Text(push.text(today), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** What the user does most often to a task in this place. The menu has the rest. */
@Composable
private fun Buttons(
    task: TaskRowState,
    onAction: (TaskAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val words = QuestlineTheme.words
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        when (task.place) {
            Place.TODAY ->
                FilledTonalButton({ onAction(TaskAction.Push(task.id)) }) { Text(words.push) }

            Place.UPCOMING, Place.VAULT ->
                FilledTonalButton({ onAction(TaskAction.PlanToday(task.id)) }) {
                    Text(words.doItToday)
                }

            Place.DONE -> Unit
        }
        Button({ onAction(TaskAction.ChangeDone(task.id, !task.isDone)) }) {
            Text(if (task.isDone) words.notDone else words.done)
        }
    }
}

@Preview
@Composable
private fun DetailsPreview() {
    val today = LocalDate(2026, 12, 24)
    QuestlineTheme {
        DetailsScreen(
            state = DetailsState.Shown(
                today = today,
                task = TaskRowState(TaskId("a"), "Submit visa form", Tier.MAIN, overdue = true),
                details = TaskDetails("Submit visa form", notes = "The photo is in the folder"),
                plannedDate = today
            ),
            onAction = {},
            onEdit = {},
            steps = StepActions({}, { _, _ -> }, {}),
            onBack = {}
        )
    }
}
