package io.github.ezio4518.questline

import android.Manifest.permission.READ_CALENDAR
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.lifecycle.lifecycleScope
import io.github.ezio4518.questline.core.analytics.Permission
import io.github.ezio4518.questline.core.analytics.PermissionAnswers
import io.github.ezio4518.questline.core.data.CalendarFeed
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSettings
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.feature.shell.CalendarActions
import io.github.ezio4518.questline.system.accountsIntent
import io.github.ezio4518.questline.system.appSettingsIntent
import io.github.ezio4518.questline.system.eventIntent
import io.github.ezio4518.questline.system.mayReadCalendar
import io.github.ezio4518.questline.system.openIfPossible
import kotlinx.coroutines.launch

/** Asks for the calendar. Only an activity can do that, and only while it is being created. */
internal class CalendarAccess(
    private val activity: ComponentActivity,
    private val feed: CalendarFeed,
    private val settings: SettingsRepository,
    private val answers: PermissionAnswers
) : CalendarActions {
    private var waitsForPermission = false

    private val question = activity.registerForActivityResult(RequestPermission()) { isGiven ->
        val mayAskAgain = activity.shouldShowRequestPermissionRationale(READ_CALENDAR)
        when {
            isGiven -> turnOn()

            mayAskAgain -> change { it.copy(isOffered = false) }

            // Android shows its question only twice. After that, only its settings are left.
            else -> {
                waitsForPermission = true
                activity.openIfPossible(activity.appSettingsIntent())
            }
        }
        if (isGiven || mayAskAgain) {
            answers.decided(Permission.CALENDAR, isGiven)
        } else {
            answers.asked(Permission.CALENDAR)
        }
    }

    override fun connect() =
        if (activity.mayReadCalendar()) turnOn() else question.launch(READ_CALENDAR)

    override fun fix(problem: CalendarProblem) = when (problem) {
        CalendarProblem.NOT_ALLOWED -> connect()
        CalendarProblem.NO_CALENDAR -> activity.openIfPossible(accountsIntent())
    }

    override fun open(event: EventLink) = activity.openIfPossible(eventIntent(event))

    override fun answered(event: EventId) = change { it.copy(asked = it.asked + event) }

    /** To be called on every return to the app. */
    fun check() {
        val isAllowed = activity.mayReadCalendar()
        answers.found(Permission.CALENDAR, isAllowed)
        if (waitsForPermission && isAllowed) {
            waitsForPermission = false
            turnOn()
        }
        feed.check()
    }

    private fun turnOn() {
        change { it.answered(isOn = true) }
        feed.check()
    }

    private fun change(change: (CalendarSettings) -> CalendarSettings) {
        activity.lifecycleScope.launch {
            settings.update { it.copy(calendar = change(it.calendar)) }
        }
    }
}
