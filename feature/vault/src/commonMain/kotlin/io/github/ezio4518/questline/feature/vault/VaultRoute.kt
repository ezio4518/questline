package io.github.ezio4518.questline.feature.vault

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.feature.components.TaskAction

/** [VaultScreen] on real data. It is empty for the moment of the first read. */
@Composable
fun VaultRoute(
    viewModel: VaultViewModel,
    onAction: (TaskAction) -> Unit,
    messageBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val vault by viewModel.state.collectAsStateWithLifecycle()
    vault?.let { VaultScreen(it, onAction, viewModel::add, modifier, messageBar) }
}
