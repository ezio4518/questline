package io.github.ezio4518.questline.feature.components.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.words.words

/** [QuestlineTheme] as the user set it. */
@Composable
fun QuestlineTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = settings.isDark(isSystemInDarkTheme())
    QuestlineTheme(
        dark = dark,
        colorScheme = LocalContext.current.colorScheme(settings, dark),
        words = settings.wording.words,
        content = content
    )
}

fun AppSettings.isDark(isSystemDark: Boolean): Boolean = when (theme) {
    ThemeMode.SYSTEM -> isSystemDark
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
}

fun Context.colorScheme(settings: AppSettings, dark: Boolean): ColorScheme = when {
    !settings.wallpaperColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S ->
        brandColorScheme(dark)

    dark -> dynamicDarkColorScheme(this)
    else -> dynamicLightColorScheme(this)
}
