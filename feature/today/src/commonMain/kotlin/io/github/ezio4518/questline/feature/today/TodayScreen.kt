package io.github.ezio4518.questline.feature.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.core.words.freeTimeText
import io.github.ezio4518.questline.core.words.longText
import io.github.ezio4518.questline.feature.components.CleanSweepCard
import io.github.ezio4518.questline.feature.components.Notice
import io.github.ezio4518.questline.feature.components.ProgressRing
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.QuickAddBar
import io.github.ezio4518.questline.feature.components.QuickAddSheet
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.UpNextChip
import io.github.ezio4518.questline.feature.components.taskRows
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import io.github.ezio4518.questline.feature.components.tierList

/**
 * The day at a glance. It draws [today] and reports what the user does. Only two things live here,
 * because nobody else needs them: whether the done tasks are unfolded, and whether the quick-add
 * sheet is open.
 */
@Composable
fun TodayScreen(
    today: TodayState,
    onAction: (TaskAction) -> Unit,
    onAdd: (QuickAdd) -> Unit,
    modifier: Modifier = Modifier,
    messageBar: @Composable () -> Unit = {}
) {
    var showDone by rememberSaveable { mutableStateOf(false) }
    var isAdding by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        snackbarHost = messageBar,
        bottomBar = {
            QuickAddBar(
                onClick = { isAdding = true },
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(
                        ScaffoldDefaults.contentWindowInsets
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    )
                    .padding(horizontal = Spacing.l, vertical = Spacing.m)
            )
        }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets),
            contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.l)
        ) {
            item(key = "header", contentType = "header") { TodayHeader(today) }
            tasks(today, onAction)
            if (today.done.isNotEmpty()) {
                item(key = "done", contentType = "fold") {
                    DoneFold(
                        count = today.done.size,
                        isOpen = showDone,
                        onToggle = { showDone = !showDone },
                        modifier = Modifier.animateItem()
                    )
                }
                if (showDone) taskRows(today.done, onAction)
            }
        }
    }

    if (isAdding) {
        QuickAddSheet(
            today = today.date,
            onAdd = {
                isAdding = false
                onAdd(it)
            },
            onDismiss = { isAdding = false }
        )
    }
}

private fun LazyListScope.tasks(today: TodayState, onAction: (TaskAction) -> Unit) {
    if (today.isEmpty) {
        item(key = "empty", contentType = "empty") { EmptyDay(Modifier.animateItem()) }
        return
    }
    for (list in today.tiers) {
        if (list.tier == Tier.MAIN && today.isSwept) {
            item(key = "swept", contentType = "swept") {
                CleanSweepCard(Modifier.animateItem().padding(top = Spacing.l))
            }
        } else {
            tierList(list, onAction)
        }
    }
}

@Composable
private fun TodayHeader(today: TodayState) {
    val words = QuestlineTheme.words
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column {
            DateLine(today)
            Text(
                text = words.greeting(today.name),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.displaySmall
            )
        }
        if (today.allDay.isNotEmpty()) AllDayEvents(today.allDay)
        if (today.calendarExpired) Notice(words.calendarExpired, QuestlineIcons.SyncProblem)
        today.upNext?.let { UpNextChip(it) }
        if (today.mainTotal > 0 || today.freeTime != null) Progress(today)
        today.stackedCap?.let { Notice(words.stacked(it), QuestlineIcons.Warning) }
    }
}

@Composable
private fun DateLine(today: TodayState) {
    val streak = today.streak
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = today.date.longText(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        if (streak != null) {
            Text(
                text = QuestlineTheme.words.streak(streak),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@Composable
private fun AllDayEvents(titles: List<String>) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        for (title in titles) {
            Row(
                modifier = Modifier
                    .background(colors.surfaceContainerHigh, CircleShape)
                    .padding(horizontal = Spacing.m, vertical = Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = QuestlineIcons.AllDay,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.primary
                )
                Text(title, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** The ring, and beside it the same in words with the free time. */
@Composable
private fun Progress(today: TodayState) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (today.mainTotal > 0) ProgressRing(today.mainDone, today.mainTotal)
        Column {
            if (today.mainTotal > 0) {
                Text(
                    text = QuestlineTheme.words.mainDone(today.mainDone, today.mainTotal),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            today.freeTime?.let {
                Text(
                    text = freeTimeText(it),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun EmptyDay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(QuestlineTheme.words.emptyToday, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun DoneFold(
    count: Int,
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val green = QuestlineTheme.signals.done
    val turn by animateFloatAsState(if (isOpen) OPEN_TURN else 0f)
    Row(
        modifier = modifier
            .padding(top = Spacing.s)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics {
                val toggle = {
                    onToggle()
                    true
                }
                if (isOpen) collapse(action = toggle) else expand(action = toggle)
            }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = QuestlineIcons.ChevronRight,
            contentDescription = null,
            modifier = Modifier.rotate(turn),
            tint = green
        )
        Text(
            text = "${QuestlineTheme.words.doneToday} · $count",
            color = green,
            style = MaterialTheme.typography.titleSmall
        )
    }
}

private const val OPEN_TURN = 90f

@Preview
@Composable
private fun TodayScreenPreview() {
    QuestlineTheme {
        TodayScreen(sampleToday(), onAction = {}, onAdd = {})
    }
}
