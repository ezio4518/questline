package io.github.ezio4518.questline.logging

import android.util.Log
import io.github.ezio4518.questline.core.analytics.Analytics
import io.github.ezio4518.questline.core.analytics.AnalyticsEvent

private const val TAG = "QuestlineEvents"

/** Shows the events to a developer. Nothing leaves the phone. */
class LogcatAnalytics : Analytics {
    override fun track(event: AnalyticsEvent) {
        Log.d(TAG, event.toString())
    }
}
