package com.turni.app.gcal

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import androidx.core.content.ContextCompat
import com.turni.app.TurniApp
import com.turni.app.domain.CalendarDiff
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Un calendario del telefono in cui si può scrivere (es. uno del tuo account Google). */
data class DeviceCalendar(val id: Long, val name: String, val account: String, val color: Int)

/**
 * Copia i turni in un calendario del telefono. Se è un calendario Google, Android lo sincronizza
 * da solo con l'account, e chi lo vede in condivisione (la famiglia) riceve i turni.
 */
object CalendarSync {
    private const val PAST_DAYS = 31L
    private const val FUTURE_DAYS = 366L
    private const val PREFS = "calendar_sync"
    private const val KEY_EVENTS = "events" // "giorno|idEvento|impronta"

    private val mutex = Mutex()

    fun hasPermission(context: Context): Boolean =
        listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR).all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    suspend fun calendars(context: Context): List<DeviceCalendar> = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext emptyList()
        val result = mutableListOf<DeviceCalendar>()
        context.contentResolver.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME, Calendars.CALENDAR_COLOR),
            "${Calendars.CALENDAR_ACCESS_LEVEL} >= ?",
            arrayOf(Calendars.CAL_ACCESS_CONTRIBUTOR.toString()),
            "${Calendars.ACCOUNT_NAME}, ${Calendars.CALENDAR_DISPLAY_NAME}",
        )?.use { c ->
            while (c.moveToNext()) {
                result += DeviceCalendar(c.getLong(0), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getInt(3))
            }
        }
        result
    }

    /** Allinea il calendario scelto con i turni. Non fa niente se la copia è spenta. */
    suspend fun sync(context: Context) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val app = context.applicationContext as TurniApp
            val calendarId = app.settings.calendarId.value ?: return@withContext
            if (!hasPermission(context)) return@withContext

            val today = LocalDate.now()
            val from = today.minusDays(PAST_DAYS)
            val to = today.plusDays(FUTURE_DAYS)
            val types = app.repository.allShiftTypes().associateBy { it.id }
            val zone = ZoneId.systemDefault()

            val desired = mutableMapOf<Long, ContentValues>()
            for ((date, entry) in app.repository.schedule(from, to)) {
                val type = entry?.shiftTypeId?.let { types[it] } ?: continue
                val v = ContentValues()
                v.put(Events.CALENDAR_ID, calendarId)
                v.put(Events.TITLE, "Turno: ${type.name}")
                if (entry.note.isNotBlank()) v.put(Events.DESCRIPTION, entry.note)
                if (type.isOff) {
                    v.put(Events.ALL_DAY, 1)
                    v.put(Events.EVENT_TIMEZONE, "UTC")
                    v.put(Events.DTSTART, date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
                    v.put(Events.DTEND, date.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
                } else {
                    val start = date.atStartOfDay().plusMinutes(type.startMinute.toLong())
                    var end = date.atStartOfDay().plusMinutes(type.endMinute.toLong())
                    if (!end.isAfter(start)) end = end.plusDays(1)
                    v.put(Events.EVENT_TIMEZONE, zone.id)
                    v.put(Events.DTSTART, start.atZone(zone).toInstant().toEpochMilli())
                    v.put(Events.DTEND, end.atZone(zone).toInstant().toEpochMilli())
                }
                desired[date.toEpochDay()] = v
            }

            val stored = loadStored(context)
            val prints = desired.mapValues { (_, v) -> fingerprint(calendarId, v) }
            val plan = CalendarDiff.plan(
                stored.mapValues { it.value.second },
                prints,
                from.toEpochDay(),
                to.toEpochDay(),
            )
            val updated = stored.toMutableMap()
            for (day in plan.delete) {
                stored[day]?.let { (eventId, _) -> deleteEvent(context, eventId) }
                updated.remove(day)
            }
            for (day in plan.insert) {
                val uri = context.contentResolver.insert(Events.CONTENT_URI, desired.getValue(day)) ?: continue
                updated[day] = ContentUris.parseId(uri) to prints.getValue(day)
            }
            saveStored(context, updated)
        }
    }

    /** Toglie dal calendario tutti i turni copiati finora (quando si spegne o si cambia calendario). */
    suspend fun removeAll(context: Context) = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (hasPermission(context)) {
                loadStored(context).values.forEach { (eventId, _) -> deleteEvent(context, eventId) }
            }
            saveStored(context, emptyMap())
        }
    }

    private fun deleteEvent(context: Context, eventId: Long) {
        runCatching {
            context.contentResolver.delete(ContentUris.withAppendedId(Events.CONTENT_URI, eventId), null, null)
        }
    }

    private fun fingerprint(calendarId: Long, v: ContentValues): String = listOf(
        calendarId, v.getAsString(Events.TITLE), v.getAsString(Events.DESCRIPTION),
        v.getAsLong(Events.DTSTART), v.getAsLong(Events.DTEND), v.getAsString(Events.ALL_DAY),
    ).joinToString("¦")

    private fun loadStored(context: Context): Map<Long, Pair<Long, String>> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_EVENTS, emptySet()).orEmpty()
            .mapNotNull { line ->
                val parts = line.split("|", limit = 3)
                val day = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val id = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
                day to (id to parts.getOrElse(2) { "" })
            }.toMap()

    private fun saveStored(context: Context, map: Map<Long, Pair<Long, String>>) {
        val lines = map.map { (day, v) -> "$day|${v.first}|${v.second}" }.toSet()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY_EVENTS, lines).apply()
    }
}
