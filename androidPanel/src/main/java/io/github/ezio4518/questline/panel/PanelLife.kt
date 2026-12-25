package io.github.ezio4518.questline.panel

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.core.content.edit
import io.github.ezio4518.questline.core.model.PanelProblem

private const val FILE = "panel_life"
private const val RUNS_IN = "runs_in"

/**
 * Remembers on disk that the panel runs. The mark is still there at the next start when somebody
 * ended the app without telling it. It reads from disk, so not on the main thread.
 */
internal class PanelLife(private val context: Context) {
    private val prefs get() = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** What ended the last run, or null when that was in order. */
    fun begin(): PanelProblem? {
        val now = period()
        val before = prefs.getString(RUNS_IN, null)
        prefs.edit(commit = true) { putString(RUNS_IN, now) }
        return when {
            before != now -> null
            appCrashed() -> PanelProblem.CRASHED
            else -> PanelProblem.STOPPED
        }
    }

    fun end() = prefs.edit { remove(RUNS_IN) }

    /** A restart of the phone and an update of the app end the panel too, and nobody is to blame. */
    private fun period(): String {
        val boots = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        return "$boots/$installed"
    }

    private fun appCrashed(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val last = context.getSystemService(ActivityManager::class.java)
            .getHistoricalProcessExitReasons(null, 0, 1)
            .firstOrNull()
        return last?.reason in CRASHES
    }

    private companion object {
        val CRASHES = setOf(
            ApplicationExitInfo.REASON_CRASH,
            ApplicationExitInfo.REASON_CRASH_NATIVE,
            ApplicationExitInfo.REASON_ANR
        )
    }
}
