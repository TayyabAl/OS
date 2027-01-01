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

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures

/** One word for each day. A year of them is a story. */
object Words { const val KIND = "word"
    fun of(l: List<Item>, d: LocalDate) = l.firstOrNull { it.id == "word/$d" }?.s("w").orEmpty()
    /** The words of a year by month, in order. */
    fun year(l: List<Item>, y: Int): List<Pair<Int, List<Pair<Int, String>>>> = l.filter { it.kind == KIND }.mapNotNull { i -> i.d("date")?.takeIf { it.year == y }?.let { it to i.s("w") } }.sortedBy { it.first }.groupBy({ it.first.monthValue }, { it.first.dayOfMonth to it.second }).toList()
    fun keep(d: LocalDate, s: String) { val w = s.trim().split(Regex("\\s+")).take(2).joinToString(" ").take(24); if (w.isEmpty()) more { m -> m.copy(items = m.items.filter { it.id != "word/$d" }) } else Items.save(Item("word/$d", KIND, mapOf("w" to w, "date" to d.toString()), at = System.currentTimeMillis())) } }
@Composable fun WordsPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val l = Store.db.more.items; val now = LocalDate.now(); var day by remember { mutableStateOf(now) }; var y by remember { mutableIntStateOf(now.year) }; var t by remember(day) { mutableStateOf(Words.of(l, day)) }; val all = Words.year(l, y); val n = all.sumOf { it.second.size }; val saved = Words.of(l, day)
    Shell("One word a day", if (n == 0) "365 words, one story" else "${plural(n, "word")} in $y", nav, pad, { if (n > 0) IcoBtn("send", "Share my words", pal.onWall) { val s = all.joinToString("\n\n") { (m, w) -> fmt(LocalDate.of(y, m, 1), "MMMM") + "\n" + w.joinToString(", ") { it.second } }; runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "My $y in words\n\n$s"), "Share")) } } }) {
        item("day") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { IcoBtn("chevron-left", "The day before", Color.White) { day = day.minusDays(1) }; Txt(if (day == now) "Today in one word" else fmt(day, "EEEE d MMMM"), 16.sp, c = Color.White.copy(alpha = .8f), m = Modifier.weight(1f), center = true); if (day < now) IcoBtn("chevron-right", "The day after", Color.White) { day = day.plusDays(1) } else Spacer(Modifier.size(44.dp)) }
            if (saved.isNotEmpty()) Txt(saved, 40.sp, FontWeight.SemiBold, Gold, Modifier.fillMaxWidth().padding(vertical = 8.dp), center = true, lh = 48.sp)
            Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Box(Modifier.weight(1f).background(pal.card, RoundedCornerShape(14.dp))) { Field(t, { t = it.replace("\n", "") }, "Such as Shukr", Modifier.fillMaxWidth()) }; Btn("Keep", Modifier.width(92.dp), t.trim() != saved) { Words.keep(day, t) } } } }
        if (n == 0) item("how") { Card { Txt("Raat ko sirf ek lafz: aaj ka din kaisa tha? Saal ke aakhir mein yahan aap ki poori kahani hogi.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), lh = 21.sp) } }
        items(all, { it.first }) { (m, w) -> Card { Txt(fmt(LocalDate.of(y, m, 1), "MMMM"), 15.sp, FontWeight.Medium, pal.ac, Modifier.padding(start = 16.dp, top = 4.dp)); FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(6.dp)) { w.forEach { (d, s) -> Txt(s, (16 + s.length * 7 % 9).sp, if ((d + s.length) % 3 == 0) FontWeight.SemiBold else FontWeight.Medium, listOf(pal.ink, pal.ac, pal.mut)[(d + s.length) % 3], Modifier.clip(RoundedCornerShape(8.dp)).clickable { day = LocalDate.of(y, m, d) }) } } } }
        item("more") { Card { Line2("Ask me every night", "Makes a daily task at 9.30 pm", icon = "bell") { nav.add(now, LocalTime.of(21, 30), text = "My word of the day daily") }; if (l.any { it.kind == Words.KIND && it.d("date")?.year == y - 1 } || y < now.year) Line2(if (y < now.year) "Show ${now.year}" else "Show ${y - 1}", "Another year", icon = "calendar") { y = if (y < now.year) now.year else y - 1 } } } } }

