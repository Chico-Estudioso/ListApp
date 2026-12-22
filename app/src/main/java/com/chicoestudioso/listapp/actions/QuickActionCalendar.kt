package com.chicoestudioso.listapp.actions

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.TimeZone

data class CalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val color: Int
) {
    val label: String
        get() = if (accountName.isBlank() || accountName == displayName) {
            displayName
        } else {
            "$displayName ($accountName)"
        }
}

/** Acceso directo a [CalendarContract] con alternativa de formulario prellenado. */
object QuickActionCalendar {

    val permissions: Array<String> = arrayOf(
        Manifest.permission.READ_CALENDAR,
        Manifest.permission.WRITE_CALENDAR
    )

    fun hasPermission(context: Context): Boolean = permissions.all { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    /** Calendarios visibles donde la app puede escribir, ordenados por cuenta y nombre. */
    fun writableCalendars(context: Context): List<CalendarInfo> {
        if (!hasPermission(context)) return emptyList()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )
        val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
        val args = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())
        val result = mutableListOf<CalendarInfo>()
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                args,
                "${CalendarContract.Calendars.ACCOUNT_NAME} ASC, " +
                    "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accountIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val colorIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    if (result.any { it.id == id }) continue
                    val name = cursor.getString(nameIndex)?.takeIf { it.isNotBlank() } ?: "Calendario"
                    val account = cursor.getString(accountIndex).orEmpty()
                    val color = if (cursor.isNull(colorIndex)) 0xFF3F51B5.toInt() else cursor.getInt(colorIndex)
                    result += CalendarInfo(id, name, account, color)
                }
            }
        }
        return result
    }

    /** Inserta el evento directamente en [calendarId]. Devuelve el id del evento si se creó. */
    fun insertEvent(
        context: Context,
        calendarId: Long,
        event: QuickAction.CalendarEvent
    ): Result<Long?> = runCatching {
        if (!hasPermission(context)) error("Sin permiso de calendario")
        val allDay = event.allDay
        val start = if (allDay) utcMidnightOfLocalDate(event.startMillis) else event.startMillis
        var end = if (allDay) utcMidnightOfLocalDate(event.endMillis) else event.endMillis
        if (end <= start) {
            end = start + if (allDay) DAY_MS else 60L * 60L * 1000L
        }
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, event.title.ifBlank { "Evento" })
            put(CalendarContract.Events.DTSTART, start)
            put(CalendarContract.Events.DTEND, end)
            put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
            put(
                CalendarContract.Events.EVENT_TIMEZONE,
                if (allDay) "UTC" else TimeZone.getDefault().id
            )
            event.location?.takeIf { it.isNotBlank() }?.let { location ->
                put(CalendarContract.Events.EVENT_LOCATION, location)
            }
            put(CalendarContract.Events.HAS_ALARM, 0)
        }
        val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            ?: error("El calendario no devolvió el evento")
        uri.lastPathSegment?.toLongOrNull()
    }

    /** Intent estándar para abrir el formulario de evento prellenado. */
    fun fallbackIntent(event: QuickAction.CalendarEvent): Intent =
        Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startMillis)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, event.allDay)
            .putExtra(CalendarContract.Events.TITLE, event.title)
            .apply {
                event.location?.takeIf { it.isNotBlank() }?.let { location ->
                    putExtra(CalendarContract.Events.EVENT_LOCATION, location)
                }
            }

    fun openFallback(context: Context, event: QuickAction.CalendarEvent): Boolean =
        runCatching {
            context.startActivity(
                fallbackIntent(event).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess

    private fun utcMidnightOfLocalDate(localMillis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = localMillis }
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
        return utc.timeInMillis
    }

    private const val DAY_MS = 24L * 60L * 60L * 1000L
}
