@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.saveable.rememberSaveable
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

import androidx.activity.compose.BackHandler

/** The whole year on one page: eight areas around the year, up to eight small things in each. One record a year. */
object Master { const val KIND = "yearplan"
    class Area(val name: String, val icon: String, val color: Long, val ask: String, val ur: String, val ideas: List<String>)
    val Areas = listOf(
        Area("Habits", "repeat", 0xFF22A565, "Which small habit would change my days?", "Kaunsi choti aadat meri zindagi behtar karegi?", listOf("Fajr on time", "20 minutes walk", "Sleep by 11", "10 pages a day", "Water before tea")),
        Area("Goals", "target", 0xFFE5352B, "What do I want to have finished by December?", "December tak kya poora ho jana chahiye?", listOf("A new job", "Get married", "Launch my app", "Umrah")),
        Area("Skills", "graduation-cap", 0xFF3569F0, "What do I want to be able to do?", "Main kya seekhna chahta hoon?", listOf("Power BI", "Better English", "Driving", "Speaking in meetings")),
        Area("Less of", "minus", 0xFF6A6A70, "What eats my time and gives nothing back?", "Kya cheez waqt khati hai aur kuch nahi deti?", listOf("Reels at night", "Eating out", "Saying yes to everything", "Worry")),
        Area("Try new", "mountain", 0xFFF08A00, "What do I want to see and try?", "Kya dekhna aur karna hai?", listOf("A trip to Hunza", "A week without the phone", "Something new each month")),
        Area("Money", "wallet", 0xFF12A5A0, "Which amount would make me calm?", "Kitna paisa ho to sukoon mile?", listOf("Three months of expenses", "No loans", "365-day saving", "A second income")),
        Area("Family", "users", 0xFFD9578B, "Who gets more of my time?", "Kis ko zyada waqt dena hai?", listOf("Dinner without phones", "Visit my parents weekly", "One day out a month")),
        Area("Proud of", "star", 0xFF8E6BFF, "What do I want to be proud of on 31 December?", "31 December ko kis baat par fakhar ho?", listOf("I kept my word", "I stayed calm", "I helped someone")))
    const val MOST = 8
    fun of(y: Int, l: List<Item>) = l.firstOrNull { it.kind == KIND && it.s("year") == "$y" }
    fun list(i: Item?, a: Int) = i?.l("a$a").orEmpty()
    fun done(i: Item?, a: Int) = i?.l("d$a").orEmpty().filter { it in list(i, a) }
    private fun clean(s: String) = s.replace("|", " ").replace("\n", " ").trim().take(60)
    fun add(i: Item, a: Int, s: String): Item { val x = clean(s); val l = list(i, a); return if (x.isEmpty() || x in l || l.size >= MOST) i else i.put("a$a", (l + x).joinToString("|")) }
    fun drop(i: Item, a: Int, s: String) = i.put("a$a", (list(i, a) - s).joinToString("|")).put("d$a", (i.l("d$a") - s).joinToString("|"))
    fun flip(i: Item, a: Int, s: String): Item { val d = i.l("d$a"); return i.put("d$a", (if (s in d) d - s else d + s).joinToString("|")) }
    fun count(i: Item?) = Areas.indices.sumOf { list(i, it).size }
    fun ready(i: Item?) = Areas.indices.sumOf { done(i, it).size }
    fun change(y: Int, f: (Item) -> Item) { val i = of(y, Store.db.more.items) ?: Item(Store.id(), KIND, mapOf("year" to "$y"), at = System.currentTimeMillis()); Items.save(f(i)) }
}

