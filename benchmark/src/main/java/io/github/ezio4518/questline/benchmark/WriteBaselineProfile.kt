package io.github.ezio4518.questline.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

/** Lists the code of the start and of the panel, so that Android compiles it at the installation. */
class WriteBaselineProfile {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun write() = rule.collect(packageName = APP, includeInStartupProfile = true) {
        turnPanelOn()
        pullPanelOut()
        closePanel()
    }
}