/** An hour without the phone. Leaving for another app ends it; a dark screen does not. */
object Quiet { const val ID = "quiet"
    fun rec(m: Extra = Store.db.more) = m.items.firstOrNull { it.id == ID } ?: Item(ID, "quiet")
    fun end(i: Item) = i.s("end").toLongOrNull() ?: 0L
    fun total(i: Item) = i.log.sumOf { it.n }.toInt()
    fun start(c: Context, min: Int) { val now = System.currentTimeMillis(); Items.save(rec().put("start", "$now").put("end", "${now + min * 60_000L}")); Hush.on(c); Alarms.plan() }
    /** Ends the hour at [at]; what was done counts. */
    fun stop(c: Context, at: Long = System.currentTimeMillis()) { val i = rec(); val e = end(i); if (e == 0L) return; val m = ((minOf(at, e) - (i.s("start").toLongOrNull() ?: at)) / 60_000).toInt(); Items.save(i.put("end", "").put("start", "").let { if (m < 1) it else it.copy(log = (it.log + Entry(LocalDate.now().toString(), m.toDouble())).takeLast(800)) }); Hush.off(c) }
    fun check(c: Context) { val e = end(rec()); if (e in 1..System.currentTimeMillis()) stop(c, e) }
    fun away(c: Context) { val e = end(rec()); if (e > 0 && c.getSystemService(android.os.PowerManager::class.java).isInteractive) { val m = ((System.currentTimeMillis() - (rec().s("start").toLongOrNull() ?: 0)) / 60_000).toInt(); stop(c); Store.toast = Store.Toast(if (m < 1) "The quiet time was stopped" else "You left after $m min. They count") } } }
@Composable fun QuietPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val i = Quiet.rec(); val e = Quiet.end(i); var t by remember { mutableLongStateOf(System.currentTimeMillis()) }; LaunchedEffect(e) { while (true) { t = System.currentTimeMillis(); if (e in 1..t) Quiet.check(c); delay(1000) } }; var len by remember { mutableIntStateOf(60) }; val sum = Quiet.total(i); val week = i.log.filter { it.day > LocalDate.now().minusDays(7).toString() }.sumOf { it.n }.toInt()
    Shell("Quiet hour", if (e > 0) "Put the phone down" else "Time without the phone", nav, pad) {
        item("main") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) { val w = Color.White.copy(alpha = .75f); if (e > t) { Txt("Left", 15.sp, c = w); Digits(span(e - t), 54.sp, Gold); Txt("Turn the screen off and put it away. If you open another app, the time stops.", 15.sp, c = w, m = Modifier.padding(top = 8.dp), lh = 21.sp, center = true) } else { Txt("Hours you took back", 15.sp, c = w); Digits(lenText(sum), 40.sp, Gold); Txt(if (week > 0) "${lenText(week)} in the last seven days" else "Start with half an hour", 15.sp, c = w, m = Modifier.padding(top = 4.dp)) } } }
        item("go") { Card { if (e > t) Btn2("End it now", Modifier.fillMaxWidth().padding(16.dp)) { Quiet.stop(c) } else { Txt("How long?", 16.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { listOf(15, 30, 60, 90, 120).forEach { n -> Chip(lenText(n), len == n) { len = n } } }; Btn("Begin", Modifier.fillMaxWidth().padding(16.dp)) { Quiet.start(c, len) } } } }
        if (e <= t) item("h") { Card { if (!Hush.may(c)) Line2("Allow full silence", "Without it the phone only vibrates", icon = "bell") { Hush.ask(c) }; Line2("Every evening", "Makes a daily task at 8 pm", icon = "bell") { nav.add(LocalDate.now(), LocalTime.of(20, 0), text = "Quiet hour daily") } } } } }

