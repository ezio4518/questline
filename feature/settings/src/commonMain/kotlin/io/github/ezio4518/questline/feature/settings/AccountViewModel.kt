package io.github.ezio4518.questline.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Backup
import io.github.ezio4518.questline.core.data.BackupState
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.sync.Account
import io.github.ezio4518.questline.core.sync.SyncException
import io.github.ezio4518.questline.core.sync.SyncOutcome
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Why the last tap on this part of the screen did nothing. */
enum class AccountProblem { OFFLINE, NO_GOOGLE, SIGN_IN_FAILED, NOT_REMOVED, NOT_DELETED }

/** @property isBusy a sign-in, a sign-out or a deletion is running. */
@Immutable
data class AccountState(
    val backup: BackupState = BackupState(),
    val isBusy: Boolean = false,
    val problem: AccountProblem? = null
)

class AccountViewModel(
    private val account: Account,
    private val backup: Backup,
    private val eraseTasks: suspend () -> Unit,
    private val quests: Quests,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private class Work(val isRunning: Boolean, val problem: AccountProblem? = null)

    private val work = MutableStateFlow(Work(isRunning = false))

    val state: StateFlow<AccountState?> = combine(backup.state, work) { backup, work ->
        AccountState(backup, work.isRunning, work.problem)
    }.asScreenState(viewModelScope, worker)

    fun signIn(google: GoogleLogin) = run {
        val problem = when (val answer = google.ask()) {
            is GoogleAnswer.Proof -> signIn(answer)
            GoogleAnswer.Cancelled -> null
            GoogleAnswer.Unavailable -> AccountProblem.NO_GOOGLE
            GoogleAnswer.Failed -> AccountProblem.SIGN_IN_FAILED
        }
        if (problem == null) backUp()
        problem
    }

    private suspend fun signIn(proof: GoogleAnswer.Proof): AccountProblem? = try {
        account.signIn(proof.idToken, proof.nonce)
        null
    } catch (e: SyncException) {
        if (e.problem == SyncProblem.OFFLINE) {
            AccountProblem.OFFLINE
        } else {
            AccountProblem.SIGN_IN_FAILED
        }
    }

    fun backUp() {
        viewModelScope.launch {
            val outcome = backup.sync()
            // On a new phone, the day is the one of the backup now, and the user is here.
            if (outcome is SyncOutcome.Done && outcome.received > 0) quests.send(Command.OpenApp)
        }
    }

    /** @param removeTasks only after all of them are on the server. */
    fun signOut(removeTasks: Boolean) = run {
        if (removeTasks && backup.sync() !is SyncOutcome.Done) return@run AccountProblem.NOT_REMOVED
        account.signOut()
        if (removeTasks) {
            eraseTasks()
            quests.send(Command.OpenApp)
        }
        null
    }

    fun deleteAccount() = run {
        try {
            account.delete()
            null
        } catch (_: SyncException) {
            AccountProblem.NOT_DELETED
        }
    }

    /** One at a time. A second tap does nothing. */
    private fun run(block: suspend () -> AccountProblem?) {
        if (work.value.isRunning) return
        work.value = Work(isRunning = true)
        viewModelScope.launch {
            var problem: AccountProblem? = null
            try {
                problem = block()
            } finally {
                work.value = Work(isRunning = false, problem)
            }
        }
    }
}
