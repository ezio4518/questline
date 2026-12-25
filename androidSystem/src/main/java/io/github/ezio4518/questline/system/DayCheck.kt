package io.github.ezio4518.questline.system

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.ezio4518.questline.core.notices.NoticeEngine
import java.util.concurrent.TimeUnit
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private const val NAME = "day-check"
private const val EVERY_HOURS = 6L

/**
 * A second way to the next day and the next reminder. Android deletes the alarms when the user takes
 * the permission for them back, and tells nobody, but it keeps this.
 */
class DayCheck(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters),
    KoinComponent {
    private val engine: NoticeEngine by inject()

    override suspend fun doWork(): Result {
        engine.tick()
        return Result.success()
    }

    companion object {
        /** It reads from disk, so not on the main thread. */
        fun schedule(context: Context) {
            val check =
                PeriodicWorkRequestBuilder<DayCheck>(EVERY_HOURS, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, check)
        }
    }
}
