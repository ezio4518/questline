package io.github.ezio4518.questline.feature.components.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

private val DarkBackground = Color(0xFF0F1217)
private val DarkText = Color(0xFFEDF0F7)
private val DarkAccent = Color(0xFFA2B2FF)
private val DarkOnAccent = Color(0xFF131B3F)
private val DarkRed = Color(0xFFFF7A7A)
private val DarkGreen = Color(0xFF79DC9A)
private val DarkAmber = Color(0xFFF2B64E)

/** The colours of the prototype. Only the outline is lighter, to reach 3:1 on a row. */
private val DarkBrand = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    primaryContainer = Color(0xFF293040),
    onPrimaryContainer = DarkText,
    secondary = Color(0xFF96A0B4),
    onSecondary = DarkBackground,
    secondaryContainer = Color(0xFF323C50),
    onSecondaryContainer = DarkText,
    tertiary = DarkAccent,
    onTertiary = DarkOnAccent,
    tertiaryContainer = Color(0xFF323C50),
    onTertiaryContainer = DarkText,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkBackground,
    onSurface = DarkText,
    surfaceVariant = Color(0xFF273040),
    onSurfaceVariant = Color(0xFF96A0B4),
    surfaceContainerLowest = Color(0xFF0B0E12),
    surfaceContainerLow = Color(0xFF1F2630),
    surfaceContainer = Color(0xFF171C24),
    surfaceContainerHigh = Color(0xFF1F2630),
    surfaceContainerHighest = Color(0xFF273040),
    outline = Color(0xFF6B7690),
    outlineVariant = Color(0xFF2A3140),
    error = DarkRed,
    onError = DarkBackground
)

private val LightBackground = Color(0xFFF6F7FB)
private val LightText = Color(0xFF171B26)
private val LightAccent = Color(0xFF4051C4)
private val LightRed = Color(0xFFC8322F)
private val LightGreen = Color(0xFF17693A)
private val LightAmber = Color(0xFF7D5200)

/** The prototype has no light theme. These are the same roles, dark enough for a white row. */
private val LightBrand = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E7FA),
    onPrimaryContainer = LightText,
    secondary = Color(0xFF535C71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9DDF5),
    onSecondaryContainer = LightText,
    tertiary = LightAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD9DDF5),
    onTertiaryContainer = LightText,
    background = LightBackground,
    onBackground = LightText,
    surface = LightBackground,
    onSurface = LightText,
    surfaceVariant = Color(0xFFDFE4EF),
    onSurfaceVariant = Color(0xFF535C71),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEBEEF6),
    surfaceContainerHighest = Color(0xFFDFE4EF),
    outline = Color(0xFF79839A),
    outlineVariant = Color(0xFFD3D9E6),
    error = LightRed,
    onError = Color.White
)

/** The app's own colours, for phones that have no colours from the wallpaper. */
fun brandColorScheme(dark: Boolean): ColorScheme = if (dark) DarkBrand else LightBrand

private const val MAIN_TINT = 0.13f

/** A row of the first tier: the normal row with a little of the accent on it. */
val ColorScheme.mainRow: Color
    get() = primary.copy(alpha = MAIN_TINT).compositeOver(surfaceContainer)

/**
 * The colours that Material has no role for. They keep their meaning, so they don't follow the
 * wallpaper.
 *
 * @property push a pushed task, and a warning that isn't an error.
 * @property overdue only for the thin tag, never for a background or a text.
 */
@Immutable
data class SignalColors(val push: Color, val done: Color, val onDone: Color, val overdue: Color) {
    /** Behind a text in [push]. */
    val pushContainer: Color = push.copy(alpha = CONTAINER_ALPHA)

    /** Behind a text in [done]. */
    val doneContainer: Color = done.copy(alpha = CONTAINER_ALPHA)

    private companion object {
        const val CONTAINER_ALPHA = 0.14f
    }
}

internal fun signalColors(dark: Boolean): SignalColors = if (dark) {
    SignalColors(
        push = DarkAmber,
        done = DarkGreen,
        onDone = DarkBackground,
        overdue = DarkRed
    )
} else {
    SignalColors(
        push = LightAmber,
        done = LightGreen,
        onDone = Color.White,
        overdue = LightRed
    )
}
