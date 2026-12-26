package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.HandleColor
import io.github.ezio4518.questline.core.model.HandleSettings
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.PanelSide
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.WordingMode
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

/**
 * The settings that follow the user to another phone. Left out is what needs an answer on each
 * phone: the calendars, whether the panel is on, and whether usage is shared.
 */
@Serializable
internal data class SyncedSettings(
    val dayBoundary: LocalTime,
    val wake: LocalTime,
    val sleep: LocalTime,
    val mainQuestCap: Int,
    val escalation: Boolean,
    val autoRollover: Boolean,
    val theme: ThemeMode,
    val wallpaperColors: Boolean,
    val wording: WordingMode,
    val mutedNotices: List<NoticeKind>,
    /** Kinds that start turned off. A phone that doesn't know one yet can't turn it on for all. */
    val wantedNotices: List<NoticeKind>,
    val hideWithKeyboard: Boolean,
    val hideInFullScreen: Boolean,
    val handleSide: PanelSide,
    val handlePosition: Int,
    val handleLength: Int,
    val handleTouchWidth: Int,
    val handleVisibleWidth: Int,
    val handleOpacity: Int,
    val handleColor: HandleColor
)

internal fun AppSettings.toSynced() = SyncedSettings(
    dayBoundary = rules.dayBoundary,
    wake = rules.wake,
    sleep = rules.sleep,
    mainQuestCap = rules.mainQuestCap,
    escalation = rules.escalation,
    autoRollover = rules.autoRollover,
    theme = theme,
    wallpaperColors = wallpaperColors,
    wording = wording,
    mutedNotices = (mutedNotices - NoticeKind.OFF_AT_FIRST).sorted(),
    wantedNotices = (NoticeKind.OFF_AT_FIRST - mutedNotices).sorted(),
    hideWithKeyboard = panel.hideWithKeyboard,
    hideInFullScreen = panel.hideInFullScreen,
    handleSide = panel.handle.side,
    handlePosition = panel.handle.position,
    handleLength = panel.handle.length,
    handleTouchWidth = panel.handle.touchWidth,
    handleVisibleWidth = panel.handle.visibleWidth,
    handleOpacity = panel.handle.opacity,
    handleColor = panel.handle.color
)

internal fun AppSettings.with(synced: SyncedSettings): AppSettings = copy(
    rules = Settings(
        dayBoundary = synced.dayBoundary,
        wake = synced.wake,
        sleep = synced.sleep,
        mainQuestCap = synced.mainQuestCap,
        escalation = synced.escalation,
        autoRollover = synced.autoRollover
    ),
    theme = synced.theme,
    wallpaperColors = synced.wallpaperColors,
    wording = synced.wording,
    mutedNotices = synced.mutedNotices.toSet() +
        (NoticeKind.OFF_AT_FIRST - synced.wantedNotices.toSet()),
    panel = panel.copy(
        hideWithKeyboard = synced.hideWithKeyboard,
        hideInFullScreen = synced.hideInFullScreen,
        handle = HandleSettings(
            side = synced.handleSide,
            position = synced.handlePosition,
            length = synced.handleLength,
            touchWidth = synced.handleTouchWidth,
            visibleWidth = synced.handleVisibleWidth,
            opacity = synced.handleOpacity,
            color = synced.handleColor
        )
    )
)
