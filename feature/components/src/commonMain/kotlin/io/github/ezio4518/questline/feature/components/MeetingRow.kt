package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.words.CalendarTexts
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

private val ANSWERS = listOf(CalendarTexts.MAKE_TASK to true, CalendarTexts.NO_TASK to false)

/** An event among the tasks. It has no card and no checkbox, so nobody takes it for one of them. */
@Composable
fun MeetingRow(meeting: MeetingState, actions: MeetingActions, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { actions.onOpen(meeting.link) }
            .heightIn(min = 48.dp)
            .padding(vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = QuestlineIcons.Event,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (meeting.isOptional) colors.outline else colors.primary
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = meeting.title,
                color = if (meeting.isOptional) colors.onSurfaceVariant else colors.onSurface,
                overflow = TextOverflow.Ellipsis,
                maxLines = 2,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = meeting.detail,
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            if (meeting.asksForTask) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    for ((label, isWanted) in ANSWERS) {
                        AssistChip(
                            onClick = { actions.onAnswer(meeting, isWanted) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
        RowMenu(
            items = listOf(
                RowMenuItem(CalendarTexts.ADD_PREP, QuestlineIcons.Add) {
                    actions.onPrepare(meeting)
                },
                RowMenuItem(CalendarTexts.OPEN, QuestlineIcons.OpenApp) {
                    actions.onOpen(meeting.link)
                }
            ),
            description = CalendarTexts.actionsFor(meeting.title)
        )
    }
}

@Preview
@Composable
private fun MeetingRowPreview() {
    val start = Instant.parse("2026-12-24T14:00:00Z")
    val link = EventLink(EventId("1"), start, start)
    QuestlineTheme {
        val meeting =
            MeetingState(link, LocalDate(2026, 12, 24), "Design review", "2:00 – 2:45 pm")
        MeetingRow(meeting, MeetingActions())
    }
}
