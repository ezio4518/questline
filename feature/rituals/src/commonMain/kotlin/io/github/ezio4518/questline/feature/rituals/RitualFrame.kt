package io.github.ezio4518.questline.feature.rituals

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.ScreenHeader
import io.github.ezio4518.questline.feature.components.TriageChoice
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

/**
 * A page above the tabs, with a way out at the top and the way on at the bottom.
 *
 * @param otherFinish a second way on, below the first one.
 */
@Composable
internal fun RitualFrame(
    title: String,
    detail: String,
    finish: String,
    onFinish: () -> Unit,
    onClose: () -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    otherFinish: TriageChoice? = null,
    content: LazyListScope.() -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            IconButton(
                onClick = onClose,
                modifier = Modifier.windowInsetsPadding(insets(WindowInsetsSides.Top))
                    .padding(horizontal = Spacing.s)
            ) {
                Icon(QuestlineIcons.Back, QuestlineTheme.words.back)
            }
        },
        bottomBar = {
            Column(
                Modifier
                    .windowInsetsPadding(insets(WindowInsetsSides.Bottom))
                    .padding(horizontal = Spacing.xl, vertical = Spacing.m)
            ) {
                val size = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                Button(onClick = onFinish, modifier = size) { Text(finish) }
                otherFinish?.let { TextButton(it.onClick, size) { Text(it.label) } }
            }
        },
        snackbarHost = messageBar
    ) { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets),
            state = listState,
            contentPadding = PaddingValues(horizontal = Spacing.xl)
        ) {
            item(key = "header", contentType = "header") { ScreenHeader(title, detail = detail) }
            content()
        }
    }
}

@Composable
private fun insets(side: WindowInsetsSides): WindowInsets =
    ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + side)

/** A heading, and below it [ifEmpty] in place of the rows when there are none. */
internal fun LazyListScope.heading(text: String, ifEmpty: String? = null) {
    item(key = text, contentType = "heading") {
        Text(
            text = text,
            modifier = Modifier
                .animateItem()
                .padding(top = Spacing.xl, bottom = Spacing.s)
                .semantics { heading() },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleSmall
        )
    }
    if (ifEmpty != null) {
        item(key = "$text empty", contentType = "empty") {
            Text(
                text = ifEmpty,
                modifier = Modifier.animateItem(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
