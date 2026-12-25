package io.github.ezio4518.questline

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.ezio4518.questline.core.data.PanelCare
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.debug
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.isDark
import io.github.ezio4518.questline.feature.prompts.PromptsViewModel
import io.github.ezio4518.questline.feature.shell.QuestlineShell
import io.github.ezio4518.questline.panel.PanelService
import io.github.ezio4518.questline.panel.canShowPanel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

private enum class Event { ACTIVITY_CREATED }

private enum class Field { RESTORED }

class MainActivity : ComponentActivity() {
    private val logger: Logger by inject()
    private val quests: Quests by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val panelCare: PanelCare by inject()
    private val prompts: PromptsViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logger.debug(Event.ACTIVITY_CREATED) {
            put(Field.RESTORED, savedInstanceState != null)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { quests.keepDayOpen() }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { keepPanelOn() }
        }
        // After a turn of the phone, the intent is still the old one.
        if (savedInstanceState == null) openTaskOf(intent)
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(null)
            // The window behind stays empty for the moment of the first read. The default theme
            // would flash for a user who chose another one.
            settings?.let {
                SystemBars(it.isDark(isSystemInDarkTheme()))
                val health by panelCare.health.collectAsStateWithLifecycle()
                QuestlineTheme(it) { QuestlineShell(panelProblem = health.problem(it.panel)) }
            }
        }
    }

    /** Also after the user came back from the screen with the permission. */
    private suspend fun keepPanelOn() {
        panelCare.check()
        settingsRepository.settings.map { it.panel.isOn }.distinctUntilChanged().collect { isOn ->
            if (isOn && canShowPanel()) PanelService.start(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openTaskOf(intent)
    }

    private fun openTaskOf(intent: Intent) {
        intent.getStringExtra(TASK)?.let { prompts.act(TaskAction.Open(TaskId(it))) }
    }

    /** The system's icons follow the app's theme, which can differ from the phone's. */
    @Composable
    private fun SystemBars(dark: Boolean) = LaunchedEffect(dark) {
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    }
}

private const val TASK = "task"

/** Opens the app, above it the details of [task] when there is one. */
internal fun Context.appIntent(task: TaskId?): Intent =
    Intent(this, MainActivity::class.java).putExtra(TASK, task?.value)
