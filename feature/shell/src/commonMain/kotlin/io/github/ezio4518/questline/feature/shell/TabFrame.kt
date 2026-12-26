package io.github.ezio4518.questline.feature.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme

private val LOW = 480.dp
private const val LARGEST_LABEL = 1.3f

/**
 * The tabs below [content], or beside it on a phone held sideways, where the height is short.
 *
 * @param showsTabs false for a screen that takes up the whole window.
 *
 * [content] stays at one place in the tree for both, because what a screen remembers across a
 * rotation is tied to that place.
 */
@Composable
internal fun TabFrame(
    tab: Tab,
    onTabChange: (Tab) -> Unit,
    modifier: Modifier = Modifier,
    showsTabs: Boolean = true,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier) {
        val isLow = maxHeight < LOW
        // The tabs already keep clear of these sides, so the screens must not do it again.
        val handled = if (!showsTabs) {
            WindowInsets()
        } else if (isLow) {
            NavigationRailDefaults.windowInsets.only(WindowInsetsSides.Start)
        } else {
            NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Bottom)
        }
        Row(Modifier.fillMaxSize()) {
            if (isLow && showsTabs) Rail(tab, onTabChange)
            Column(Modifier.weight(1f)) {
                Box(Modifier.weight(1f).consumeWindowInsets(handled)) { content() }
                if (!isLow && showsTabs) Bar(tab, onTabChange)
            }
        }
    }
}

@Composable
private fun Bar(tab: Tab, onTabChange: (Tab) -> Unit) {
    NavigationBar {
        for (each in Tab.entries) {
            NavigationBarItem(
                selected = each == tab,
                onClick = { onTabChange(each) },
                icon = { Icon(each.icon, contentDescription = null) },
                label = { Label(each) }
            )
        }
    }
}

@Composable
private fun Rail(tab: Tab, onTabChange: (Tab) -> Unit) {
    NavigationRail {
        for (each in Tab.entries) {
            NavigationRailItem(
                selected = each == tab,
                onClick = { onTabChange(each) },
                icon = { Icon(each.icon, contentDescription = null) },
                label = { Label(each) }
            )
        }
    }
}

@Composable
private fun Label(tab: Tab) {
    // A tab can't grow with the font of the phone, and half a name helps nobody.
    val density = LocalDensity.current
    val limited = Density(density.density, density.fontScale.coerceAtMost(LARGEST_LABEL))
    CompositionLocalProvider(LocalDensity provides limited) {
        Text(QuestlineTheme.words.label(tab), overflow = TextOverflow.Ellipsis, maxLines = 1)
    }
}
