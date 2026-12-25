package io.github.ezio4518.questline.feature.shell

import androidx.compose.ui.graphics.vector.ImageVector
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.core.words.settings
import io.github.ezio4518.questline.feature.components.QuestlineIcons

/** The places that the bar leads to, from left to right. The app starts at the first one. */
enum class Tab {
    TODAY,
    UPCOMING,
    VAULT,
    SETTINGS
}

internal val Tab.icon: ImageVector
    get() = when (this) {
        Tab.TODAY -> QuestlineIcons.Today
        Tab.UPCOMING -> QuestlineIcons.Upcoming
        Tab.VAULT -> QuestlineIcons.Vault
        Tab.SETTINGS -> QuestlineIcons.Settings
    }

internal fun Words.label(tab: Tab): String = when (tab) {
    Tab.TODAY -> today
    Tab.UPCOMING -> upcoming
    Tab.VAULT -> vault
    Tab.SETTINGS -> settings.title
}
