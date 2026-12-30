package com.tayyab.priora

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** What a typed line means. [spans] are the parts that were understood, for colouring them while typing. */
data class Parsed(
    val title: String, val due: LocalDate? = null, val time: LocalTime? = null, val rep: String? = null,
    val p: Int? = null, val project: String? = null, val labels: List<String> = emptyList(), val spans: List<IntRange> = emptyList(),
)

object Parse {
    private val days = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
    private val months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private const val DAY = "monday|tuesday|wednesday|thursday|friday|saturday|sunday|mon|tue|tues|wed|thu|thurs|fri|sat|sun"
    private const val FULL = "monday|tuesday|wednesday|thursday|friday|saturday|sunday"
    private const val MON = "january|february|march|april|may|june|july|august|september|october|november|december|jan|feb|mar|apr|jun|jul|aug|sept|sep|oct|nov|dec"
    private fun rx(s: String) = Regex("(?<![\\p{L}\\p{N}#@])(?:$s)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
    private fun dayIndex(s: String) = days.indexOfFirst { it.startsWith(s.lowercase().take(3)) }

    private val rPrio = rx("p([1-4])")
    private val rLabel = Regex("(?<!\\S)@([\\p{L}\\p{N}_-]+)")
    private val rProj = Regex("(?<!\\S)#([\\p{L}\\p{N}_-]+)")
    private val rEveryDays = rx("(?:every|har)\\s+((?:$DAY)(?:\\s*(?:,|and|aur)\\s*(?:$DAY))*)")
    private val rEveryN = rx("every\\s+(\\d{1,2})\\s+(day|week|month|year)s?")
    private val rEvery = rx("every\\s*day|daily|har\\s+roz|roz(?:ana)?|every\\s+(?:weekday|workday|week|month|year)|har\\s+(?:hafte|hafta|mahine|mahina|saal)")
    private val rRel = rx("today|aaj|tonight|tomorrow|tmrw|kal|parson?|next\\s+week|agle\\s+hafte|next\\s+month|agle\\s+mahine")
    private val rIn = rx("in\\s+(\\d{1,3})\\s+(day|week|month)s?|(\\d{1,3})\\s+(din)\\s+(?:baad|bad)")
    private val rWeekday = rx("(?:on\\s+|next\\s+|this\\s+)(?:$DAY)|$FULL")
    private val rDM = rx("(?:on\\s+)?(\\d{1,2})(?:st|nd|rd|th)?\\s+($MON)(?:\\s+(20\\d\\d))?")
    private val rMD = rx("(?:on\\s+)?($MON)\\s+(\\d{1,2})(?:st|nd|rd|th)?(?:,?\\s+(20\\d\\d))?")
    private val rIso = rx("(20\\d\\d)-(\\d{1,2})-(\\d{1,2})")
    private val rBaje = rx("(?:(subah|dopahar|dopehar|shaam|sham|raat)\\s+)?(\\d{1,2})(?::([0-5]\\d))?\\s+(?:baje|bajay)")
    private val rAmPm = rx("(?:at\\s+)?(\\d{1,2})(?:[:.]([0-5]\\d))?\\s*(am|pm)")
    private val r24 = rx("(?:at\\s+)?([01]?\\d|2[0-3]):([0-5]\\d)")
    private val rWord = rx("(?:at\\s+)?(noon|midnight)")

    fun line(s: String, now: LocalDate = LocalDate.now(), clock: LocalTime = LocalTime.now(), projects: List<String> = emptyList()): Parsed {
        val spans = ArrayList<IntRange>()
        fun free(r: IntRange) = spans.none { it.first <= r.last && r.first <= it.last }
        fun find(r: Regex) = r.findAll(s).firstOrNull { free(it.range) }?.also { spans += it.range }

        val p = find(rPrio)?.groupValues?.get(1)?.toInt()
        // The longest known project name wins, so names with spaces work too.
        var project = projects.sortedByDescending { it.length }.firstOrNull { n ->
            val i = s.indexOf("#$n", ignoreCase = true)
            val end = i + n.length + 1
            (i >= 0 && (i == 0 || s[i - 1].isWhitespace()) && (end >= s.length || !s[end].isLetterOrDigit())).also { if (it) spans += i until end }
        }
        if (project == null) project = find(rProj)?.groupValues?.get(1)
        val labels = rLabel.findAll(s).filter { free(it.range) }.toList().onEach { spans += it.range }.map { it.groupValues[1] }.distinct()

        var rep: String? = null
        var due: LocalDate? = null
        find(rEveryDays)?.let { m ->
            val d = Regex(DAY, RegexOption.IGNORE_CASE).findAll(m.groupValues[1]).map { dayIndex(it.value) }.distinct().sorted().toList()
            rep = "every " + d.joinToString(", ") { days[it] }
        } ?: find(rEveryN)?.let { m -> rep = "every ${m.groupValues[1]} ${m.groupValues[2].lowercase()}s" }
        ?: find(rEvery)?.let { m ->
            val w = m.value.lowercase()
            rep = when {
                "weekday" in w || "workday" in w -> "every weekday"
                "week" in w || "haft" in w -> "every week"
                "month" in w || "mahin" in w -> "every month"
                "year" in w || "saal" in w -> "every year"
                else -> "every day"
            }
        }

        fun day(y: Int, m: Int, d: Int) = runCatching { LocalDate.of(y, m, d) }.getOrNull()
        fun dm(d: String, mon: String, y: String): LocalDate? {
            val m = months.indexOf(mon.lowercase().take(3)) + 1
            if (y.isNotEmpty()) return day(y.toInt(), m, d.toInt())
            val r = day(now.year, m, d.toInt()) ?: return null
            return if (r < now) day(now.year + 1, m, d.toInt()) else r
        }
        find(rIso)?.let { due = day(it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt()) }
            ?: find(rDM)?.let { due = dm(it.groupValues[1], it.groupValues[2], it.groupValues[3]) }
            ?: find(rMD)?.let { due = dm(it.groupValues[2], it.groupValues[1], it.groupValues[3]) }
            ?: find(rIn)?.let { m ->
                val n = m.groupValues[1].ifEmpty { m.groupValues[3] }.toLong()
                due = when (m.groupValues[2].lowercase()) { "week" -> now.plusWeeks(n); "month" -> now.plusMonths(n); else -> now.plusDays(n) }
            }
            ?: find(rRel)?.let { m ->
                val w = m.value.lowercase()
                due = when {
                    w == "today" || w == "aaj" || w == "tonight" -> now
                    w.startsWith("parso") -> now.plusDays(2)
                    "week" in w || "haft" in w -> now.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                    "month" in w || "mahin" in w -> now.plusMonths(1).withDayOfMonth(1)
                    else -> now.plusDays(1)
                }
            }
            ?: find(rWeekday)?.let { m ->
                val d = DayOfWeek.of(dayIndex(m.value.trim().split(Regex("\\s+")).last()) + 1)
                due = now.with(TemporalAdjusters.next(d))
            }

        var time: LocalTime? = null
        fun at(h: Int, m: String) { if (h in 0..23) time = LocalTime.of(h, m.ifEmpty { "0" }.toInt()) }
        find(rBaje)?.let { m ->
            val h = m.groupValues[2].toInt()
            when (m.groupValues[1].lowercase()) {
                "subah" -> at(if (h == 12) 0 else h, m.groupValues[3])
                "raat" -> at(if (h == 12) 0 else if (h in 1..4) h else if (h < 12) h + 12 else h, m.groupValues[3])
                "" -> at(if (h in 1..6) h + 12 else h, m.groupValues[3])
                else -> at(if (h < 12) h + 12 else h, m.groupValues[3])
            }
        } ?: find(rAmPm)?.let { m ->
            val h = m.groupValues[1].toInt()
            if (h in 1..12) at(h % 12 + if (m.groupValues[3].lowercase() == "pm") 12 else 0, m.groupValues[2])
        } ?: find(r24)?.let { m -> at(m.groupValues[1].toInt(), m.groupValues[2]) }
        ?: find(rWord)?.let { time = if ("noon" in it.value.lowercase()) LocalTime.NOON else LocalTime.MIDNIGHT }

        rep?.let { r -> if (due == null) due = first(r, now, time?.let { it <= clock } == true) }
        if (due == null && time != null) due = if (time!! > clock) now else now.plusDays(1)

        val sb = StringBuilder(s)
        spans.sortedByDescending { it.first }.forEach { sb.replace(it.first, it.last + 1, " ") }
        val title = sb.toString().replace(Regex("\\s+"), " ").trim().replace(Regex("\\s+(?:on|at|by|ko)$", RegexOption.IGNORE_CASE), "")
        return Parsed(title, due, time, rep, p, project, labels, spans.sortedBy { it.first })
    }

    /** "every day at 17:00" without the time. */
    fun base(rep: String) = rep.lowercase().replace("every!", "every").replace(Regex("\\s+at\\s+.*$"), "").replace(Regex("\\s+(?:starting|from|until|ending)\\s+.*$"), "").trim()

    /** " ending 5 jan 2027" of a repeat, or nothing. It must go back to Todoist whenever the repeat does. */
    fun tail(rep: String) = Regex("\\s(?:ending|until)\\s+(.+?)(?=\\s+at\\s|$)", RegexOption.IGNORE_CASE).find(rep)?.let { " ending " + it.groupValues[1].trim() } ?: ""
    /** The last day of a repeat. */
    fun end(rep: String): LocalDate? { val x = tail(rep).removePrefix(" ending ").ifEmpty { return null }; val m = Regex("(\\d{1,2}) ([a-z]{3})[a-z]* (\\d{4})", RegexOption.IGNORE_CASE).find(x); return runCatching { if (m != null) LocalDate.of(m.groupValues[3].toInt(), "janfebmaraprmayjunjulaugsepoctnovdec".indexOf(m.groupValues[2].lowercase()) / 3 + 1, m.groupValues[1].toInt()) else LocalDate.parse(x) }.getOrNull() }
    /** Ticking this one ends the repeat. */
    fun last(rep: String, due: LocalDate, today: LocalDate): Boolean { val e = end(rep) ?: return false; return (after(rep, due, today) ?: return false) > e }

    private fun step(rep: String, d: LocalDate, anchor: Int): LocalDate? {
        val b = base(rep)
        fun monthly(n: Long) = d.plusMonths(n).let { it.withDayOfMonth(minOf(anchor, it.lengthOfMonth())) }
        when (b) {
            "every day", "daily", "everyday" -> return d.plusDays(1)
            "every other day" -> return d.plusDays(2)
            "every weekday", "every workday" -> { var x = d.plusDays(1); while (x.dayOfWeek.value > 5) x = x.plusDays(1); return x }
            "every weekend" -> { var x = d.plusDays(1); while (x.dayOfWeek.value < 6) x = x.plusDays(1); return x }
            "every week", "weekly" -> return d.plusWeeks(1)
            "every other week" -> return d.plusWeeks(2)
            "every month", "monthly" -> return monthly(1)
            "every year", "yearly" -> return d.plusYears(1)
        }
        Regex("every (\\d+) (day|week|month|year)s?").matchEntire(b)?.let { m ->
            val n = m.groupValues[1].toLong().coerceAtLeast(1)
            return when (m.groupValues[2]) { "day" -> d.plusDays(n); "week" -> d.plusWeeks(n); "month" -> monthly(n); else -> d.plusYears(n) }
        }
        Regex("every (\\d{1,2})(?:st|nd|rd|th)?").matchEntire(b)?.let { m ->
            val n = m.groupValues[1].toInt(); if (n !in 1..31) return null
            var x = d.plusDays(1); while (x.dayOfMonth != minOf(n, x.lengthOfMonth())) x = x.plusDays(1); return x
        }
        Regex("every ((?:$DAY)(?:\\s*(?:,|and)\\s*(?:$DAY))*)").matchEntire(b)?.let { m ->
            val set = Regex(DAY).findAll(m.groupValues[1]).map { dayIndex(it.value) + 1 }.toSet()
            var x = d.plusDays(1); while (x.dayOfWeek.value !in set) x = x.plusDays(1); return x
        }
        return null
    }

    fun knows(rep: String) = step(rep, LocalDate.of(2027, 1, 1), 1) != null
    private fun first(rep: String, now: LocalDate, late: Boolean): LocalDate {
        val b = base(rep)
        if (b.startsWith("every ") && (b == "every weekday" || Regex(DAY).containsMatchIn(b) && !b.endsWith("day") || days.any { it in b })) {
            val d = step(rep, now.minusDays(1), 1) ?: now
            return if (late && d == now) step(rep, now, 1) ?: now else d
        }
        return if (late) now.plusDays(1) else now
    }

    /** The next time after [due] that is later than [today]. Null when the pattern isn't one the phone can work out. */
    fun next(rep: String, due: LocalDate, today: LocalDate): LocalDate? {
        var d = step(rep, due, due.dayOfMonth) ?: return null
        var guard = 0
        while (d <= today && guard++ < 4000) d = step(rep, d, due.dayOfMonth) ?: return null
        return d
    }

    /** Where a repeated task stands after a tick: one of an earlier day leaves today's still to do, today's own goes to the next day. */
    fun after(rep: String, due: LocalDate, today: LocalDate) = next(rep, due, if (due < today) today.minusDays(1) else today)

    /** Every date a task falls on between two days, for the calendar. */
    fun dates(t: Task, from: LocalDate, to: LocalDate): List<LocalDate> {
        var d = t.date ?: return emptyList()
        val out = ArrayList<LocalDate>()
        if (d in from..to) out += d
        val rep = t.rep ?: return out
        if (t.done) return out
        val anchor = d.dayOfMonth
        if (d < from && ChronoUnit.DAYS.between(d, from) > 3700) return out
        while (true) { d = step(rep, d, anchor) ?: break; if (d > to) break; if (d >= from) out += d }
        return out
    }
}
