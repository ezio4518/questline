package io.github.ezio4518.questline.feature.components

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

private const val KEEP_READING_MS = 5_000L

/**
 * What a screen shows, worked out on [worker] and null until the first read is done. Reading stops
 * when nobody looks. The pause before that bridges a turn of the phone.
 */
fun <T : Any> Flow<T>.asScreenState(
    scope: CoroutineScope,
    worker: CoroutineDispatcher
): StateFlow<T?> =
    flowOn(worker).stateIn(scope, SharingStarted.WhileSubscribed(KEEP_READING_MS), null)
