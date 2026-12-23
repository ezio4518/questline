package io.github.ezio4518.questline

import android.app.Application
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.logging.LogcatLogger

class QuestlineApp : Application() {
    val logger: Logger = LogcatLogger()
}
