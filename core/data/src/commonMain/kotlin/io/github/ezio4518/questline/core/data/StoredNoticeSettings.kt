package io.github.ezio4518.questline.core.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.ezio4518.questline.core.model.NoticeKind

private object NoticeKeys {
    val muted = stringSetPreferencesKey("muted_notices")

    /** Only kinds that start turned off, so that a file from before such a kind keeps it off. */
    val wanted = stringSetPreferencesKey("wanted_notices")
}

internal fun Preferences.toMutedNotices(): Set<NoticeKind> =
    kinds(NoticeKeys.muted) + (NoticeKind.OFF_AT_FIRST - kinds(NoticeKeys.wanted))

internal fun MutablePreferences.saveMuted(notices: Set<NoticeKind>) {
    this[NoticeKeys.muted] = notices.names()
    this[NoticeKeys.wanted] = (NoticeKind.OFF_AT_FIRST - notices).names()
}

private fun Preferences.kinds(key: Preferences.Key<Set<String>>): Set<NoticeKind> =
    this[key].orEmpty().mapNotNull { name -> NoticeKind.entries.find { it.name == name } }.toSet()

private fun Set<NoticeKind>.names(): Set<String> = map { it.name }.toSet()
