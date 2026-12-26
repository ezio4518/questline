package io.github.ezio4518.questline.system

import android.content.Context
import android.provider.CalendarContract
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.notices.NoticeEngine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private const val NAME = "calendar-check"

/** Starts the app when the calendar changes, so that a new event sets the alarm for its notice. */
class CalendarCheck(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters),
    KoinComponent {
    private val engine: NoticeEngine by inject()
    private val settings: SettingsRepository by inject()

    override suspend fun doWork(): Result {
        engine.tick()
        // Android tells only once, so every check asks for the next one.
        if (settings.settings.first().saysEvents) {
            schedule(applicationContext, ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
        return Result.success()
    }

    companion object {
        /** Runs as long as the app does. */
        suspend fun follow(context: Context, settings: SettingsRepository) =
            settings.settings.map { it.saysEvents }.distinctUntilChanged().collect { isWanted ->
                if (isWanted) {
                    schedule(context, ExistingWorkPolicy.KEEP)
                } else {
                    WorkManager.getInstance(context).cancelUniqueWork(NAME)
                }
            }

        private fun schedule(context: Context, policy: ExistingWorkPolicy) {
            val whenChanged = Constraints.Builder()
                .addContentUriTrigger(CalendarContract.CONTENT_URI, triggerForDescendants = true)
                .build()
            val check =
                OneTimeWorkRequestBuilder<CalendarCheck>().setConstraints(whenChanged).build()
            WorkManager.getInstance(context).enqueueUniqueWork(NAME, policy, check)
        }
    }
}

private val AppSettings.saysEvents: Boolean
    get() = calendar.isOn && NoticeKind.EVENT_SOON !in mutedNotices
