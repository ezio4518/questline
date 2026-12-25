package io.github.ezio4518.questline.panel

import android.os.SystemClock
import io.github.ezio4518.questline.core.analytics.AnalyticsTracker
import io.github.ezio4518.questline.core.data.CommandResult
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.rules.Command
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What the user does from the moment the panel opens until it is out of sight. */
internal class PanelVisit(
    private val scope: CoroutineScope,
    private val quests: Quests,
    private val analytics: AnalyticsTracker,
    private val now: () -> Long = SystemClock::elapsedRealtime
) {
    private var openedAt: Long? = null
    private var firstActionMs: Int? = null

    fun startIn(scope: CoroutineScope) = scope.launch {
        quests.results.collect {
            val isByUser = it is CommandResult.Saved && it.decision.command is Command.ByUser
            if (isByUser && it.surface == Surface.PANEL) act()
        }
    }

    /** The first look at the panel in the morning opens the day, like the app does. */
    fun open() {
        if (openedAt == null) openedAt = now()
        scope.launch { quests.send(Command.OpenApp, Surface.PANEL) }
    }

    fun act() {
        val start = openedAt ?: return
        if (firstActionMs == null) firstActionMs = (now() - start).toInt()
    }

    /** A pull that didn't open the panel ends here too, and is no visit. */
    fun end() {
        if (openedAt == null) return
        val action = firstActionMs
        openedAt = null
        firstActionMs = null
        scope.launch { analytics.panelVisited(action) }
    }
}
