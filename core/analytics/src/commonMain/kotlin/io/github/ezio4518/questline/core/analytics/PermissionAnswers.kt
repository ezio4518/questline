package io.github.ezio4518.questline.core.analytics

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the user can allow the app, or not. */
enum class Permission { OVERLAY, NOTIFICATIONS, EXACT_ALARM, BATTERY, CALENDAR }

/**
 * Counts what the user decided on a screen of the phone. Android doesn't tell the app, so the answer
 * is what the app finds when it is back. An answer is lost when Android ends the app meanwhile.
 */
class PermissionAnswers(
    private val analytics: AnalyticsTracker,
    private val scope: CoroutineScope
) {
    /** True once the user has left the app, because a look before that finds the old state. */
    private val asked = MutableStateFlow(emptyMap<Permission, Boolean>())

    fun asked(permission: Permission) = asked.update { it + (permission to false) }

    fun appLeft() = asked.update { all -> all.mapValues { true } }

    fun found(permission: Permission, isGranted: Boolean) {
        val before = asked.getAndUpdate { all ->
            if (all[permission] == true) all - permission else all
        }
        if (before[permission] == true) decided(permission, isGranted)
    }

    /** For a question that Android answers at once. */
    fun decided(permission: Permission, isGranted: Boolean) {
        scope.launch { analytics.permissionAnswered(permission, isGranted) }
    }
}
