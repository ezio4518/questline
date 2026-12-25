package io.github.ezio4518.questline.feature.components.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

/** Section 8 of the product spec: 4.5:1 for text and 3:1 for shapes, in both themes. */
class ContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val light = maxOf(a.luminance(), b.luminance())
        val dark = minOf(a.luminance(), b.luminance())
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun check(name: String, color: Color, on: Color, atLeast: Float) {
        val contrast = contrast(color.compositeOver(on), on)
        assertTrue(contrast >= atLeast, "$name is only $contrast:1")
    }

    private fun ColorScheme.surfaces() =
        listOf(background, surfaceContainer, mainRow, surfaceContainerHigh)

    @Test
    fun textIsReadable() {
        for (dark in listOf(true, false)) {
            val scheme = brandColorScheme(dark)
            val signals = signalColors(dark)
            for (surface in scheme.surfaces()) {
                check("text, dark=$dark", scheme.onSurface, surface, TEXT)
                check("quiet text, dark=$dark", scheme.onSurfaceVariant, surface, TEXT)
                check("accent, dark=$dark", scheme.primary, surface, TEXT)
                val pushChip = signals.pushContainer.compositeOver(surface)
                check("push chip, dark=$dark", signals.push, pushChip, TEXT)
                val doneChip = signals.doneContainer.compositeOver(surface)
                check("done chip, dark=$dark", signals.done, doneChip, TEXT)
            }
            check("button, dark=$dark", scheme.onPrimary, scheme.primary, TEXT)
            val quietButton = scheme.secondaryContainer
            check("quiet button, dark=$dark", scheme.onSecondaryContainer, quietButton, TEXT)
        }
    }

    @Test
    fun shapesStandOut() {
        for (dark in listOf(true, false)) {
            val scheme = brandColorScheme(dark)
            val signals = signalColors(dark)
            check("checkbox, dark=$dark", scheme.outline, scheme.surfaceContainer, SHAPE)
            check("main checkbox, dark=$dark", scheme.primary, scheme.mainRow, SHAPE)
            check("tick, dark=$dark", signals.onDone, signals.done, SHAPE)
            check("overdue tag, dark=$dark", signals.overdue, scheme.mainRow, SHAPE)
        }
    }

    private companion object {
        const val TEXT = 4.5f
        const val SHAPE = 3f
    }
}
