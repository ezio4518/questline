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
import io.github.ezio4518.questline.core.logging.debug
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.brandColorScheme
import io.github.ezio4518.questline.feature.today.FakeTodayScreen

private enum class Event { ACTIVITY_CREATED }

private enum class Field { RESTORED }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as QuestlineApp).logger.debug(Event.ACTIVITY_CREATED) {
            put(Field.RESTORED, savedInstanceState != null)
        }
        // The app is dark whatever the phone is set to, so the system's icons have to be light.
        val lightIcons = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightIcons, navigationBarStyle = lightIcons)
        setContent {
            QuestlineTheme(dark = true, colorScheme = darkColors(this)) {
                FakeTodayScreen()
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
