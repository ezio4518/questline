package io.github.ezio4518.questline.panel

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.view.Display
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ezio4518.questline.core.analytics.AnalyticsTracker
import io.github.ezio4518.questline.core.data.CalendarFeed
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.notices.NoticeEngine
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.colorScheme
import io.github.ezio4518.questline.feature.components.theme.isDark
import io.github.ezio4518.questline.feature.panel.PanelRoute
import io.github.ezio4518.questline.feature.panel.PanelState
import io.github.ezio4518.questline.feature.prompts.Prompt
import io.github.ezio4518.questline.feature.prompts.PromptAnswer
import io.github.ezio4518.questline.feature.prompts.PromptsViewModel
import io.github.ezio4518.questline.feature.today.TodayViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

private const val NOTIFICATION = 1

/** Keeps the edge panel above all apps for as long as the user has it on. */
class PanelService : Service() {
    private val quests: Quests by inject()
    private val settings: SettingsRepository by inject()
    private val calendar: CalendarFeed by inject()
    private val links: PanelLinks by inject()
    private val care: PanelCareOnPhone by inject()
    private val analytics: AnalyticsTracker by inject()
    private val notices: NoticeEngine by inject()
    private val appScope: CoroutineScope by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val guard by lazy {
        // The report outlives the service, so it has the scope of the app.
        PanelGuard(this, appScope, care, analytics, onPermissionGone = ::stopSelf)
    }
    private val visit by lazy { PanelVisit(appScope, quests, analytics) }
    private var windows: PanelWindows? = null
    private var shown: AppSettings? = null
    private var isGuarded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // Android stops the app when this doesn't come within seconds, so it comes first.
        val notification = panelNotification(onTap = links.intentFor(null))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val type = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            startForeground(NOTIFICATION, notification, type)
        } else {
            startForeground(NOTIFICATION, notification)
        }
        isRunning = canShowPanel() && tryToShowWindows()
        if (!isRunning) stopSelf()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (isRunning && !isGuarded) {
            isGuarded = true
            guard.begin()
            notices.panelIsBack()
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The size of the screen and the colours can both be new.
        shown?.let { windows?.show(it) }
    }

    override fun onDestroy() {
        scope.cancel()
        windows?.remove()
        isRunning = false
        super.onDestroy()
    }

    /** The user can take the permission away between the question and the first window. */
    private fun tryToShowWindows(): Boolean = try {
        showWindows()
        true
    } catch (_: WindowManager.BadTokenException) {
        windows = null
        false
    }

    private fun showWindows() {
        visit.startIn(scope)
        val windows = PanelWindows(overlayContext(), onOpen = visit::open, onHide = visit::end)
            .also { this.windows = it }
        val models = ViewModelProvider(
            windows.viewModelStoreOwner,
            viewModelFactory {
                initializer { TodayViewModel(quests, calendar.snapshots, Surface.PANEL) }
                initializer { PromptsViewModel(quests, SavedStateHandle(), Surface.PANEL) }
            }
        )
        val prompts = models[PromptsViewModel::class]
        windows.show(onBack = { back(windows.state, prompts) }) {
            val current by settings.settings.collectAsStateWithLifecycle(null)
            current?.let {
                QuestlineTheme(it) {
                    PanelRoute(
                        state = windows.state,
                        side = it.panel.handle.side,
                        todayViewModel = models[TodayViewModel::class],
                        promptsViewModel = prompts,
                        onAppOpen = { task ->
                            leave {
                                val app = links.intentFor(task)
                                startActivity(app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        onEventOpen = { event -> leave { links.open(event) } }
                    )
                }
            }
        }
        scope.launch {
            settings.settings.collect {
                shown = it
                if (it.panel.isOn) {
                    windows.show(it)
                } else {
                    guard.end()
                    stopSelf()
                }
            }
        }
    }

    /** Closes what lies on the panel first. Final Boss wants an answer, but must not hold the other app. */
    private fun back(panel: PanelState, prompts: PromptsViewModel) {
        val prompt = prompts.prompt.value
        when {
            prompt is Prompt.FinalBoss -> panel.close()
            prompt != null -> prompts.answer(PromptAnswer.Close)
            panel.draft != null -> panel.draft = null
            else -> panel.close()
        }
    }

    private fun PanelWindows.show(settings: AppSettings) {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val dark = settings.isDark(isSystemDark = night == Configuration.UI_MODE_NIGHT_YES)
        showHandle(settings.panel, accent = colorScheme(settings, dark).primary.toArgb())
    }

    private fun leave(open: () -> Unit) {
        visit.act()
        windows?.state?.close()
        open()
    }

    /** The size of the screen is only right in a context that belongs to this kind of window. */
    private fun overlayContext(): Context = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val display = getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY)
        createDisplayContext(display)
            .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    } else {
        this
    }

    companion object {
        @Volatile
        internal var isRunning = false
            private set

        /**
         * Android throws in the background, except after a restart of the phone, after an update
         * and for an app that the battery saver spares.
         */
        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, PanelService::class.java))
    }
}
