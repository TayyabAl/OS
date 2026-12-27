package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** The next task with a time, within a day. */
class Upcoming(val task: Task, val at: Long) {
    /** How far the wait has come. The last hour fills the whole bar, so it is felt. */
    fun part(now: Long): Float { val left = (at - now).coerceAtLeast(0); return if (left <= HOUR) 1f - left / HOUR.toFloat() * .85f else .15f * (1f - ((left - HOUR) / (23f * HOUR)).coerceIn(0f, 1f)) }
    companion object { const val HOUR = 3_600_000L }
}
fun upcoming(db: Db = Store.db, now: Long = System.currentTimeMillis()): Upcoming? { val z = ZoneId.systemDefault(); val d = LocalDate.now()
    return db.todo.asSequence().filter { !it.done && !it.hist && it.time != null && it.due != null }.mapNotNull { t -> val c = t.clock ?: return@mapNotNull null
        val at = (Parse.dates(t, d, d.plusDays(1)).ifEmpty { return@mapNotNull null }).map { it.atTime(c).atZone(z).toInstant().toEpochMilli() }.firstOrNull { it > now } ?: return@mapNotNull null; Upcoming(t, at) }.filter { it.at - now < 24 * Upcoming.HOUR }.minByOrNull { it.at } }

/** The clock, once a second, only while the screen is on. */
@Composable fun rememberNow(): Long { var n by remember { mutableLongStateOf(System.currentTimeMillis()) }; LaunchedEffect(Unit) { while (true) { delay(1000 - System.currentTimeMillis() % 1000); n = System.currentTimeMillis() } }; return n }
fun spoken(ms: Long): String { val m = (ms / 60000).toInt(); return if (m < 1) "less than a minute" else if (m < 60) plural(m, "minute") else plural(m / 60, "hour") + if (m % 60 == 0) "" else " " + plural(m % 60, "minute") }
fun span(ms: Long): String { val s = (ms + 500).coerceAtLeast(0) / 1000; return if (s >= 3600) "%d:%02d:%02d".format(java.util.Locale.ROOT, s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(java.util.Locale.ROOT, s / 60, s % 60) }

@Composable fun GoldBar(part: Float, h: Dp, back: Color, m: Modifier = Modifier) = Box(m.fillMaxWidth().height(h).background(back, RoundedCornerShape(h / 2))) { Box(Modifier.fillMaxWidth(part.coerceIn(.02f, 1f)).fillMaxHeight().background(Gold, RoundedCornerShape(h / 2))) }
/** Digits that keep their place while they run. A screen reader gets [say], which changes by the minute, not every second. */
@Composable fun Digits(s: String, size: androidx.compose.ui.unit.TextUnit, c: Color, m: Modifier = Modifier, w: FontWeight = FontWeight.SemiBold, say: String? = null) = androidx.compose.material3.Text(s, if (say == null) m else m.clearAndSetSemantics { contentDescription = say }, c, maxLines = 1, style = TextStyle(fontFamily = Geist, fontWeight = w, fontSize = size, lineHeight = size * 1.1f, fontFeatureSettings = "tnum"))

/** On My Day: what comes next and how long until then, to the second. */
@Composable fun NextCard(nav: Nav) { val now = rememberNow(); val u = remember(Store.db.tasks, now / 1000) { upcoming(now = now) } ?: return
    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xF2141416)).clickable { nav.go("task", u.task.id) }.padding(horizontal = 18.dp, vertical = 15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Txt("Next at ${clockText(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(u.at), ZoneId.systemDefault()).toLocalTime())}", 14.sp, c = Color(0xFFB9B9C0)); Txt(u.task.t, 18.sp, FontWeight.SemiBold, Color.White, max = 1) }
            Digits(span(u.at - now), 26.sp, Gold, Modifier.padding(start = 12.dp), say = "in " + spoken(u.at - now)) }
        GoldBar(u.part(now), 8.dp, Color(0xFF38383D), Modifier.padding(top = 13.dp)) } }

/** The same above the tabs, thin, wherever the user is. A running focus timer comes first. */
@Composable fun NextStrip(nav: Nav) { val now = rememberNow(); val f = Store.db.focus
    LaunchedEffect(now / 1000) { Focus.check() }
    if (f.phase.isNotEmpty() && f.end > 0) { val all = Focus.length(f) * 60000L; Strip(f.phase, f.end - now, "", 1f - (f.end - now) / all.toFloat()) { nav.tab("focus"); nav.focusTab = "Focus" }; return }
    val u = remember(Store.db.tasks, now / 1000) { upcoming(now = now) } ?: return
    Strip(u.task.t, u.at - now, "in ", u.part(now)) { nav.go("task", u.task.id) } }
@Composable private fun Strip(s: String, left: Long, pre: String, part: Float, on: () -> Unit) = Column(Modifier.fillMaxWidth().background(pal.bg).clickable(onClick = on)) { GoldBar(part, 4.dp, pal.line)
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Txt(s, 13.sp, FontWeight.Medium, m = Modifier.weight(1f), max = 1); Digits(pre + span(left), 13.sp, if (pal.dark) Gold else Color(0xFF8A6212), say = pre + spoken(left)) } }
