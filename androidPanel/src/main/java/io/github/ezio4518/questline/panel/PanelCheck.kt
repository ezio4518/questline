package io.github.ezio4518.questline.panel

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.ezio4518.questline.core.analytics.AnalyticsTracker
import io.github.ezio4518.questline.core.data.PanelCare
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.PanelProblem
import io.github.ezio4518.questline.core.notices.NoticeEngine
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private const val NAME = "panel-check"

/** Looks from time to time whether the panel is still there, and starts it again if it is not. */
class PanelCheck(private val context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters),
    KoinComponent {
    private val settings: SettingsRepository by inject()
    private val care: PanelCare by inject()
    private val analytics: AnalyticsTracker by inject()
    private val notices: NoticeEngine by inject()

    override suspend fun doWork(): Result {
        val isOn = settings.settings.first().panel.isOn
        if (!isOn) WorkManager.getInstance(context).cancelUniqueWork(NAME)
        if (isOn && !PanelService.isRunning && context.canShowPanel()) {
            try {
                PanelService.start(context)
            } catch (_: IllegalStateException) {
                // Without the battery exception, Android lets no service start from here. The next
                // start of the app brings the panel back, so the user is asked for one.
                val brand = care.health.value.brand
                analytics.panelHasProblem(PanelProblem.START_REFUSED, brand)
                notices.panelStopped()
            }
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val check = PeriodicWorkRequestBuilder<PanelCheck>(
                PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS,
                TimeUnit.MILLISECONDS
            ).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, check)
        }
    }
}
