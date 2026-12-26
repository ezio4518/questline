package io.github.ezio4518.questline

import android.app.Application
import android.os.StrictMode
import io.github.ezio4518.questline.core.analytics.AnalyticsTracker
import io.github.ezio4518.questline.core.data.CalendarFeed
import io.github.ezio4518.questline.core.data.OwnChanges
import io.github.ezio4518.questline.core.notices.NoticeEngine
import io.github.ezio4518.questline.feature.rituals.MissedDays
import io.github.ezio4518.questline.logging.CrashReports
import io.github.ezio4518.questline.system.CalendarCheck
import io.github.ezio4518.questline.system.DayCheck
import io.github.ezio4518.questline.system.RegularSync
import io.github.ezio4518.questline.system.SoonSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class QuestlineApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (isDebuggable) reportSlips()
        val koin = startKoin {
            androidContext(this@QuestlineApp)
            modules(appModule)
        }.koin
        val scope = koin.get<CoroutineScope>()
        CrashReports.of(this)?.startIn(scope, koin.get())
        koin.get<AnalyticsTracker>().run {
            startIn(scope)
            watch(koin.get<CalendarFeed>().state, scope)
        }
        koin.get<MissedDays>().startIn(scope)
        koin.get<NoticeEngine>().startIn(scope)
        scope.launch(Dispatchers.IO) { DayCheck.schedule(this@QuestlineApp) }
        scope.launch(Dispatchers.IO) { CalendarCheck.follow(this@QuestlineApp, koin.get()) }
        scope.launch(Dispatchers.IO) { RegularSync.follow(this@QuestlineApp, koin.get()) }
        scope.launch(Dispatchers.IO) {
            koin.get<OwnChanges>().follow { SoonSync.schedule(this@QuestlineApp) }
        }
    }

    /** Slow work on the main thread, and things that are never closed, get a line in Logcat. */
    private fun reportSlips() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectActivityLeaks()
                .detectLeakedClosableObjects()
                .detectLeakedRegistrationObjects()
                .penaltyLog()
                .build()
        )
    }
}
