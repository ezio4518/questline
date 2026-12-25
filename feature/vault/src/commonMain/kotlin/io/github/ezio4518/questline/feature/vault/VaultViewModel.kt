package io.github.ezio4518.questline.feature.vault

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.core.rules.inVault
import io.github.ezio4518.questline.core.rules.toNewTaskForVault
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.asScreenState
import io.github.ezio4518.questline.feature.components.toRowState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** @property tasks all the tasks without a day, the newest first. */
@Immutable
data class VaultState(val today: LocalDate, val tasks: List<TaskRowState>) {
    /** They are all in memory already, so the search needs no database. */
    fun matching(query: String): List<TaskRowState> =
        tasks.filter { it.title.contains(query.trim(), ignoreCase = true) }
}

class VaultViewModel(
    private val quests: Quests,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    val state: StateFlow<VaultState?> = quests.snapshots
        .map { (state, now) ->
            VaultState(now.today, state.tasks.inVault().map { it.toRowState(now.today) })
        }
        .asScreenState(viewModelScope, worker)

    fun add(typed: QuickAdd) {
        viewModelScope.launch { quests.send(Command.Add(typed.toNewTaskForVault())) }
    }
}
