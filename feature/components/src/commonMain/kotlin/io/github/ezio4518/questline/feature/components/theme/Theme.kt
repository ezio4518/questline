package io.github.ezio4518.questline.feature.components.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words

private val LocalSignalColors = staticCompositionLocalOf { signalColors(dark = true) }
private val LocalWords = staticCompositionLocalOf<Words> { GenZWords }

/**
 * The look and the wording of everything inside [content].
 *
 * @param colorScheme the app passes the wallpaper's colours here on Android 12 and later.
 */
@Composable
fun QuestlineTheme(
    dark: Boolean = true,
    colorScheme: ColorScheme = brandColorScheme(dark),
    words: Words = GenZWords,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalSignalColors provides signalColors(dark),
        LocalWords provides words
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = QuestlineShapes,
            typography = QuestlineTypography,
            content = content
        )
    }
}

/** What [MaterialTheme] doesn't have. */
object QuestlineTheme {
    val signals: SignalColors
        @Composable @ReadOnlyComposable
        get() = LocalSignalColors.current

    val words: Words
        @Composable @ReadOnlyComposable
        get() = LocalWords.current
}
