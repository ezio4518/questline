package io.github.ezio4518.questline.core.analytics

import io.github.ezio4518.questline.core.data.CommandResult
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Tells [analytics] what happens in the app, for as long as the user agrees to that. */
class AnalyticsTracker(
    private val quests: Quests,
    private val settings: SettingsRepository,
    private val analytics: Analytics
) {
    /** To be called before the first command. A result that nobody listens to is gone. */
    fun startIn(scope: CoroutineScope) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            quests.results.collect { result ->
                if (result is CommandResult.Saved) track(result.decision.events(result.surface))
            }
        }
        scope.launch {
            settings.settings.map { it.wording }.distinctUntilChanged().drop(1).collect { mode ->
                track(
                    listOf(
                        AnalyticsEvent(EventName.WORDING_MODE_CHANGED) { put(Property.MODE, mode) }
                    )
                )
            }
        }
    }

    private suspend fun track(events: List<AnalyticsEvent>) {
        if (events.isNotEmpty() && settings.settings.first().shareUsage) {
            events.forEach(analytics::track)
        }
    }
}
