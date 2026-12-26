package io.github.ezio4518.questline.feature.onboarding

import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.NoticeProblem

/** What the user can do on the pages. */
class OnboardingActions(
    val onSignIn: () -> Unit = {},
    val onNext: (isDone: Boolean) -> Unit = {},
    val onBack: () -> Unit = {},
    val onPicturesSkip: () -> Unit = {},
    val onFinish: (title: String) -> Unit = {},
    val onChange: ((AppSettings) -> AppSettings) -> Unit = {},
    val onPanelAsk: () -> Unit = {},
    val onBatteryOpen: () -> Unit = {},
    val onNoticeFix: (NoticeProblem) -> Unit = {},
    val onCalendarConnect: () -> Unit = {}
)