/** Names and wishes to pray for. */
@Composable fun DuasPage(nav: Nav, pad: PaddingValues) { val l = Items.of("dua"); val open = l.filter { it.s("ok").isEmpty() }.sortedByDescending { it.at }; val ok = l.filter { it.s("ok").isNotEmpty() }.sortedByDescending { it.s("ok") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val new = { edit = Items.new("dua", "date" to LocalDate.now().toString()) }
    Shell("Dua list", if (l.isEmpty()) "So that nobody is forgotten" else "${open.size} open, ${ok.size} accepted", nav, pad, { IcoBtn("plus", "Add a dua", pal.onWall, on = new) }) {
        if (l.isEmpty()) first("Kis ke liye dua karni hai?", "Write the name or the wish once. After namaz open this page and go through it. When it is accepted, tick it and the day is kept.", "Add the first one", new)
        if (open.isNotEmpty()) item("o") { Card { open.forEach { i -> key(i.id) { Row(Modifier.fillMaxWidth().clickable { edit = i }.heightIn(min = 56.dp).padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) { Tick(false, pal.ac, "Accepted, " + i.s("name"), 26.dp) { Items.change(i.id) { it.put("ok", LocalDate.now().toString()) }; Store.toast = Store.Toast("Alhamdulillah") { Items.change(i.id) { it.put("ok", "") } } }; Column(Modifier.weight(1f).padding(start = 4.dp, top = 6.dp, bottom = 6.dp)) { Txt(i.s("name"), 17.sp, FontWeight.Medium); val s = i.s("note").ifEmpty { i.d("date")?.let { "Since ${fmt(it, "d MMMM")}" }.orEmpty() }; if (s.isNotEmpty()) Txt(s, 14.sp, c = pal.mut, max = 2, lh = 19.sp) } } } } } }
        if (ok.isNotEmpty()) { item("oh") { Head("Accepted", ok.size) }; item("ok") { Card { ok.forEach { i -> key(i.id) { Line2(i.s("name"), "On ${i.d("ok")?.let { fmt(it, "d MMMM yyyy") }}" + (i.d("date")?.let { a -> i.d("ok")?.let { b -> ", after ${plural(ChronoUnit.DAYS.between(a, b).toInt(), "day")}" } } ?: ""), icon = "sparkles") { edit = i } } } } } } } }

/** Every good thing is a bead. On a grey day the jar is opened. */
@Composable fun JoyPage(nav: Nav, pad: PaddingValues) { val l = Items.of("joy").sortedByDescending { it.s("date") + it.at }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var see by remember { mutableStateOf<Item?>(null) }; val new = { edit = Items.new("joy", "date" to LocalDate.now().toString()) }; val tint = listOf(0xFFE5B04B, 0xFFE85BB4, 0xFF3FB68B, 0xFF5B8DEF, 0xFFF08A00, 0xFF9B7BFF).map { Color(it) }
    see?.let { i -> Sheet("You were happy", { see = null }) { if (i.files.any(Att::isPicture)) Pic(i.files, "image", Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(230.dp), 900); Txt(i.s("text"), 23.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), lh = 31.sp); i.d("date")?.let { Txt(fmt(it, "EEEE d MMMM yyyy"), 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)) }; Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { Btn2("Change", Modifier.weight(1f)) { see = null; edit = i }; Btn("Another one", Modifier.weight(1f)) { see = l.filter { it.id != i.id }.randomOrNull() ?: i } } } }
    Shell("Jar of joy", if (l.isEmpty()) "Keep what was good" else plural(l.size, "good thing"), nav, pad, { IcoBtn("plus", "Add a good thing", pal.onWall, on = new) }) {
        item("jar") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) { Canvas(Modifier.size(190.dp, 220.dp).semantics { contentDescription = "A jar with ${plural(l.size, "bead")}" }) { val w = size.width; val h = size.height; val glass = Color.White.copy(alpha = .5f); val st = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()); drawRoundRect(Color.White.copy(alpha = .06f), Offset(w * .06f, h * .16f), androidx.compose.ui.geometry.Size(w * .88f, h * .82f), androidx.compose.ui.geometry.CornerRadius(w * .17f)); drawRoundRect(glass, Offset(w * .06f, h * .16f), androidx.compose.ui.geometry.Size(w * .88f, h * .82f), androidx.compose.ui.geometry.CornerRadius(w * .17f), style = st); drawRoundRect(Gold, Offset(w * .2f, h * .02f), androidx.compose.ui.geometry.Size(w * .6f, h * .1f), androidx.compose.ui.geometry.CornerRadius(w * .04f))
                val per = 8; val r = w * .78f / per / 2; l.take(112).reversed().forEachIndexed { n, i -> val row = n / per; val k = n % per; val x = w * .11f + r + k * 2 * r + if (row % 2 == 1) r * .5f - r * .25f else -r * .0f; drawCircle(tint[Math.floorMod(i.id.hashCode(), tint.size)], r * .88f, Offset(x, h * .955f - r - row * r * 1.78f)) } }
            if (l.isNotEmpty()) Btn("Open the jar", Modifier.fillMaxWidth().padding(top = 14.dp), bg = Gold, fg = Color(0xFF241A00)) { see = l.random() } else Txt("Each good thing becomes a bead", 15.sp, c = Color.White.copy(alpha = .75f), m = Modifier.padding(top = 12.dp)) } }
        if (l.isEmpty()) first("Aaj kya acha hua?", "A kind word, good tea, work that went well. On a hard day open the jar and it shows you one.", "Add the first bead", new)
        else { item("h") { Head("In the jar", l.size) }; items(l.take(60), { it.id }) { i -> Card(Modifier.animateItem()) { Line2(i.s("text"), i.d("date")?.let { fmt(it, "EEE d MMMM yyyy") }.orEmpty(), i.files, "smile") { see = i } } } } } }

