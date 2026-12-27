package com.tayyab.priora

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Instances
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** An event from the phone's own calendars (Google, Outlook and so on). Read only. */
data class Event(val t: String, val start: LocalDateTime, val end: LocalDateTime, val allDay: Boolean, val color: Int, val place: String) {
    fun on(d: LocalDate) = start.toLocalDate() <= d && (end > d.atStartOfDay() || start.toLocalDate() == d)
}

object PhoneCalendar {
    fun allowed(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun read(c: Context, from: LocalDate, to: LocalDate): List<Event> {
        if (!Store.db.phoneCal || !allowed(c)) return emptyList()
        val z = ZoneId.systemDefault()
        val u = Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(u, from.minusDays(1).atStartOfDay(z).toInstant().toEpochMilli()); ContentUris.appendId(u, to.plusDays(2).atStartOfDay(z).toInstant().toEpochMilli())
        val out = ArrayList<Event>()
        runCatching {
            c.contentResolver.query(u.build(), arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY, Instances.DISPLAY_COLOR, Instances.EVENT_LOCATION), "${Instances.VISIBLE}=1", null, Instances.BEGIN)?.use { q ->
                while (q.moveToNext()) {
                    val all = q.getInt(3) == 1; val zone: ZoneId = if (all) ZoneOffset.UTC else z // whole-day events are stored in UTC
                    fun at(ms: Long) = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), zone)
                    out += Event(q.getString(0) ?: "Event", at(q.getLong(1)), at(q.getLong(2)), all, q.getInt(4), q.getString(5).orEmpty())
                }
            }
        }
        return out.filter { it.end.toLocalDate() >= from && it.start.toLocalDate() <= to }
    }
}
