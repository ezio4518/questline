package io.github.ezio4518.questline.feature.onboarding

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.NoticeHealth
import io.github.ezio4518.questline.core.model.PanelHealth

/** @property steps the pages for this user. Who has tasks already needs no first one. */
@Immutable
data class OnboardingState(
    val step: IntroStep,
    val steps: List<IntroStep>,
    val settings: AppSettings,
    val panel: PanelHealth = PanelHealth(),
    val notices: NoticeHealth = NoticeHealth()
) {
    val isLast: Boolean get() = step == steps.last()

    val hasPanel: Boolean get() = settings.panel.isOn && panel.isAllowed
}

/**
 * The login as the first page sees it.
 *
 * @property isReady signed in, and the tasks of the account are here or can't be had now.
 * @property problem why the last try did nothing.
 */
@Immutable
data class IntroLogin(
    val isSignedIn: Boolean = false,
    val isBusy: Boolean = false,
    val isReady: Boolean = false,
    val problem: String? = null
)
