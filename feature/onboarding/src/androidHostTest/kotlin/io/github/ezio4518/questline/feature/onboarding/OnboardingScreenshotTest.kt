package io.github.ezio4518.questline.feature.onboarding

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.NoticeHealth
import io.github.ezio4518.questline.core.model.PanelHealth
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.WordingMode
import io.github.ezio4518.questline.core.words.AccountTexts
import io.github.ezio4518.questline.core.words.words
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import org.junit.Rule
import org.junit.Test

class OnboardingScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = PHONE)

    private fun shoot(
        step: IntroStep,
        settings: AppSettings = AppSettings(),
        login: IntroLogin = IntroLogin(),
        dark: Boolean = true
    ) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = settings.wording.words) {
            OnboardingScreen(
                state = OnboardingState(
                    step = step,
                    steps = IntroStep.entries,
                    settings = settings,
                    panel = PanelHealth(isAllowed = settings.panel.isOn, isSpared = false),
                    notices = NoticeHealth(isAllowed = true, isExact = false)
                ),
                login = login,
                actions = OnboardingActions()
            )
        }
    }

    @Test
    fun welcome() = shoot(IntroStep.WELCOME)

    @Test
    fun welcomeOffline() =
        shoot(IntroStep.WELCOME, login = IntroLogin(problem = AccountTexts.SIGN_IN_OFFLINE))

    @Test
    fun welcomeGettingTasks() = shoot(IntroStep.WELCOME, login = IntroLogin(isSignedIn = true))

    @Test
    fun tiers() = shoot(IntroStep.TIERS)

    @Test
    fun tiersLightClassic() = shoot(IntroStep.TIERS, CLASSIC, dark = false)

    @Test
    fun panel() = shoot(IntroStep.PANEL)

    @Test
    fun panelLight() = shoot(IntroStep.PANEL, dark = false)

    @Test
    fun pushes() = shoot(IntroStep.PUSHES)

    @Test
    fun rhythm() = shoot(IntroStep.RHYTHM)

    @Test
    fun phone() = shoot(IntroStep.PHONE, AppSettings(panel = PanelSettings(isOn = true)))

    @Test
    fun firstTaskClassic() = shoot(IntroStep.FIRST_TASK, CLASSIC)

    @Test
    fun welcomeLargestFont() = shootLargest(IntroStep.WELCOME)

    @Test
    fun tiersLargestFont() = shootLargest(IntroStep.TIERS)

    @Test
    fun phoneLargestFont() = shootLargest(IntroStep.PHONE)

    private fun shootLargest(step: IntroStep) {
        paparazzi.unsafeUpdateConfig(LARGEST_FONT)
        shoot(step)
    }

    private companion object {
        val PHONE = DeviceConfig.PIXEL_6A
        val LARGEST_FONT = PHONE.copy(screenHeight = 3600, fontScale = 2f)
        val CLASSIC = AppSettings(wording = WordingMode.CLASSIC)
    }
}