/** What was promised, to whom, and by when. */
@Composable fun VowsPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val now = LocalDate.now(); val l = Items.of("vow"); val open = l.filter { !it.on("done") }.sortedBy { it.s("by").ifEmpty { "9" } }; val done = l.filter { it.on("done") }.sortedByDescending { it.s("kept") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val new = { edit = Items.new("vow") }
    Shell("Promises", if (l.isEmpty()) "A word is a word" else "${open.size} open, ${done.size} kept", nav, pad, { IcoBtn("plus", "Add a promise", pal.onWall, on = new) }) {
        if (l.isEmpty()) first("Kisi se kya waada kiya?", "Write it at once, with the name and the day. The phone reminds you the day before and on the day.", "Add a promise", new)
        if (open.isNotEmpty()) item("o") { Card { open.forEach { i -> key(i.id) { val d = i.d("by"); Row(Modifier.fillMaxWidth().clickable { edit = i }.heightIn(min = 58.dp).padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) { Tick(false, pal.ac, "Kept, " + i.s("what"), 26.dp) { Items.change(i.id) { it.put("done", "1").put("kept", now.toString()) }; Store.toast = Store.Toast("Promise kept") { Items.change(i.id) { it.put("done", "").put("kept", "") } } }; Column(Modifier.weight(1f).padding(start = 4.dp, top = 6.dp, bottom = 6.dp)) { Txt(i.s("what"), 17.sp, FontWeight.Medium, lh = 22.sp); Txt(listOf(i.s("who").let { if (it.isEmpty()) "" else "To $it" }, d?.let { if (it < now) "was due ${fmt(it, "d MMM")}" else "by ${dayName(it).let { n -> if (n == "Today" || n == "Tomorrow") n.lowercase() else n }}" }.orEmpty()).filter { it.isNotEmpty() }.joinToString(", ").ifEmpty { "No day yet" }, 14.sp, c = if (d != null && d < now) Prio[0] else pal.mut) } } } } } }
        if (done.isNotEmpty()) { item("dh") { Head("Kept", done.size) }; item("d") { Card { done.take(40).forEach { i -> key(i.id) { Line2(i.s("what"), listOf(i.s("who"), i.d("kept")?.let { fmt(it, "d MMM yyyy") }.orEmpty()).filter { it.isNotEmpty() }.joinToString(", "), icon = "handshake") { edit = i } } } } } } } }

