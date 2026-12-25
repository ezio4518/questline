package io.github.ezio4518.questline

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.debug
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.words.words
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.brandColorScheme
import io.github.ezio4518.questline.feature.shell.QuestlineShell
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

private enum class Event { ACTIVITY_CREATED }

private enum class Field { RESTORED }

class MainActivity : ComponentActivity() {
    private val logger: Logger by inject()
    private val quests: Quests by inject()
    private val settingsRepository: SettingsRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logger.debug(Event.ACTIVITY_CREATED) {
            put(Field.RESTORED, savedInstanceState != null)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { quests.keepDayOpen() }
        }
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(null)
            // The window behind stays empty for the moment of the first read. The default theme
            // would flash for a user who chose another one.
            settings?.let { Themed(it) { QuestlineShell() } }
        }
    }

    @Composable
    private fun Themed(settings: AppSettings, content: @Composable () -> Unit) {
        val dark = when (settings.theme) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        }
        // The system's icons follow the app's theme, which can differ from the phone's.
        LaunchedEffect(dark) {
            val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
            enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        }
        QuestlineTheme(
            dark = dark,
            colorScheme = colors(this, dark, settings.wallpaperColors),
            words = settings.wording.words,
            content = content
        )
    }
}

private fun colors(context: Context, dark: Boolean, fromWallpaper: Boolean): ColorScheme = when {
    !fromWallpaper || Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> brandColorScheme(dark)
    dark -> dynamicDarkColorScheme(context)
    else -> dynamicLightColorScheme(context)
}
