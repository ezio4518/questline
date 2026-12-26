package io.github.ezio4518.questline.feature.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.ScreenOrientation
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import org.junit.Rule
import org.junit.Test

class TabFrameScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = PHONE)

    private fun shoot(showsTabs: Boolean = true) = paparazzi.snapshot {
        QuestlineTheme {
            Surface {
                TabFrame(Tab.UPCOMING, onTabChange = {}, showsTabs = showsTabs) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("The screen")
                    }
                }
            }
        }
    }

    @Test
    fun upright() = shoot()

    @Test
    fun sideways() {
        paparazzi.unsafeUpdateConfig(PHONE.copy(orientation = ScreenOrientation.LANDSCAPE))
        shoot()
    }

    @Test
    fun theNamesStayWholeWithTheLargestFont() {
        paparazzi.unsafeUpdateConfig(PHONE.copy(fontScale = 2f))
        shoot()
    }

    @Test
    fun aScreenWithoutTabs() = shoot(showsTabs = false)

    private companion object {
        val PHONE = DeviceConfig.PIXEL_6A
    }
}