@Composable fun MasterPage(nav: Nav, pad: PaddingValues) { val now = LocalDate.now(); var y by rememberSaveable { mutableIntStateOf(Aims.year(now)) }; val i = Master.of(y, Store.db.more.items); var open by remember { mutableIntStateOf(-1) }; val c = LocalContext.current; val sc = rememberCoroutineScope(); val all = Master.count(i)
    if (open >= 0) MasterArea(y, open, nav) { open = -1 }
    fun pdf() { sc.launch { val f = withContext(Dispatchers.IO) { MasterPdf.make(c, y, i) }; if (f == null) Store.toast = Store.Toast("The PDF could not be made") else runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, Att.uri(c, f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Send the PDF")) } } }
    Shell("My year on one page", if (all == 0) "Eight areas, a few words in each" else "${Master.ready(i)} of ${plural(all, "thing")} done", nav, pad, { if (all > 0) IcoBtn("send", "Send as PDF", pal.onWall) { pdf() } }) {
        item("grid") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { listOf(0, 1, 2, 3, -1, 4, 5, 6, 7).chunked(3).forEach { r -> Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { r.forEach { a -> val m = Modifier.weight(1f).fillMaxHeight().heightIn(min = 158.dp).clip(RoundedCornerShape(18.dp))
            if (a < 0) Column(m.background(Color(0xFF17181B)).padding(10.dp), Arrangement.Center, Alignment.CenterHorizontally) { Digits("$y", 30.sp, Gold); Spacer(Modifier.height(10.dp)); GoldBar(if (all == 0) 0f else Master.ready(i) / all.toFloat(), 6.dp, Color.White.copy(alpha = .16f)); Txt(if (all == 0) "Tap an area" else "${Master.ready(i)} of $all", 14.sp, c = Color.White.copy(alpha = .8f), m = Modifier.padding(top = 8.dp)) }
            else { val x = Master.Areas[a]; val l = Master.list(i, a); val d = Master.done(i, a); Column(m.background(pal.card).clickable { open = a }.semantics { contentDescription = "${x.name}, ${l.size} written" }.padding(10.dp)) { Jewel(x.icon, Color(x.color), 34.dp); Txt(x.name, 15.sp, FontWeight.SemiBold, m = Modifier.padding(top = 7.dp), max = 1)
                if (l.isEmpty()) Txt(x.ask, 13.sp, c = pal.mut, m = Modifier.padding(top = 2.dp), lh = 17.sp) else { l.take(3).forEach { s -> Txt(s, 13.sp, c = if (s in d) pal.mut else pal.ink, m = Modifier.padding(top = 3.dp), max = 1) }; if (l.size > 3) Txt("${l.size - 3} more", 13.sp, c = pal.mut, m = Modifier.padding(top = 3.dp)) } } } } } } } }
        item("say") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("A wish fades by February. A small thing with a day stays.", 16.sp, FontWeight.Medium, lh = 22.sp); Txt("Choose two or three things now and turn them into a goal, with one step at a time in My Day.", 15.sp, c = pal.mut, m = Modifier.padding(top = 3.dp), lh = 21.sp) } } }
        item("more") { Card { if (all > 0) Line2("Print it or send it", "One A4 page for the wall", icon = "file-text") { pdf() }; Line2("365-day saving", "A little more each day, for the Money area", icon = "coins") { nav.go("saving") }; val o = if (y == now.year) now.year + 1 else now.year; Line2("Show $o", if (Master.count(Master.of(o, Store.db.more.items)) > 0) "Written" else "Still empty", icon = "calendar") { y = o } } } } }