/** Puts a drawn signature on a PDF or a photo of a paper. */
object Sign { const val ID = "sign"
    fun sheets(f: java.io.File): Int = if (f.extension != "pdf") 1 else runCatching { android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { p -> android.graphics.pdf.PdfRenderer(p).use { it.pageCount } } }.getOrDefault(0)
    private fun photo(f: java.io.File): android.graphics.Bitmap? { val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; android.graphics.BitmapFactory.decodeFile(f.path, o); o.inJustDecodeBounds = false; o.inSampleSize = maxOf(1, maxOf(o.outWidth, o.outHeight) / 1800); return android.graphics.BitmapFactory.decodeFile(f.path, o) }
    private fun draw(r: android.graphics.pdf.PdfRenderer, n: Int, k: Float): android.graphics.Bitmap = r.openPage(n).use { p -> val b = android.graphics.Bitmap.createBitmap((p.width * k).toInt().coerceAtLeast(1), (p.height * k).toInt().coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888); b.eraseColor(android.graphics.Color.WHITE); p.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_PRINT); b }
    fun page(f: java.io.File, n: Int): android.graphics.Bitmap? = runCatching { if (f.extension != "pdf") photo(f) else android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { p -> android.graphics.pdf.PdfRenderer(p).use { draw(it, n, 1.5f) } } }.getOrNull()
    /** Where the signature stands on a page of [w] by [h]: its middle as parts of the page, and its width as a part of the page's width. */
    fun box(w: Float, h: Float, x: Float, y: Float, part: Float, ratio: Float): FloatArray { val a = w * part; val b = a * ratio; val l = (x * w - a / 2).coerceIn(0f, maxOf(0f, w - a)); val t = (y * h - b / 2).coerceIn(0f, maxOf(0f, h - b)); return floatArrayOf(l, t, l + a, t + b) }
    fun make(f: java.io.File, name: String, at: Int, x: Float, y: Float, part: Float, sig: android.graphics.Bitmap): String? { val s = Att.fresh("pdf"); val o = Att.file(s); return runCatching { val d = android.graphics.pdf.PdfDocument(); val p = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG); val ratio = sig.height / sig.width.toFloat()
        fun put(b: android.graphics.Bitmap, w: Int, h: Int, n: Int) { val g = d.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(w, h, n + 1).create()); g.canvas.drawBitmap(b, null, android.graphics.Rect(0, 0, w, h), p); if (n == at) { val r = box(w.toFloat(), h.toFloat(), x, y, part, ratio); g.canvas.drawBitmap(sig, null, android.graphics.RectF(r[0], r[1], r[2], r[3]), p) }; d.finishPage(g); b.recycle() }
        if (f.extension != "pdf") { val b = photo(f)!!; put(b, 595, (595f * b.height / b.width).toInt(), 0) } else android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { q -> android.graphics.pdf.PdfRenderer(q).use { r -> (0 until r.pageCount).forEach { n -> val (w, h) = r.openPage(n).use { it.width to it.height }; put(draw(r, n, 2.2f), w, h, n) } } }
        o.outputStream().use { d.writeTo(it) }; d.close(); "$s|${Scan.clean(name)} signed.pdf" }.onFailure { android.util.Log.w("Sign", it); o.delete() }.getOrNull() }
    /** The strokes as a picture with nothing behind them, cut to their edge. */
    fun ink(l: List<List<Offset>>, pen: Float): android.graphics.Bitmap? { val a = l.flatten(); if (a.size < 3) return null; val x0 = a.minOf { it.x } - pen; val y0 = a.minOf { it.y } - pen; val w = (a.maxOf { it.x } + pen - x0).toInt(); val h = (a.maxOf { it.y } + pen - y0).toInt(); if (w < 8 || h < 4) return null; val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF10206B.toInt(); style = android.graphics.Paint.Style.STROKE; strokeWidth = pen; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND }
        l.forEach { s -> if (s.size > 1) { val q = android.graphics.Path(); q.moveTo(s[0].x - x0, s[0].y - y0); s.zipWithNext { m, n -> q.quadTo(m.x - x0, m.y - y0, (m.x + n.x) / 2 - x0, (m.y + n.y) / 2 - y0) }; c.drawPath(q, p) } }; return b }
    fun save(b: android.graphics.Bitmap) { val s = Att.fresh("png"); Att.file(s).outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }; Items.save(Item(ID, "sign", files = listOf("$s|Signature.png"))) }
    fun mine() = Items.find(ID)?.files?.firstOrNull()
}
@Composable private fun DrawSign(close: () -> Unit, done: (android.graphics.Bitmap) -> Unit) { val l = remember { mutableStateListOf<List<Offset>>() }; var cur by remember { mutableStateOf<List<Offset>>(emptyList()) }; val pen = with(androidx.compose.ui.platform.LocalDensity.current) { 3.2.dp.toPx() }
    androidx.compose.ui.window.Dialog(close) { Column(Modifier.fillMaxWidth().background(pal.sheet, RoundedCornerShape(22.dp)).padding(16.dp)) { Txt("Sign with your finger", 18.sp, FontWeight.SemiBold); Canvas(Modifier.padding(vertical = 12.dp).fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).semantics { contentDescription = "Space to sign" }.pointerInput(Unit) { detectDragGestures({ cur = listOf(it) }, { l += cur; cur = emptyList() }, { l += cur; cur = emptyList() }) { ch, _ -> ch.consume(); cur = cur + ch.position } }) { (l + listOf(cur)).forEach { s -> s.zipWithNext { a, b -> drawLine(Color(0xFF10206B), a, b, pen, StrokeCap.Round) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Btn2("Clear", Modifier.weight(1f)) { l.clear() }; Btn("Keep", Modifier.weight(1f), l.isNotEmpty()) { val b = Sign.ink(l.toList(), pen); if (b == null) Store.toast = Store.Toast("Write a little larger") else done(b) } } } } }
@Composable fun SignPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val sc = rememberCoroutineScope(); var doc by rememberSaveable { mutableStateOf("") }; var n by rememberSaveable { mutableIntStateOf(0) }; var of by remember { mutableIntStateOf(1) }; var pic by remember { mutableStateOf<android.graphics.Bitmap?>(null) }; var sig by remember { mutableStateOf<android.graphics.Bitmap?>(null) }; var draw by remember { mutableStateOf(false) }; var busy by remember { mutableStateOf(false) }; var x by rememberSaveable { mutableFloatStateOf(.7f) }; var y by rememberSaveable { mutableFloatStateOf(.82f) }; var part by rememberSaveable { mutableFloatStateOf(.3f) }; val mine = Sign.mine()
    LaunchedEffect(mine) { sig = mine?.let { s -> withContext(Dispatchers.IO) { android.graphics.BitmapFactory.decodeFile(Att.file(s).path) } } }; LaunchedEffect(doc, n) { if (doc.isNotEmpty()) { val f = Att.file(doc); of = withContext(Dispatchers.IO) { Sign.sheets(f) }; pic = withContext(Dispatchers.IO) { Sign.page(f, n) }; if (pic == null) { doc = ""; Store.toast = Store.Toast("This file could not be opened. A PDF with a password does not work") } } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) sc.launch { val s = withContext(Dispatchers.IO) { Att.take(c, u) }; if (s == null) Store.toast = Store.Toast("The file could not be read") else { n = 0; pic = null; doc = s } } }; val open = { pick.launch(arrayOf("application/pdf", "image/*")) }; val cam = rememberCamera { n = 0; pic = null; doc = it }
    if (draw) DrawSign({ draw = false }) { Sign.save(it); draw = false }
    Shell("Sign a paper", if (doc.isEmpty()) "Your signature on a PDF" else if (of > 1) "Page ${n + 1} of $of" else Att.name(doc), nav, pad, { if (doc.isNotEmpty()) IcoBtn("x", "Another paper", pal.onWall) { doc = ""; pic = null } }) {
        val p = pic; val g = sig
        if (doc.isEmpty()) { item("s") { Card { if (g == null) Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt("First your signature", 18.sp, FontWeight.SemiBold); Txt("Write it once with your finger. It stays on this phone.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp)); Btn("Write my signature", Modifier.fillMaxWidth()) { draw = true } } else Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(12.dp), Alignment.Center) { Image(remember(g) { g.asImageBitmap() }, "Your signature", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }; Row { Lnk("Write it again") { draw = true }; Lnk("Delete it", c = Prio[0]) { more { m -> m.copy(items = m.items.filter { it.id != Sign.ID }) } } } } } }
            if (g != null) item("p") { Card { Line2("Choose a PDF or a picture", "From the phone or Google Drive", icon = "file-text") { open() }; Line2("Photograph the paper", "With the camera", icon = "camera") { cam() } } } }
        else if (p == null) item("w") { Card { Txt("One moment", 16.sp, m = Modifier.padding(16.dp)) } }
        else { item("pg") { BoxWithConstraints(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().aspectRatio(p.width / p.height.toFloat()).clip(RoundedCornerShape(8.dp)).background(Color.White)) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); Image(remember(p) { p.asImageBitmap() }, "Page ${n + 1}", Modifier.fillMaxSize()); if (g != null) { val r = Sign.box(w, h, x, y, part, g.height / g.width.toFloat()); val den = androidx.compose.ui.platform.LocalDensity.current; Box(with(den) { Modifier.offset(r[0].toDp(), r[1].toDp()).size((r[2] - r[0]).toDp(), (r[3] - r[1]).toDp()) }.background(pal.ac.copy(alpha = .1f), RoundedCornerShape(4.dp)).pointerInput(w, h) { detectDragGestures { ch, d -> ch.consume(); x = (x + d.x / w).coerceIn(0f, 1f); y = (y + d.y / h).coerceIn(0f, 1f) } }) { Image(remember(g) { g.asImageBitmap() }, "Your signature, drag it", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } } } }
            item("do") { Card { Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Drag it into place", 15.sp, c = pal.mut, m = Modifier.weight(1f).padding(start = 4.dp)); IcoBtn("minus", "Smaller") { part = (part - .05f).coerceAtLeast(.1f) }; IcoBtn("plus", "Larger") { part = (part + .05f).coerceAtMost(.9f) } }
                if (of > 1) Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Page ${n + 1} of $of", 15.sp, m = Modifier.weight(1f).padding(start = 4.dp)); IcoBtn("chevron-left", "Page before") { if (n > 0) n-- }; IcoBtn("chevron-right", "Next page") { if (n < of - 1) n++ } }
                Btn(if (busy) "One moment" else "Send the signed PDF", Modifier.fillMaxWidth().padding(16.dp), !busy && g != null) { busy = true; sc.launch { val s = withContext(Dispatchers.IO) { Sign.make(Att.file(doc), Att.name(doc).substringBeforeLast('.'), n, x, y, part, g!!) }; busy = false; if (s == null) Store.toast = Store.Toast("The PDF could not be made") else Scan.send(c, s) } } } } } } }
