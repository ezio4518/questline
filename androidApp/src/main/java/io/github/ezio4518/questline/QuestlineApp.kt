package io.github.ezio4518.questline

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class QuestlineApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@QuestlineApp)
            modules(appModule)
        }
    }
}
