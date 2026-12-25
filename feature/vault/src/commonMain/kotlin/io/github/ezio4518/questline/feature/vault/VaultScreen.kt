package io.github.ezio4518.questline.feature.vault

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.feature.components.Place
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.QuickAdder
import io.github.ezio4518.questline.feature.components.ScreenHeader
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.taskRows
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlinx.datetime.LocalDate

/** The tasks without a day. Only the text of the search lives here. */
@Composable
fun VaultScreen(
    vault: VaultState,
    onAction: (TaskAction) -> Unit,
    onAdd: (QuickAdd) -> Unit,
    modifier: Modifier = Modifier,
    messageBar: @Composable () -> Unit = {}
) {
    val words = QuestlineTheme.words
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(vault, query) { vault.matching(query) }
    Scaffold(
        modifier = modifier,
        snackbarHost = messageBar,
        bottomBar = { QuickAdder(vault.today, onAdd, hint = words.quickAddDefaultInVault) }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets).consumeWindowInsets(insets).imePadding(),
            contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.l)
        ) {
            item(key = "header", contentType = "header") {
                ScreenHeader(words.vault, detail = words.vaultDetail)
            }
            // It stays while a search finds nothing, or the user could not take the search back.
            if (vault.tasks.isNotEmpty() || query.isNotEmpty()) {
                item(key = "search", contentType = "search") {
                    SearchField(
                        query = query,
                        onQueryChange = { query = it },
                        modifier = Modifier.padding(vertical = Spacing.l)
                    )
                }
            }
            if (found.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    Text(
                        text = if (query.isBlank()) words.emptyVault else words.nothingFound(query),
                        modifier = Modifier.animateItem().padding(vertical = Spacing.l),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            taskRows(found, onAction)
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val words = QuestlineTheme.words
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(words.search) },
        leadingIcon = { Icon(QuestlineIcons.Search, contentDescription = null) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(QuestlineIcons.Close, contentDescription = words.clearSearch)
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        singleLine = true,
        shape = MaterialTheme.shapes.small
    )
}

@Preview
@Composable
private fun VaultPreview() {
    val tasks = listOf("Learn Kannada basics", "Backup old laptop photos").map {
        TaskRowState(TaskId(it), it, Tier.SIDE, place = Place.VAULT)
    }
    QuestlineTheme {
        VaultScreen(VaultState(LocalDate(2026, 12, 24), tasks), onAction = {}, onAdd = {})
    }
}
