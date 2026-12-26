package io.github.ezio4518.questline.system

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Instances
import io.github.ezio4518.questline.core.data.PhoneCalendar
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarInfo
import io.github.ezio4518.questline.core.model.EventItem
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withContext

/** Android's own store of calendars. Google's app and others fill it for the accounts on the phone. */
class CalendarOnPhone(
    private val context: Context,
    private val worker: CoroutineDispatcher = Dispatchers.IO
) : PhoneCalendar {
    private val resolver: ContentResolver get() = context.contentResolver

    override fun changes(): Flow<Unit> {
        if (!context.mayReadCalendar()) return emptyFlow()
        return callbackFlow {
            val observer = object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) {
                    trySend(Unit)
                }
            }
            resolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
            awaitClose { resolver.unregisterContentObserver(observer) }
        }
    }

    override suspend fun calendars(): List<CalendarInfo>? = withContext(worker) {
        storedCalendars()?.map { it.info }?.distinctBy { it.id }
    }

    override suspend fun events(
        calendars: Set<CalendarId>,
        from: Instant,
        to: Instant
    ): List<EventItem>? = withContext(worker) {
        val stored = storedCalendars()?.filter { it.info.id in calendars }
            ?.associate { it.rowId to it.info.id }
        stored?.let { readEvents(it, from, to) }
    }

    private fun storedCalendars(): List<StoredCalendar>? =
        read(Calendars.CONTENT_URI, StoredCalendar.COLUMNS, "${Calendars.SYNC_EVENTS} = 1") {
            it.toStoredCalendar()
        }

    private fun readEvents(
        calendars: Map<Long, CalendarId>,
        from: Instant,
        to: Instant
    ): List<EventItem>? {
        val time = Instances.CONTENT_URI.buildUpon().let {
            ContentUris.appendId(it, from.toEpochMilliseconds())
            ContentUris.appendId(it, to.toEpochMilliseconds())
            it.build()
        }
        val rowIds = calendars.keys.joinToString()
        val events = read(time, EVENT_COLUMNS, "${Instances.CALENDAR_ID} IN ($rowIds)") {
            it.toEventItem(calendars)
        }
        val guests = events?.let(::optionalGuests)
        return guests?.let { events.map { event -> event.markedOptional(it) } }
    }

    /** Android has no column for it on the event itself. */
    private fun optionalGuests(events: List<EventItem>): List<OptionalGuest>? {
        val ids = events.map { it.id.value }.distinct().joinToString()
        val where = "${Attendees.EVENT_ID} IN ($ids) AND " +
            "${Attendees.ATTENDEE_TYPE} = ${Attendees.TYPE_OPTIONAL}"
        return read(Attendees.CONTENT_URI, OptionalGuest.COLUMNS, where) { it.toOptionalGuest() }
    }

    /** Null when Android refuses, which it can also do right after [mayReadCalendar] said yes. */
    private fun <T : Any> read(
        from: Uri,
        columns: Array<String>,
        where: String,
        row: (Cursor) -> T?
    ): List<T>? = try {
        resolver.query(from, columns, where, null, null)?.use { cursor ->
            generateSequence { cursor.takeIf { it.moveToNext() } }.mapNotNull(row).toList()
        }
    } catch (_: SecurityException) {
        null
    }
}

fun Context.mayReadCalendar(): Boolean =
    checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
