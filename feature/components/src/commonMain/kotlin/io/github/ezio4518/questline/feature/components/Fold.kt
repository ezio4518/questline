package io.github.ezio4518.questline.feature.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

private const val OPEN_TURN = 90f

/** The line above rows that are hidden until somebody asks for them. The caller shows the rows. */
@Composable
fun Fold(
    text: String,
    isOpen: Boolean,
    onToggle: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier
) {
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
            tint = color
        )
        Text(text = text, color = color, style = MaterialTheme.typography.titleSmall)
    }
}

@Preview
@Composable
private fun FoldPreview() {
    QuestlineTheme {
        Fold("Done · 3", isOpen = false, onToggle = {}, color = QuestlineTheme.signals.done)
    }
}
