package io.github.ezio4518.questline

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.openTaskRepository
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.feature.shell.PromptsViewModel
import io.github.ezio4518.questline.feature.today.TodayViewModel
import io.github.ezio4518.questline.logging.LogcatLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Who gets what. Each `single` is made once, when somebody first asks for it. */
val appModule = module {
    single<Logger> { LogcatLogger() }
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { openTaskRepository(androidContext()) }
    single { Quests(get(), get(), get()) }
    viewModel { TodayViewModel(get()) }
    viewModel { PromptsViewModel(get(), get()) }
}
