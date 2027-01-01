@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

import java.time.YearMonth

/** [done] holds prayers as "2026-12-28 Fajr", [owed] how many of each are still to be made up. */
data class Namaz(val on: Boolean = false, val lat: Double = 33.6, val lng: Double = 73.06, val city: String = "Rawalpindi", val hanafi: Boolean = true, val done: List<String> = emptyList(), val owed: Map<String, Int> = emptyMap())
object Prayer { val Cities = listOf(Triple("Rawalpindi", 33.6, 73.06), Triple("Islamabad", 33.69, 73.06), Triple("Lahore", 31.55, 74.34), Triple("Karachi", 24.86, 67.01), Triple("Peshawar", 34.01, 71.58), Triple("Faisalabad", 31.42, 73.08), Triple("Multan", 30.2, 71.47), Triple("Quetta", 30.18, 67.0))
    val five = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    /** The times of a day by the sun, with the angles of the University of Islamic Sciences, Karachi: 18 degrees for Fajr and for Isha. */
    fun times(d: LocalDate, n: Namaz, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): List<Pair<String, LocalTime>> { val tz = d.atTime(12, 0).atZone(zone).offset.totalSeconds / 3600.0; val jd = d.toEpochDay() + 2440587.5 - n.lng / 360
        fun sin(x: Double) = Math.sin(Math.toRadians(x))
        fun cos(x: Double) = Math.cos(Math.toRadians(x))
        fun sun(t: Double): Pair<Double, Double> { val g0 = jd + t - 2451545.0; val g = (357.529 + 0.98560028 * g0) % 360; val q = (280.459 + 0.98564736 * g0) % 360; val l = q + 1.915 * sin(g) + 0.020 * sin(2 * g); val e = 23.439 - 0.00000036 * g0; val ra = Math.toDegrees(Math.atan2(cos(e) * sin(l), cos(l))) / 15; val eq = q / 15 - ((ra % 24 + 24) % 24); return Math.toDegrees(Math.asin(sin(e) * sin(l))) to (eq + 36) % 24 - 12 }
        fun mid(t: Double) = 12 - sun(t).second
        fun at(angle: Double, t: Double, before: Boolean): Double { val dec = sun(t).first; val h = Math.toDegrees(Math.acos(((-sin(angle) - sin(dec) * sin(n.lat)) / (cos(dec) * cos(n.lat))).coerceIn(-1.0, 1.0))) / 15; return mid(t) + if (before) -h else h }
        fun asr(t: Double): Double { val dec = sun(t).first; val a = Math.toDegrees(Math.atan(1 / ((if (n.hanafi) 2 else 1) + Math.tan(Math.toRadians(Math.abs(n.lat - dec)))))); return at(-a, t, false) }
        val fix = tz - n.lng / 15; val raw = listOf("Fajr" to at(18.0, 5 / 24.0, true), "Sunrise" to at(.833, 6 / 24.0, true), "Dhuhr" to mid(.5), "Asr" to asr(13 / 24.0), "Maghrib" to at(.833, 18 / 24.0, false), "Isha" to at(18.0, 18 / 24.0, false))
        return raw.map { (k, h) -> val s = Math.round((h + fix) * 60).toInt().let { (it % 1440 + 1440) % 1440 }; k to LocalTime.of(s / 60, s % 60) } }
    /** The next prayer and its moment. */
    fun next(n: Namaz, now: LocalDateTime): Pair<String, LocalDateTime> = (0L..1L).firstNotNullOf { x -> val d = now.toLocalDate().plusDays(x); times(d, n).firstOrNull { (k, t) -> k != "Sunrise" && d.atTime(t) > now }?.let { (k, t) -> k to d.atTime(t) } }
    fun calls(n: Namaz, now: LocalDateTime): List<Pair<LocalDateTime, String>> = if (!n.on) emptyList() else (0L..1L).flatMap { x -> val d = now.toLocalDate().plusDays(x); times(d, n).filter { it.first != "Sunrise" }.map { (k, t) -> d.atTime(t) to k } }.filter { it.first > now && "${it.first.toLocalDate()} ${it.second}" !in n.done }
    fun set(f: (Namaz) -> Namaz) = more { it.copy(namaz = f(it.namaz)) }
    fun tick(k: String) = set { n -> n.copy(done = if (k in n.done) n.done - k else (n.done + k).takeLast(2000)) }
    fun streak(n: Namaz, now: LocalDate): Int { val full = n.done.groupBy { it.take(10) }.filter { it.value.size >= 5 }.keys; return Memos.streak(now, full) } }

