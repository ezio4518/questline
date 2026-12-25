package io.github.ezio4518.questline.logging

import android.util.Log
import io.github.ezio4518.questline.core.logging.LogEntry
import io.github.ezio4518.questline.core.logging.LogLevel
import io.github.ezio4518.questline.core.logging.Logger

private const val TAG = "Questline"

/** Only this and [LogcatAnalytics] may use Android's own Log. Detekt refuses it anywhere else. */
class LogcatLogger : Logger {
    override fun log(entry: LogEntry) {
        val stack = entry.cause?.stackWithoutMessages()
        val priority = when (entry.level) {
            LogLevel.DEBUG -> Log.DEBUG
            LogLevel.INFO -> Log.INFO
            LogLevel.WARN -> Log.WARN
            LogLevel.ERROR -> Log.ERROR
        }
        Log.println(priority, TAG, listOfNotNull(entry.text, stack).joinToString("\n"))
    }
}
