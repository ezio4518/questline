package io.github.ezio4518.questline.logging

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.logging.LogEntry
import io.github.ezio4518.questline.core.logging.LogLevel
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.isDebuggable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Sends crashes to Crashlytics, for as long as the user agrees to share the usage. */
class CrashReports private constructor(private val crashlytics: FirebaseCrashlytics) {
    fun startIn(scope: CoroutineScope, settings: SettingsRepository) {
        keepTextOut()
        scope.launch {
            settings.settings.map { it.shareUsage }.distinctUntilChanged().collect { isAgreed ->
                crashlytics.isCrashlyticsCollectionEnabled = isAgreed
                if (!isAgreed) crashlytics.deleteUnsentReports()
            }
        }
    }

    /** The lines before a crash go into its report. An error is a report of its own. */
    fun loggerAbove(next: Logger): Logger = object : Logger {
        override fun log(entry: LogEntry) {
            next.log(entry)
            if (entry.level != LogLevel.DEBUG) crashlytics.log(entry.text)
            if (entry.level == LogLevel.ERROR) {
                entry.cause?.let { crashlytics.recordException(it.withoutMessages()) }
            }
        }
    }

    /** Crashlytics has set its own handler before the app starts, and gets the crash from this one. */
    private fun keepTextOut() {
        val next = Thread.getDefaultUncaughtExceptionHandler() ?: return
        Thread.setDefaultUncaughtExceptionHandler { thread, crash ->
            next.uncaughtException(thread, crash.withoutMessages())
        }
    }

    companion object {
        /** Null in the debug app, and in a build without `google-services.json`. */
        fun of(context: Context): CrashReports? {
            val isConnected = FirebaseApp.getApps(context).isNotEmpty()
            if (!isConnected || context.isDebuggable) return null
            return CrashReports(FirebaseCrashlytics.getInstance())
        }
    }
}
