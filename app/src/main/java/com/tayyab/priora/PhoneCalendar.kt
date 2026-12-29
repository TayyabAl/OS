package com.tayyab.priora

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Instances
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** An event from the phone's own calendars (Google, Outlook and so on). Read only. */
data class Event(val t: String, val start: LocalDateTime, val end: LocalDateTime, val allDay: Boolean, val color: Int, val place: String, val cal: String = "") {
    fun on(d: LocalDate) = start.toLocalDate() <= d && (end > d.atStartOfDay() || start.toLocalDate() == d)
}

/** One calendar on the phone and the account it belongs to. */
class Cal(val id: String, val name: String, val account: String, val color: Int)

object PhoneCalendar {
    fun all(c: Context): List<Cal> { if (!allowed(c)) return emptyList(); val out = ArrayList<Cal>(); runCatching { c.contentResolver.query(Calendars.CONTENT_URI, arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME, Calendars.CALENDAR_COLOR), null, null, null)?.use { q -> while (q.moveToNext()) out += Cal(q.getString(0), q.getString(1) ?: "Calendar", q.getString(2) ?: "This phone", q.getInt(3)) } }; return out.sortedWith(compareBy({ it.account }, { it.name })) }

    fun allowed(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun read(c: Context, from: LocalDate, to: LocalDate): List<Event> {
        if (!Store.db.phoneCal || !allowed(c)) return emptyList()
        val pick = Store.db.cals; if (pick != null && pick.isEmpty()) return emptyList(); val z = ZoneId.systemDefault()
        val u = Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(u, from.minusDays(1).atStartOfDay(z).toInstant().toEpochMilli()); ContentUris.appendId(u, to.plusDays(2).atStartOfDay(z).toInstant().toEpochMilli())
        val out = ArrayList<Event>()
        runCatching {
            c.contentResolver.query(u.build(), arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY, Instances.DISPLAY_COLOR, Instances.EVENT_LOCATION, Instances.CALENDAR_ID), if (pick == null) "${Instances.VISIBLE}=1" else "${Instances.CALENDAR_ID} IN (${pick.joinToString(",") { "?" }})", pick?.toTypedArray(), Instances.BEGIN)?.use { q ->
                while (q.moveToNext()) {
                    val all = q.getInt(3) == 1; val zone: ZoneId = if (all) ZoneOffset.UTC else z // whole-day events are stored in UTC
                    fun at(ms: Long) = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), zone)
                    out += Event(q.getString(0) ?: "Event", at(q.getLong(1)), at(q.getLong(2)), all, q.getInt(4), q.getString(5).orEmpty(), q.getString(6).orEmpty())
                }
            }
        }
        return out.filter { pick == null || it.cal in pick }.filter { it.end.toLocalDate() >= from && it.start.toLocalDate() <= to }
    }
}