@Composable private fun MasterArea(y: Int, a: Int, nav: Nav, close: () -> Unit) { val x = Master.Areas[a]; val i = Master.of(y, Store.db.more.items); val l = Master.list(i, a); val d = Master.done(i, a); var t by remember { mutableStateOf("") }; var act by remember { mutableStateOf<String?>(null) }; val side = Modifier.padding(horizontal = 20.dp)
    act?.let { s -> Sheet(s, { act = null }) { Option("Make it a goal", false, "target", sub = "The app makes the steps and puts them in My Day") { val now = LocalDate.now(); val p = Coach.match(s) ?: Coach.Any; val end = LocalDate.of(y, 12, 31); val g = Coach.start(s, p, if (end > now) end else now.plusMonths(3), now, true); Items.save(g); Coach.run(); act = null; close(); nav.go("aim", g.id) }; Option("Make it a habit", false, "repeat", sub = "Every day, with a tick") { act = null; close(); nav.go("habits") }; Option("Remove", false, "trash-2", Prio[0]) { Master.change(y) { Master.drop(it, a, s) }; act = null }; Spacer(Modifier.height(14.dp)) }; return }
    Sheet(x.name, close) { Txt(x.ask, 17.sp, FontWeight.Medium, m = side, lh = 23.sp); Txt(x.ur, 15.sp, c = pal.mut, m = side.padding(top = 2.dp, bottom = 8.dp), lh = 21.sp)
        l.forEach { s -> key(s) { Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { Tick(s in d, Color(x.color), (if (s in d) "Not done, " else "Done, ") + s, 26.dp) { Master.change(y) { Master.flip(it, a, s) } }; Txt(s, 17.sp, c = if (s in d) pal.mut else pal.ink, m = Modifier.weight(1f).padding(start = 4.dp), lh = 22.sp); IcoBtn("ellipsis", "More for $s", pal.mut) { act = s } } } }
        fun put(s: String) { Master.change(y) { Master.add(it, a, s) }; t = "" }
        if (l.size < Master.MOST) { Row(side.padding(top = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Field(t, { t = it }, "Write one, in a few words", Modifier.weight(1f)); Btn("Add", Modifier.width(100.dp), t.isNotBlank()) { put(t) } }
            val f = x.ideas.filter { it !in l }; if (f.isNotEmpty()) { Txt("Ideas", 14.sp, c = pal.mut, m = side.padding(top = 14.dp, bottom = 6.dp)); FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { f.forEach { s -> Chip(s, icon = "plus") { put(s) } } } } } else Txt("Eight are enough. Remove one to add another.", 14.sp, c = pal.mut, m = side.padding(top = 6.dp))
        Btn("Done", Modifier.fillMaxWidth().padding(20.dp)) { if (t.isNotBlank()) put(t); close() } } }

/** A4 across: nine squares of nine, the area in the middle of its own square. */
object MasterPdf { fun make(c: Context, y: Int, i: Item?): java.io.File? = runCatching { val d = android.graphics.pdf.PdfDocument(); val pg = d.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(842, 595, 1).create()); val v = pg.canvas; val fr = c.resources.getFont(R.font.geist_regular); val fb = c.resources.getFont(R.font.geist_semibold); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val w = 86f; val h = 57f; val x0 = 29f; val y0 = 47f; val gap = 5f
        fun put(s: String, r: Int, k: Int, size: Float, bold: Boolean, col: Int, wide: Float = w, x: Float = x0 + k * w + (k / 3) * gap, top: Float = y0 + r * h + (r / 3) * gap, high: Float = h) { val tp = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = if (bold) fb else fr; textSize = size; color = col }; val l = android.text.StaticLayout.Builder.obtain(s, 0, s.length, tp, (wide - 8).toInt()).setAlignment(android.text.Layout.Alignment.ALIGN_CENTER).setMaxLines(4).setEllipsize(android.text.TextUtils.TruncateAt.END).build(); v.save(); v.translate(x + 4, top + (high - l.height) / 2); l.draw(v); v.restore() }
        val ink = 0xFF141416.toInt(); put("My year $y on one page", 0, 0, 18f, true, ink, 784f, 29f, 10f, 32f)
        val at = listOf(0, 1, 2, 3, 5, 6, 7, 8); val ring = listOf(0, 1, 2, 3, 5, 6, 7, 8)
        Master.Areas.forEachIndexed { a, z -> val br = at[a] / 3; val bk = at[a] % 3; val l = Master.list(i, a); val dn = Master.done(i, a); val col = z.color.toInt()
            (0..8).forEach { n -> val r = br * 3 + n / 3; val k = bk * 3 + n % 3; val x = x0 + k * w + bk * gap; val t = y0 + r * h + br * gap; p.color = if (n == 4) col else (col and 0xFFFFFF) or 0x16000000; v.drawRoundRect(x + 1.5f, t + 1.5f, x + w - 1.5f, t + h - 1.5f, 6f, 6f, p); if (n == 4) put(z.name, r, k, 12f, true, android.graphics.Color.WHITE) else l.getOrNull(ring.indexOf(n))?.let { put(if (it in dn) "✓ $it" else it, r, k, 9f, false, ink) } } }
        p.color = 0xFF17181B.toInt(); val x = x0 + 3 * w + gap; val t = y0 + 3 * h + gap; v.drawRoundRect(x + 1.5f, t + 1.5f, x + 3 * w - 1.5f, t + 3 * h - 1.5f, 10f, 10f, p); put("$y", 0, 0, 44f, true, 0xFFF0B84B.toInt(), 3 * w, x, t, 3 * h)
        d.finishPage(pg); val o = java.io.File(java.io.File(c.cacheDir, "share").apply { mkdirs() }, "My year $y.pdf"); o.outputStream().use { d.writeTo(it) }; d.close(); o }.onFailure { android.util.Log.w("Master", it) }.getOrNull() }

