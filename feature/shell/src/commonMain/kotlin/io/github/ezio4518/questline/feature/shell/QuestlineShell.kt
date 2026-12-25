package io.github.ezio4518.questline.feature.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.ezio4518.questline.feature.settings.SettingsRoute
import io.github.ezio4518.questline.feature.today.TodayRoute
import io.github.ezio4518.questline.feature.upcoming.UpcomingRoute
import io.github.ezio4518.questline.feature.vault.VaultRoute
import org.koin.compose.viewmodel.koinViewModel

/** The whole app below the theme: the screens, the questions above them and the message bar. */
@Composable
fun QuestlineShell(modifier: Modifier = Modifier, prompts: PromptsViewModel = koinViewModel()) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    val message by prompts.message.collectAsStateWithLifecycle()
    val messageBar = @Composable { MessageBar(message, prompts::undo, prompts::forget) }

    // Every tab has its own entry all the time, so it is as the user left it after a visit to
    // another one.
    val entries = Tab.entries.associateWith { each ->
        entriesOf(each) {
            when (it) {
                Tab.TODAY -> TodayRoute(koinViewModel(), prompts::act, messageBar)
                Tab.UPCOMING -> UpcomingRoute(koinViewModel(), prompts::act, messageBar)
                Tab.VAULT -> VaultRoute(koinViewModel(), prompts::act, messageBar)
                Tab.SETTINGS -> SettingsRoute(koinViewModel(), messageBar)
            }
        }
    }
    TabFrame(tab, onTabChange = { tab = it }, modifier) {
        NavDisplay(
            // Today is below every other tab, so that Back leads there first and then out.
            entries = setOf(Tab.TODAY, tab).flatMap(entries::getValue),
            onBack = { tab = Tab.TODAY }
        )
    }
    Prompts()
}

@Composable
private fun entriesOf(tab: Tab, screen: @Composable (Tab) -> Unit): List<NavEntry<Tab>> =
    rememberDecoratedNavEntries(
        backStack = listOf(tab),
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
        entryProvider = { NavEntry(it) { tab -> screen(tab) } }
    )
