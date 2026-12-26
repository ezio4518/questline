package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.ezio4518.questline.core.model.Outcome
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

private val SECOND_TICK = 150.milliseconds

/** A task was finished. [isSweep] when it was the last one of the first tier. */
data class Cheer(val outcome: Outcome, val isSweep: Boolean = false)

/** Where the celebration starts, and what of it is on the screen. */
@Stable
internal class Cheers {
    internal val bursts = mutableStateListOf<Burst>()
    internal var isSweeping by mutableStateOf(false)

    /** The checkbox that was ticked last. Its row can be gone before the change is saved. */
    var origin: Offset? = null

    fun show(cheer: Cheer) {
        origin?.let { bursts += Burst(it, cheer.outcome) }
        origin = null
        if (cheer.isSweep) isSweeping = true
    }
}

internal val LocalCheers = staticCompositionLocalOf<Cheers?> { null }

/**
 * Celebrates finished tasks above [content]. With animations off on the phone, only the vibration
 * is left, and the texts on the screen say the rest.
 */
@Composable
fun CheerHost(cheers: Flow<Cheer>, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { Cheers() }
    val haptics = LocalHapticFeedback.current
    var place by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(cheers, haptics) {
        cheers.collect {
            state.show(it)
            haptics.cheer(it)
        }
    }
    CompositionLocalProvider(LocalCheers provides state) {
        Box(modifier.onGloballyPositioned { place = it.positionInRoot() }) {
            content()
            for (burst in state.bursts) {
                key(burst) { Confetti(burst, place, onEnd = { state.bursts -= burst }) }
            }
            if (state.isSweeping) SweepMoment(onEnd = { state.isSweeping = false })
        }
    }
}

private suspend fun HapticFeedback.cheer(cheer: Cheer) {
    performHapticFeedback(HapticFeedbackType.Confirm)
    if (cheer.isSweep) {
        delay(SECOND_TICK)
        performHapticFeedback(HapticFeedbackType.LongPress)
    }
}
