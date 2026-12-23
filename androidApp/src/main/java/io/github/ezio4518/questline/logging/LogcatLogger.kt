package io.github.ezio4518.questline.logging

import android.util.Log
import io.github.ezio4518.questline.core.logging.LogEntry
import io.github.ezio4518.questline.core.logging.LogLevel
import io.github.ezio4518.questline.core.logging.Logger

class LogcatLogger : Logger {
    override fun log(entry: LogEntry) {
        when (entry.level) {
            LogLevel.DEBUG -> Log.d(entry.tag, entry.text, entry.cause)
            LogLevel.INFO -> Log.i(entry.tag, entry.text, entry.cause)
            LogLevel.WARN -> Log.w(entry.tag, entry.text, entry.cause)
            LogLevel.ERROR -> Log.e(entry.tag, entry.text, entry.cause)
        }
    }
}
