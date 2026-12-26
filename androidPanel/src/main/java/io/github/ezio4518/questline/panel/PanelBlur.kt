package io.github.ezio4518.questline.panel

import android.os.Build
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.panel.PanelState
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged

private val BLUR = 20.dp

/** Every step moves a window, so there are fewer of them than frames. */
private const val STEPS = 8

/**
 * The app below gets blurred while the panel comes in. The phone can have this turned off, for
 * example to save power. The dark layer of the panel is there in any case.
 *
 * @param onRadiusChange gets the radius in pixels.
 */
@Composable
internal fun BlurWith(state: PanelState, onRadiusChange: (Int) -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val change by rememberUpdatedState(onRadiusChange)
    val step = with(LocalDensity.current) { BLUR.toPx() } / STEPS
    LaunchedEffect(state, step) {
        snapshotFlow { (state.openness * STEPS).roundToInt() }.distinctUntilChanged()
            .collect { change((it * step).roundToInt()) }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
internal fun LayoutParams.blurBelow(radius: Int, manager: WindowManager) {
    if (radius == 0 || !manager.isCrossWindowBlurEnabled) return
    flags = flags or LayoutParams.FLAG_BLUR_BEHIND
    blurBehindRadius = radius
}