/** Saving by the number of the day: day 1 one step, day 2 two steps, and so on to day 365. */
object Saving { const val KIND = "jar"; const val DAYS = 365; val Steps = listOf(1, 2, 5, 10, 20, 50)
    val Ways = listOf("Up" to "Small at first, more each day", "Down" to "Most at first, less each day", "Same" to "The same amount each day")
    fun of(l: List<Item>) = l.filter { it.kind == KIND }.maxByOrNull { it.at }
    fun part(way: String, n: Int) = when (way) { "Down" -> DAYS + 1 - n; "Same" -> (DAYS + 1) / 2; else -> n }
    fun amount(i: Item, n: Int) = i.n("step") * part(i.s("way"), n)
    fun total(step: Double, way: String) = step * (1..DAYS).sumOf { part(way, it) }
    fun ok(i: Item): Set<Int> = i.l("ok").mapNotNull { it.toIntOrNull() }.filter { it in 1..DAYS }.toSet()
    fun saved(i: Item) = ok(i).sumOf { amount(i, it) }
    /** The number of today, 0 before the start. */
    fun day(i: Item, now: LocalDate): Int { val a = i.d("from") ?: now; return (ChronoUnit.DAYS.between(a, now).toInt() + 1).coerceIn(0, DAYS) }
    fun open(i: Item, now: LocalDate): List<Int> { val d = ok(i); return (1..day(i, now)).filter { it !in d } }
    fun set(i: Item, days: Set<Int>) = i.put("ok", days.sorted().joinToString("|"))
}

@Composable fun JarPage(nav: Nav, pad: PaddingValues) { val i = Saving.of(Store.db.more.items); if (i == null) JarNew(nav, pad) else JarOne(i, nav, pad) }
@Composable private fun JarNew(nav: Nav, pad: PaddingValues) { val now = LocalDate.now(); var step by remember { mutableIntStateOf(10) }; var way by remember { mutableStateOf("Up") }; val first = LocalDate.of(Aims.year(now), 1, 1); var from by remember { mutableStateOf(if (first > now) first else now) }; var pick by remember { mutableStateOf(false) }; if (pick) PickDate(from, { pick = false }) { if (it != null) from = it }
    val t = Item("", Saving.KIND, mapOf("step" to "$step", "way" to way, "from" to from.toString())); val side = Modifier.padding(horizontal = 16.dp)
    Shell("365-day saving", "A little each day, a lot by the end", nav, pad) {
        item("sum") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(20.dp)) { val w = Color.White.copy(alpha = .75f); Txt("After 365 days you have", 15.sp, c = w); Digits(money(Saving.total(step.toDouble(), way)), 36.sp, Gold); Txt("First day ${money(Saving.amount(t, 1))}, last day ${money(Saving.amount(t, Saving.DAYS))}", 15.sp, c = w, m = Modifier.padding(top = 6.dp), lh = 21.sp); Txt("The hardest 30 days need ${money((if (way == "Down") 1..30 else 336..365).sumOf { Saving.amount(t, it) })}. Choose what you can keep.", 15.sp, c = w, m = Modifier.padding(top = 4.dp), lh = 21.sp) } }
        item("set") { Card { Txt("Step in rupees", 16.sp, FontWeight.SemiBold, m = side.padding(top = 4.dp, bottom = 8.dp)); FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Saving.Steps.forEach { n -> Chip("Rs $n", step == n) { step = n } } }; Txt("Roz kitna barhana hai. Rs 10 par: 10, 20, 30...", 14.sp, c = pal.mut, m = side.padding(top = 6.dp, bottom = 8.dp)) } }
        item("way") { Card { Saving.Ways.forEach { (n, s) -> Option(n, way == n, when (n) { "Up" -> "trending-up"; "Down" -> "chevron-down"; else -> "repeat" }, sub = s) { way = n } } } }
        item("go") { Card { Line2("Begins", fmt(from, "EEEE d MMMM yyyy"), icon = "calendar") { pick = true }; Btn("Begin", Modifier.fillMaxWidth().padding(16.dp)) { Items.save(t.copy(id = Store.id(), at = System.currentTimeMillis())) } } } } }
