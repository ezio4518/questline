package io.github.ezio4518.questline.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.ezio4518.questline.core.notices.AlarmClock
import kotlin.time.Instant

/** An alarm of Android. It wakes a sleeping phone, and starts the app when that is closed. */
class SystemAlarm(private val context: Context) : AlarmClock {
    override fun wakeAt(instant: Instant?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val ring = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val at = instant?.toEpochMilliseconds()
        when {
            at == null -> alarms.cancel(ring)
            alarms.isExact -> alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring)
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring)
        }
    }
}

/** Before Android 12 every app could do it. */
internal val AlarmManager.isExact: Boolean
    get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || canScheduleExactAlarms()
