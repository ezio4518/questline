package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Longer than saving takes. */
private const val SAVED_BY_NOW_MS = 1_000L

/** The order that the finger makes, and the list that it is made in. */
@Stable
class SectionDrag<K> internal constructor(sections: List<Section<K>>) {
    internal var sections by mutableStateOf(sections)
    internal var isWaiting by mutableStateOf(false)
    internal lateinit var lazyList: ReorderableLazyListState
    internal lateinit var onDropped: (Any) -> Unit
}

/**
 * Lets the user drag tasks inside a section and to another one.
 *
 * The rows stay where the finger left them until the new [sections] arrive. If none do, because
 * nothing could be saved, they go back.
 *
 * @param onDrop gets the task, its new section and the task above it. False means that nothing
 * will change.
 */
@Composable
fun <K> rememberSectionDrag(
    sections: List<Section<K>>,
    listState: LazyListState = rememberLazyListState(),
    onDrop: (TaskRowState, K, TaskRowState?) -> Boolean
): SectionDrag<K> {
    val haptics = LocalHapticFeedback.current
    val latestOnDrop by rememberUpdatedState(onDrop)
    val drag = remember(sections) { SectionDrag(sections) }
    drag.lazyList = rememberReorderableLazyListState(listState) { from, to ->
        val moved = drag.sections.moved(from.key, to.key)
        if (moved.spotOf(from.key)?.key != drag.sections.spotOf(from.key)?.key) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        drag.sections = moved
    }
    drag.onDropped = { key ->
        val task = sections.flatMap { it.tasks }.find { it.id.value == key }
        val spot = drag.sections.spotOf(key)
        val changes = task != null &&
            spot != null &&
            spot != sections.spotOf(key) &&
            latestOnDrop(task, spot.key, spot.below)
        if (changes) drag.isWaiting = true else drag.sections = sections
    }
    if (drag.isWaiting) {
        LaunchedEffect(drag) {
            delay(SAVED_BY_NOW_MS)
            drag.isWaiting = false
            drag.sections = sections
        }
    }
    return drag
}
