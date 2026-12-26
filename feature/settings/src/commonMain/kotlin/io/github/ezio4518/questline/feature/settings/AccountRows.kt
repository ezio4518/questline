package io.github.ezio4518.questline.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.ezio4518.questline.core.data.BackupState
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.core.sync.User
import io.github.ezio4518.questline.core.words.AccountTexts
import io.github.ezio4518.questline.core.words.backedUpText
import io.github.ezio4518.questline.feature.components.Notice
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.RowGroup
import io.github.ezio4518.questline.feature.components.TextDialog
import io.github.ezio4518.questline.feature.components.ValueRow
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private enum class Question { SIGN_OUT, DELETE }

@Composable
internal fun AccountRows(state: AccountState, actions: AccountActions) {
    var question by rememberSaveable { mutableStateOf<Question?>(null) }
    val user = state.backup.user
    RowGroup(AccountTexts.TITLE) {
        if (user == null) {
            SignIn(state.isBusy, actions.onSignIn)
        } else {
            SignedIn(user, state, actions) { question = it }
        }
        state.problem?.let {
            Notice(it.text(), QuestlineIcons.Warning, Modifier.padding(Spacing.l))
        }
    }
    when (question) {
        Question.SIGN_OUT -> SignOutDialog(
            onAnswer = { remove ->
                question = null
                actions.onSignOut(remove)
            },
            onDismiss = { question = null }
        )

        Question.DELETE -> TextDialog(
            title = AccountTexts.DELETE,
            text = "",
            onSave = {
                question = null
                actions.onDelete()
            },
            onDismiss = { question = null },
            isOneLine = true,
            canSave = { it.trim().equals(AccountTexts.DELETE_WORD, ignoreCase = true) },
            message = AccountTexts.DELETE_QUESTION,
            saveText = AccountTexts.DELETE
        )

        null -> Unit
    }
}

@Composable
private fun SignIn(isBusy: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Text(
            text = AccountTexts.OFFER,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = onClick, enabled = !isBusy) {
            Text(if (isBusy) AccountTexts.SIGNING_IN else AccountTexts.SIGN_IN)
        }
    }
}

@Composable
private fun SignedIn(
    user: User,
    state: AccountState,
    actions: AccountActions,
    onAsk: (Question) -> Unit
) {
    val backup = state.backup
    val isOver = backup.problem == SyncProblem.SIGNED_OUT
    ValueRow(
        title = user.email ?: AccountTexts.ACCOUNT,
        value = if (isOver) AccountTexts.SIGN_IN_AGAIN else AccountTexts.BACK_UP,
        onClick = if (isOver) actions.onSignIn else actions.onBackUp,
        detail = backup.status(),
        enabled = !state.isBusy && !backup.isRunning
    )
    backup.problem?.takeUnless { backup.isRunning }?.let {
        Notice(
            text = it.text(),
            icon = QuestlineIcons.SyncProblem,
            modifier = Modifier
                .clickable(isOver && !state.isBusy, role = Role.Button, onClick = actions.onSignIn)
                .padding(Spacing.l)
        )
    }
    ValueRow(
        title = AccountTexts.SIGN_OUT,
        value = "",
        onClick = { onAsk(Question.SIGN_OUT) },
        enabled = !state.isBusy
    )
    if (!isOver) {
        ValueRow(
            title = AccountTexts.DELETE,
            value = "",
            onClick = { onAsk(Question.DELETE) },
            detail = AccountTexts.DELETE_DETAIL,
            enabled = !state.isBusy
        )
    }
}

private fun BackupState.status(): String {
    val zone = TimeZone.currentSystemDefault()
    val at = syncedAt
    return when {
        isRunning -> AccountTexts.RUNNING
        at == null -> AccountTexts.NOT_YET
        else -> backedUpText(
            at.toLocalDateTime(zone),
            Clock.System.now().toLocalDateTime(zone).date
        )
    }
}

private fun SyncProblem.text() = when (this) {
    SyncProblem.OFFLINE -> AccountTexts.OFFLINE
    SyncProblem.SIGNED_OUT -> AccountTexts.SIGNED_OUT
    SyncProblem.APP_TOO_OLD -> AccountTexts.APP_TOO_OLD
    SyncProblem.OTHER -> AccountTexts.FAILED
}

fun AccountProblem.text(): String = when (this) {
    AccountProblem.OFFLINE -> AccountTexts.SIGN_IN_OFFLINE
    AccountProblem.NO_GOOGLE -> AccountTexts.NO_GOOGLE
    AccountProblem.SIGN_IN_FAILED -> AccountTexts.SIGN_IN_FAILED
    AccountProblem.NOT_REMOVED -> AccountTexts.NOT_REMOVED
    AccountProblem.NOT_DELETED -> AccountTexts.NOT_DELETED
}

@Composable
private fun SignOutDialog(onAnswer: (removeTasks: Boolean) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onAnswer(false) }) { Text(AccountTexts.KEEP) }
        },
        dismissButton = {
            TextButton(onClick = { onAnswer(true) }) { Text(AccountTexts.REMOVE) }
        },
        title = { Text(AccountTexts.SIGN_OUT) },
        text = { Text(AccountTexts.SIGN_OUT_QUESTION) }
    )
}
