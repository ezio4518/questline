package io.github.ezio4518.questline

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.debug
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.brandColorScheme
import io.github.ezio4518.questline.feature.today.TodayRoute
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.compose.viewmodel.koinViewModel

private enum class Event { ACTIVITY_CREATED }

private enum class Field { RESTORED }

class MainActivity : ComponentActivity() {
    private val logger: Logger by inject()
    private val quests: Quests by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logger.debug(Event.ACTIVITY_CREATED) {
            put(Field.RESTORED, savedInstanceState != null)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { quests.keepDayOpen() }
        }
        // The app is dark whatever the phone is set to, so the system's icons have to be light.
        val lightIcons = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightIcons, navigationBarStyle = lightIcons)
        setContent {
            QuestlineTheme(dark = true, colorScheme = darkColors(this)) {
                TodayRoute(koinViewModel())
            }
        }
    }
}

/** The colours of the wallpaper on Android 12 and later, and Questline's own before that. */
private fun darkColors(context: Context): ColorScheme =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        brandColorScheme(dark = true)
    }
