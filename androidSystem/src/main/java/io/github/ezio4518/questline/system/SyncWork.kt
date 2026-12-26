package io.github.ezio4518.questline.system

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.ezio4518.questline.core.data.Backup
import io.github.ezio4518.questline.core.sync.SyncOutcome
import io.github.ezio4518.questline.core.sync.SyncProblem
import java.util.concurrent.TimeUnit
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private const val SOON = "sync-soon"
private const val REGULAR = "sync-regular"
private const val EVERY_HOURS = 6L
private const val MAX_TRIES = 5

private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

/** Sends what the user changed, as soon as the phone is online, also after the app was closed. */
class SoonSync(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters),
    KoinComponent {
    private val backup: Backup by inject()

    override suspend fun doWork(): Result {
        val problem = (backup.sync() as? SyncOutcome.Failed)?.problem
        val canPass = problem == SyncProblem.OFFLINE || problem == SyncProblem.OTHER
        return if (canPass && runAttemptCount < MAX_TRIES) Result.retry() else Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val sync = OneTimeWorkRequestBuilder<SoonSync>().setConstraints(online).build()
            // One that waits offline is replaced, or each change would add another one.
            WorkManager.getInstance(context)
                .enqueueUniqueWork(SOON, ExistingWorkPolicy.REPLACE, sync)
        }
    }
}

/** Brings what other phones changed, so that the reminders fit even when nobody opens the app. */
class RegularSync(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters),
    KoinComponent {
    private val backup: Backup by inject()

    override suspend fun doWork(): Result {
        backup.sync()
        return Result.success()
    }

    companion object {
        /** Runs as long as the app does. */
        suspend fun follow(context: Context, backup: Backup) = backup.isOn.collect { isOn ->
            val work = WorkManager.getInstance(context)
            if (isOn) {
                val sync =
                    PeriodicWorkRequestBuilder<RegularSync>(EVERY_HOURS, TimeUnit.HOURS)
                        .setConstraints(online).build()
                work.enqueueUniquePeriodicWork(REGULAR, ExistingPeriodicWorkPolicy.KEEP, sync)
            } else {
                work.cancelUniqueWork(SOON)
                work.cancelUniqueWork(REGULAR)
            }
        }
    }
}