@Composable fun NamazPage(nav: Nav, pad: PaddingValues) { val n = Store.db.more.namaz; var now by remember { mutableStateOf(LocalDateTime.now()) }; LaunchedEffect(Unit) { while (true) { delay(1000); now = LocalDateTime.now() } }; val d = now.toLocalDate(); val t = remember(d, n.lat, n.lng, n.hanafi) { Prayer.times(d, n) }; val nx = Prayer.next(n, now); val st = Prayer.streak(n, d); var city by remember { mutableStateOf(false) }
    val here = rememberPlace { a, b -> Prayer.set { it.copy(lat = a.toDouble(), lng = b.toDouble(), city = "Your place") }; city = false }
    if (city) Sheet("Where are you?", { city = false }) { Option("Use my location", n.city == "Your place", "map-pin") { here() }; Prayer.Cities.forEach { (c, a, b) -> Option(c, n.city == c) { Prayer.set { it.copy(city = c, lat = a, lng = b) }; city = false } } }
    Shell("Namaz", "${n.city}, ${fmt(d, "EEEE d MMMM")}", nav, pad, { IcoBtn("map-pin", "Change the city", pal.onWall) { city = true } }) {
        item("next") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Next at ${clockText(nx.second.toLocalTime())}", 15.sp, c = Color.White.copy(alpha = .75f)); Txt(nx.first, 26.sp, FontWeight.SemiBold, Color.White) }; Digits(span(ChronoUnit.MILLIS.between(now, nx.second)), 29.sp, Gold, say = "in ${lenText(ChronoUnit.MINUTES.between(now, nx.second).toInt())}") } } }
        item("five") { Card { t.forEach { (k, at) -> val key = "$d $k"; val sun = k == "Sunrise"; val on = key in n.done; val past = at <= now.toLocalTime(); Row(Modifier.fillMaxWidth().then(if (sun || !past) Modifier else Modifier.clickable { Prayer.tick(key) }).heightIn(min = 52.dp).padding(start = 6.dp, end = 18.dp), verticalAlignment = Alignment.CenterVertically) { if (sun || !past) Box(Modifier.size(48.dp), Alignment.Center) { Ico(if (sun) "sun" else "clock", 20.dp, pal.mut) } else Tick(on, pal.ac, (if (on) "Not prayed, " else "Prayed, ") + k, 26.dp) { Prayer.tick(key) }; Txt(k, 17.sp, if (k == nx.first) FontWeight.SemiBold else FontWeight.Normal, if (sun) pal.mut else pal.ink, Modifier.weight(1f).padding(start = 4.dp)); Txt(clockText(at), 17.sp, if (k == nx.first) FontWeight.SemiBold else FontWeight.Normal, if (k == nx.first) pal.ac else if (sun) pal.mut else pal.ink) } } } }
        if (st > 0) item("st") { Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 7.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico("flame", 21.dp, Color(0xFFF08A00)); Txt("All five for ${plural(st, "day")} in a row", 16.sp, FontWeight.Medium) } } }
        item("dua") { Card { val l = Items.of("dua"); Line2("Dua list", if (l.isEmpty()) "Names and wishes to pray for" else "${l.count { it.s("ok").isEmpty() }} open, ${l.count { it.s("ok").isNotEmpty() }} accepted", icon = "sparkles") { nav.go("duas") } } }
        item("set") { Card { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Remind me at each time", 16.sp, m = Modifier.weight(1f)); Onoff(n.on) { v -> Prayer.set { it.copy(on = v) } } }; Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Asr by the Hanafi school", 16.sp, m = Modifier.weight(1f)); Onoff(n.hanafi) { v -> Prayer.set { it.copy(hanafi = v) } } } } }
        item("qh") { Head("Qaza to make up", n.owed.values.sum().takeIf { it > 0 }) }; item("q") { Card { Prayer.five.forEach { k -> val x = n.owed[k] ?: 0; Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(k, 16.sp, m = Modifier.weight(1f)); IcoBtn("minus", "One $k made up", if (x > 0) pal.ac else pal.line) { if (x > 0) Prayer.set { it.copy(owed = it.owed + (k to x - 1)) } }; Digits("$x", 18.sp, pal.ink); IcoBtn("plus", "One more $k to make up", pal.ink) { Prayer.set { it.copy(owed = it.owed + (k to x + 1)) } } } } } }
        item("src") { Card { Txt("Worked out on this phone by the method of the University of Islamic Sciences, Karachi. Your masjid's times may differ by a few minutes.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) } } } }
