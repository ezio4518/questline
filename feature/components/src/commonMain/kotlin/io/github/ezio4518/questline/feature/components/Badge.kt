package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

/** A small fact under a title, such as the reminder time. */
@Composable
internal fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    background: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    Row(
        modifier = modifier
            .background(background, CircleShape)
            .padding(horizontal = Spacing.s, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = color
            )
        }
        Text(text, color = color, style = MaterialTheme.typography.labelSmall)
    }
}

/** The only place for red: a thin tag, with the word beside it in a quiet colour. */
@Composable
internal fun OverdueTag(modifier: Modifier = Modifier) {
    val red = QuestlineTheme.signals.overdue
    Text(
        text = QuestlineTheme.words.overdue,
        modifier = modifier
            .drawBehind { drawRect(red, size = Size(4.dp.toPx(), size.height)) }
            .padding(start = Spacing.m),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall
    )
}
