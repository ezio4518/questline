package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.words.countdownText
import io.github.ezio4518.questline.core.words.timeRangeText
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalTime

/** The next event of the calendar. A tap is for the app that it comes from. */
@Composable
fun UpNextChip(event: UpNextState, onOpen: (EventLink) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = { onOpen(event.link) },
        modifier = modifier.fillMaxWidth().semantics { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(QuestlineIcons.EventUpcoming, contentDescription = null, tint = colors.primary)
            Column(Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = timeRangeText(event.start, event.end),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            countdownText(event.untilStart)?.let {
                Text(it, color = colors.primary, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

/** @property untilStart zero or less while the event runs. */
@Immutable
data class UpNextState(
    val link: EventLink,
    val title: String,
    val start: LocalTime,
    val end: LocalTime,
    val untilStart: Duration
)

@Preview
@Composable
private fun UpNextChipPreview() {
    QuestlineTheme {
        val start = Instant.parse("2026-12-24T14:00:00Z")
        val link = EventLink(EventId("1"), start, start + 45.minutes)
        UpNextChip(
            UpNextState(link, "Design review", LocalTime(14, 0), LocalTime(14, 45), 38.minutes),
            onOpen = {}
        )
    }
}