@Composable private fun JarOne(i: Item, nav: Nav, pad: PaddingValues) { val now = LocalDate.now(); val n = Saving.day(i, now); val ok = Saving.ok(i); val open = Saving.open(i, now); val from = i.d("from") ?: now; val sum = Saving.total(i.n("step"), i.s("way")); val have = Saving.saved(i); val before = now < from
    fun tick(l: List<Int>) { val old = i; Items.change(i.id) { Saving.set(it, Saving.ok(it) + l) }; Store.toast = Store.Toast("${money(l.sumOf { Saving.amount(i, it) })} put aside") { Items.change(old.id) { Saving.set(it, Saving.ok(it) - l.toSet()) } } }
    Shell("365-day saving", if (before) "Begins ${dayIn(from)}" else "Day $n of ${Saving.DAYS}", nav, pad, { IcoBtn("trash-2", "Delete this saving", pal.onWall) { Items.delete(i) } }) {
        item("sum") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(20.dp)) { val w = Color.White.copy(alpha = .75f); Txt("Saved so far", 15.sp, c = w); Digits(money(have), 36.sp, Gold); GoldBar((have / sum).toFloat(), 8.dp, Color.White.copy(alpha = .16f), Modifier.padding(top = 10.dp)); Txt("of ${money(sum)}. ${plural(ok.size, "day")} done", 15.sp, c = w, m = Modifier.padding(top = 8.dp)) } }
        item("now") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { if (before) { Txt("Your first day is ${fmt(from, "d MMMM")}", 18.sp, FontWeight.SemiBold); Txt("Then you put ${money(Saving.amount(i, 1))} aside.", 15.sp, c = pal.mut) } else if (open.isEmpty()) { Txt("Today is done", 18.sp, FontWeight.SemiBold); Txt(if (n < Saving.DAYS) "Tomorrow ${money(Saving.amount(i, n + 1))}" else "Mubarak, the whole year is saved.", 15.sp, c = pal.mut) } else { val last = open.last(); Txt(if (last == n) "Today, day $n" else "Day $last", 15.sp, c = pal.mut); Txt("Put ${money(Saving.amount(i, last))} aside", 22.sp, FontWeight.SemiBold); Btn("It is in the jar", Modifier.fillMaxWidth().padding(top = 12.dp)) { tick(listOf(last)) }; if (open.size > 1) Btn2("All ${open.size} open days, ${money(open.sumOf { Saving.amount(i, it) })}", Modifier.fillMaxWidth().padding(top = 8.dp)) { tick(open) } } } } }
        item("dots") { val on = pal.ac; val off = pal.mut.copy(alpha = .28f); val miss = Prio[0].copy(alpha = .45f); Card { Txt("Each dot is a day", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); Canvas(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().aspectRatio(25f / 15f).semantics { contentDescription = "${ok.size} of ${Saving.DAYS} days done" }) { val s = size.width / 25; (1..Saving.DAYS).forEach { k -> val x = (k - 1) % 25; val y = (k - 1) / 25; drawRoundRect(if (k in ok) on else if (k < n) miss else off, Offset(x * s + s * .12f, y * s + s * .12f), androidx.compose.ui.geometry.Size(s * .76f, s * .76f), androidx.compose.ui.geometry.CornerRadius(s * .22f)) } } } }
        item("rem") { Card { Line2("Remind me every evening", "Makes a daily task at 9 pm", icon = "bell") { nav.add(LocalDate.now(), LocalTime.of(21, 0), text = "Put today's saving aside daily") } } }
        item("say") { Card { Txt("The app only counts. Keep the money itself in a box or a separate account.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), lh = 20.sp) } } } }
