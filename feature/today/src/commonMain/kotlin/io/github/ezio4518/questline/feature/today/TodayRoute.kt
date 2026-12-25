package io.github.ezio4518.questline.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** [TodayScreen] on real data. It is empty for the moment of the first read. */
@Composable
fun TodayRoute(viewModel: TodayViewModel, modifier: Modifier = Modifier) {
    val today by viewModel.state.collectAsStateWithLifecycle()
    today?.let {
        TodayScreen(it, viewModel::changeDone, viewModel::add, modifier)
    }
}
