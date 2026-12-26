package io.github.ezio4518.questline.system

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.edit
import io.github.ezio4518.questline.core.analytics.Permission
import io.github.ezio4518.questline.core.analytics.PermissionAnswers
import io.github.ezio4518.questline.core.data.NoticeCare
import io.github.ezio4518.questline.core.model.NoticeHealth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val KNOWS_LATE = "knows_late"

class NoticeCareOnPhone(
    private val context: Context,
    private val scope: CoroutineScope,
    private val answers: PermissionAnswers
) : NoticeCare {
    private val current = MutableStateFlow(NoticeHealth())
    override val health: StateFlow<NoticeHealth> = current.asStateFlow()

    private val prefs get() = context.getSharedPreferences(NOTICES_FILE, Context.MODE_PRIVATE)

    override fun check() {
        scope.launch(Dispatchers.IO) {
            val health = NoticeHealth(
                isAllowed = context.getSystemService(NotificationManager::class.java)
                    .areNotificationsEnabled(),
                isExact = context.getSystemService(AlarmManager::class.java).isExact,
                knowsLate = prefs.getBoolean(KNOWS_LATE, false)
            )
            current.value = health
            answers.found(Permission.NOTIFICATIONS, health.isAllowed)
            answers.found(Permission.EXACT_ALARM, health.isExact)
        }
    }

    override fun openNotificationSettings() {
        answers.asked(Permission.NOTIFICATIONS)
        open(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    }

    /** One look at that screen is enough. Who leaves it off is not asked again. */
    override fun openAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        answers.asked(Permission.EXACT_ALARM)
        scope.launch(Dispatchers.IO) { prefs.edit { putBoolean(KNOWS_LATE, true) } }
        open(
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.fromParts("package", context.packageName, null)
            )
        )
    }

    private fun open(screen: Intent) =
        context.startActivity(screen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
