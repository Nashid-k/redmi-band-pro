package com.redmibandpro.apple.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import club.touchtech.openmemeband.protocol.features.CalendarEntry

/**
 * Reads upcoming events from the phone's calendar provider. Nothing is stored here; the list is
 * only sent to the band's calendar.
 */
object PhoneCalendar {
    private const val PREFS = "band_features"
    private const val KEY_AUTO = "calendar_auto_sync"

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun isAutoSync(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO, false)

    fun setAutoSync(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO, enabled).apply()
    }

    fun upcoming(context: Context, days: Int = 7, limit: Int = 30): List<CalendarEntry> {
        if (!hasPermission(context)) return emptyList()
        val now = System.currentTimeMillis()
        val until = now + days.coerceIn(1, 30) * 24L * 3600 * 1000
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(now.toString())
            .appendPath(until.toString())
            .build()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DESCRIPTION,
        )
        data class Row(val eventId: Long, val begin: Long, val entry: CalendarEntry)
        val rows = ArrayList<Row>()
        runCatching {
            context.contentResolver.query(uri, projection, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
                while (c.moveToNext() && rows.size < limit * 2) {
                    val title = c.getString(1)?.trim().orEmpty()
                    if (title.isEmpty()) continue
                    val begin = c.getLong(2)
                    val finish = c.getLong(3)
                    if (finish <= begin) continue
                    val allDay = c.getInt(4) != 0
                    rows += Row(
                        eventId = c.getLong(0),
                        begin = begin,
                        entry = CalendarEntry(
                            title = title,
                            start = begin / 1000,
                            end = finish / 1000,
                            allDay = allDay,
                            notifyMinutesBefore = 0,
                            location = c.getString(5)?.trim().orEmpty(),
                            description = c.getString(6)?.trim().orEmpty(),
                        ),
                    )
                }
            }
        }
        if (rows.isEmpty()) return emptyList()
        val ids = rows.map { it.eventId }.distinct().take(40)
        val alerts = HashMap<Long, Int>()
        runCatching {
            val selection = ids.joinToString(" OR ") { "${CalendarContract.Reminders.EVENT_ID} = ?" }
            context.contentResolver.query(
                CalendarContract.Reminders.CONTENT_URI,
                arrayOf(CalendarContract.Reminders.EVENT_ID, CalendarContract.Reminders.MINUTES),
                selection,
                ids.map { it.toString() }.toTypedArray(),
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val minutes = c.getInt(1)
                    if (minutes < 0) continue
                    val previous = alerts[id]
                    if (previous == null || minutes < previous) alerts[id] = minutes
                }
            }
        }
        return rows.map { row -> row.entry.copy(notifyMinutesBefore = alerts[row.eventId] ?: 0) }
            .sortedBy { it.start }
            .take(limit)
    }
}
