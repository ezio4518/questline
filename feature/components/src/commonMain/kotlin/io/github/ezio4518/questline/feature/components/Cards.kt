package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.words.CalendarTexts
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import io.github.ezio4518.questline.feature.components.theme.mainRow

/** An amber line that asks for attention and blocks nothing. */
@Composable
fun Notice(text: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val signals = QuestlineTheme.signals
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = signals.pushContainer.compositeOver(MaterialTheme.colorScheme.background),
        contentColor = signals.push
    ) {
        Row(
            modifier = Modifier.padding(Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null)
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Stands where the events would be, because an empty place would look like a free day. */
@Composable
fun CalendarNotice(problem: CalendarProblem, onClick: () -> Unit, modifier: Modifier = Modifier) =
    Notice(
        text = CalendarTexts.problem(problem),
        icon = QuestlineIcons.SyncProblem,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick)
    )

/** Something that the user can have. Both answers make it go away. */
@Composable
fun OfferCard(
    title: String,
    detail: String,
    accept: String,
    decline: String,
    onAnswer: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer
    ) {
        Column(Modifier.padding(start = Spacing.l, top = Spacing.l, end = Spacing.l)) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = detail,
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Row(Modifier.align(Alignment.End)) {
                TextButton(onClick = { onAnswer(false) }) { Text(decline) }
                TextButton(onClick = { onAnswer(true) }) { Text(accept) }
            }
        }
    }
}

/** Takes the place of the first tier once all of it is done. */
@Composable
fun CleanSweepCard(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val words = QuestlineTheme.words
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.mainRow
    ) {
        Column(
            modifier = Modifier.padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = words.cleanSweep,
                color = colors.primary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = words.cleanSweepDetail,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Preview
@Composable
private fun CardsPreview() {
    QuestlineTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Notice(CalendarTexts.problem(CalendarProblem.NOT_ALLOWED), QuestlineIcons.SyncProblem)
            CleanSweepCard()
            OfferCard("Turn on the panel", "Your day above any app.", "Turn on", "Not now", {})
        }
    }
}
