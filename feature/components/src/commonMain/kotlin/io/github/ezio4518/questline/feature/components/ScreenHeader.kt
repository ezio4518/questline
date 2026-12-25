package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

/** The title of a screen, and one line about what is on it. */
@Composable
fun ScreenHeader(title: String, modifier: Modifier = Modifier, detail: String? = null) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.displaySmall
        )
        if (detail != null) {
            Text(
                text = detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Preview
@Composable
private fun ScreenHeaderPreview() {
    QuestlineTheme { ScreenHeader("Upcoming", detail = "The next 7 days") }
}
