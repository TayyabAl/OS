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

/** Videos to learn from, sorted by skill. */
object Learn { const val DAILY = 20; private val rx = Regex("https?://[^\\s<>\"]+"); private val hosts = listOf("youtube.com" to "YouTube", "youtu.be" to "YouTube", "tiktok.com" to "TikTok", "instagram.com" to "Instagram", "facebook.com" to "Facebook", "fb.watch" to "Facebook")
    fun app(link: String): String? { val h = runCatching { java.net.URI(link.trim().substringBefore('?').substringBefore('#')).host?.lowercase() }.getOrNull() ?: return null; return hosts.firstOrNull { h == it.first || h.endsWith("." + it.first) }?.second }
    /** The first link to a video in a shared text. */
    fun link(text: String): String? = rx.findAll(text).map { it.value.trimEnd('.', ',', ')') }.firstOrNull { app(it) != null }
    /** The words that came with the link, without the link. */
    fun words(text: String) = text.replace(rx, " ").replace(Regex("\\s+"), " ").trim().trim('-', '|', ' ').take(140)
    fun youtube(link: String): String? = if (app(link) != "YouTube") null else Regex("(?:v=|youtu\\.be/|/shorts/|/live/|/embed/)([A-Za-z0-9_-]{11})").find(link)?.groupValues?.get(1)
    fun same(a: String, b: String): Boolean { val x = youtube(a); return if (x != null) x == youtube(b) else a.substringBefore('?').trimEnd('/') == b.substringBefore('?').trimEnd('/') }
    /** "12:40" or "1:02:05" or "7" in seconds. */
    fun seconds(s: String): Int? { val p = s.trim().split(":"); if (p.size > 3 || p.any { it.isEmpty() || it.length > 4 || !it.all(Char::isDigit) }) return null; return if (p.size == 1) p[0].toInt() * 60 else p.fold(0) { a, x -> a * 60 + x.toInt() } }
    fun clock(s: Int) = if (s >= 3600) "%d:%02d:%02d".format(java.util.Locale.ROOT, s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(java.util.Locale.ROOT, s / 60, s % 60)
    fun at(link: String, s: Int): String = youtube(link)?.let { "https://www.youtube.com/watch?v=$it" + if (s > 0) "&t=${s}s" else "" } ?: link
    fun open(c: Context, link: String, s: Int = 0) { val l = link.trim().let { if (it.startsWith("http")) it else "https://$it" }; runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(at(l, s)))) }.onFailure { Store.toast = Store.Toast("No app opens this link") } }
    fun minutes(l: List<Item>, d: LocalDate) = l.filter { it.kind == "video" }.sumOf { v -> v.log.filter { it.day == d.toString() }.sumOf { it.n } }.toInt()
    /** Days in a row with some learning. Today may still be open. */
    fun row(l: List<Item>, now: LocalDate): Int { val days = l.filter { it.kind == "video" }.flatMap { v -> v.log.map { it.day } }.toSet(); var d = if (now.toString() in days) now else now.minusDays(1); var n = 0; while (d.toString() in days) { n++; d = d.minusDays(1) }; return n }
    fun part(i: Item) = if (i.s("state") == "Done") 1f else if (i.n("len") <= 0) 0f else (i.n("at") / i.n("len")).toFloat().coerceIn(0f, 1f)
    fun skills(l: List<Item>) = l.filter { it.kind == "video" && it.s("skill").isNotEmpty() }.groupBy { it.s("skill") }.toList().sortedByDescending { x -> x.second.maxOf { it.at } }
    /** Title and maker, as YouTube and TikTok give them to anyone. */
    fun about(link: String): Pair<String, String>? { val u = when (app(link)) { "YouTube" -> "https://www.youtube.com/oembed?format=json&url="; "TikTok" -> "https://www.tiktok.com/oembed?url="; else -> return null }; return runCatching { val c = java.net.URL(u + Uri.encode(link)).openConnection() as java.net.HttpURLConnection; c.connectTimeout = 7000; c.readTimeout = 7000; try { org.json.JSONObject(c.inputStream.bufferedReader().use { it.readText() }).let { it.optString("title") to it.optString("author_name") } } finally { c.disconnect() } }.getOrNull() } }

/** A video that was shared to the app. */
@Composable fun SaveVideo(text: String, close: () -> Unit, task: () -> Unit, keep: (String) -> Unit = {}, saved: (String) -> Unit) { val link = Learn.link(text) ?: ""; val old = Items.of("video").firstOrNull { Learn.same(it.s("link"), link) }; var t by remember { mutableStateOf(old?.s("title") ?: Learn.words(text)) }; var by by remember { mutableStateOf(old?.s("by") ?: "") }; var skill by remember { mutableStateOf(old?.s("skill") ?: "") }; var len by remember { mutableStateOf(old?.s("len") ?: "") }; var maker by remember { mutableStateOf(false) }; val have = Learn.skills(Store.db.more.items).map { it.first }
    LaunchedEffect(link) { if (old == null) withContext(Dispatchers.IO) { Learn.about(link) }?.let { (a, b) -> if (a.isNotEmpty() && (t.isBlank() || t.startsWith("Watch") || t.startsWith("Check"))) t = a.take(140); if (by.isEmpty()) by = b } }
    Sheet(if (old == null) "Save to Learn" else "Already in Learn", close) { val side = Modifier.padding(horizontal = 20.dp, vertical = 5.dp); Txt(Learn.app(link) ?: "", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); Field(t, { t = it }, "Title", side, one = false); if (by.isNotEmpty()) Txt("By $by", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); Field(skill, { skill = it }, "Skill, such as Excel, AI, cooking", side); if (have.isNotEmpty()) FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { have.take(8).forEach { x -> Chip(x, x == skill) { skill = x } } }; Field(len, { len = it.filter(Char::isDigit).take(4) }, "Length in minutes, if you know it", side, opt = KeyboardOptions(keyboardType = KeyboardType.Number))
        if (by.isNotEmpty() && Items.of("creator").none { it.s("name").equals(by, true) }) Row(Modifier.fillMaxWidth().clickable { maker = !maker }.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Also keep $by in Favourite creators", 16.sp, m = Modifier.weight(1f)); Onoff(maker) { maker = it } }
        Btn("Save", Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp)) { val id = old?.id ?: Store.id(); val x = (old ?: Item(id, "video", at = System.currentTimeMillis())).let { o -> o.copy(v = (o.v + mapOf("title" to t.trim().ifEmpty { "Video from ${Learn.app(link)}" }, "link" to link, "by" to by, "skill" to skill.trim(), "len" to len, "state" to o.s("state").ifEmpty { "To watch" })).filterValues { it.isNotEmpty() }) }; Items.save(x); if (maker) Items.save(Item(Store.id(), "creator", mapOf("name" to by, "app" to (Learn.app(link) ?: "Other"), "good" to skill.trim(), "link" to "").filterValues { it.isNotEmpty() }, at = System.currentTimeMillis())); close(); saved(id) }
        FlowRow(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) { Lnk("Put it in a playlist") { close(); keep("tune") }; Lnk("Keep in Knowledge") { close(); keep("know") }; Lnk("Make it a task") { close(); task() } } } }

@Composable fun LearnPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val m = Store.db.more; val now = LocalDate.now(); var tab by rememberSaveable { mutableStateOf("Videos") }; var skill by rememberSaveable { mutableStateOf("All") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val l = m.items.filter { it.kind == "video" }; val sk = Learn.skills(m.items); val min = Learn.minutes(m.items, now); val row = Learn.row(m.items, now); var paste by remember { mutableStateOf(false) }
    if (paste) AskName("New video", "Paste the link here", { paste = false }) { s -> val x = Learn.link(s) ?: Learn.link("https://$s"); if (x == null) Store.toast = Store.Toast("That is not a link to YouTube, TikTok, Instagram or Facebook") else nav.video = x }
    Shell("Learn", if (row > 1) "$row days in a row" else "20 minutes a day", nav, pad, { IcoBtn("plus", if (tab == "Creators") "Add a creator" else "Add a video", pal.onWall) { if (tab == "Creators") edit = Items.new("creator", "app" to "YouTube") else paste = true } }, { Segment(listOf("Videos", "Creators"), tab, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { tab = it } }) {
        if (tab == "Videos") { if (l.isEmpty()) first("Learn without losing the video", "In YouTube or TikTok tap Share and choose TAYNUM. The video lands here under its skill, with your notes and where you stopped.", "Paste a link") { paste = true }
            else item("day") { Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(if (min >= Learn.DAILY) "Done for today, $min minutes" else "$min of ${Learn.DAILY} minutes today", 17.sp, FontWeight.SemiBold); Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(7.dp).clip(CircleShape).background(pal.line)) { Box(Modifier.fillMaxHeight().fillMaxWidth((min / Learn.DAILY.toFloat()).coerceIn(0f, 1f)).background(pal.ac)) } }; if (min >= Learn.DAILY) Ico("circle-check", 26.dp, pal.ac) } } }
            if (sk.isNotEmpty()) item("sk") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { Chip("All", skill == "All") { skill = "All" }; sk.forEach { (n, v) -> Chip("$n ${v.count { it.s("state") == "Done" }}/${v.size}", skill == n) { skill = n } } } }
            val x = l.filter { skill == "All" || it.s("skill") == skill || sk.none { s -> s.first == skill } }; listOf("Watching", "To watch", "Done").forEach { s -> val y = x.filter { it.s("state").ifEmpty { "To watch" } == s }.sortedByDescending { it.at }; if (y.isNotEmpty()) { item("h$s") { Head(s, y.size) }; items(y, { it.id }) { v -> Card { Line2(Items.title(v), listOf(v.s("skill"), v.s("by"), if (v.n("len") > 0) lenText(v.n("len").toInt()) else "").filter { it.isNotEmpty() }.joinToString(", "), icon = "play", end = if (s == "Watching" && Learn.part(v) > 0) "${(Learn.part(v) * 100).toInt()}%" else "") { nav.go("video", v.id) } } } } } }
        else { val cr = m.items.filter { it.kind == "creator" }.sortedWith(compareByDescending<Item> { it.n("stars") }.thenBy { it.s("name") }); if (cr.isEmpty()) first("Your favourite creators", "Who teaches well? Keep their link, what they are good for, and your stars.", "Add a creator") { edit = Items.new("creator", "app" to "YouTube") }
            items(cr, { it.id }) { x -> Card { Line2(x.s("name"), listOf(x.s("app"), x.s("good")).filter { it.isNotEmpty() }.joinToString(", "), icon = "user", right = { if (x.n("stars") > 0) Stars(x.n("stars").toInt(), 13.dp); IcoBtn("link", "Open ${x.s("name")}", pal.ac) { val u = x.s("link").trim(); val find = Uri.encode(u.removePrefix("@").ifEmpty { x.s("name") }); Learn.open(c, if ("." in u && "/" in u) u else when (x.s("app")) { "TikTok" -> if (u.startsWith("@")) "https://www.tiktok.com/$u" else "https://www.tiktok.com/search?q=$find"; "Instagram" -> "https://www.instagram.com/$find/"; "Facebook" -> "https://www.facebook.com/search/top?q=$find"; "Other" -> "https://www.google.com/search?q=$find"; else -> if (u.startsWith("@")) "https://www.youtube.com/$u" else "https://www.youtube.com/results?search_query=$find" }) } }) { edit = x } } } } } }

@Composable fun VideoPage(id: String, nav: Nav, pad: PaddingValues) { val i = Items.find(id); if (i == null) { LaunchedEffect(id) { nav.back() }; return }; val c = LocalContext.current; val now = LocalDate.now().toString(); var edit by remember { mutableStateOf(false) }; if (edit) EditItem(i, { edit = false }); var t by rememberSaveable(id) { mutableStateOf("") }; var w by rememberSaveable(id) { mutableStateOf("") }; val notes = Items.of("clip").filter { it.s("ref") == id }.sortedBy { it.n("t") }; var script by remember { mutableStateOf(false) }; if (script) Transcript(i) { script = false }; var stop by remember { mutableStateOf(false) }
    if (stop) AskName("Where did you stop?", "Such as 12:40", { stop = false }, if (i.n("at") > 0) Learn.clock((i.n("at") * 60).toInt()) else "") { s -> val x = Learn.seconds(s); if (x == null) Store.toast = Store.Toast("Write it as 12:40") else Items.change(id) { o -> o.put("at", "%.2f".format(java.util.Locale.ROOT, x / 60.0)).put("state", "Watching") } }
    fun watched(n: Int) { val before = Items.find(id) ?: return; Items.change(id) { o -> val a = (o.n("at") + n).let { if (o.n("len") > 0) minOf(it, o.n("len")) else it }; val e = Entry(now, n.toDouble()); o.copy(log = o.log + e).put("at", "%.2f".format(java.util.Locale.ROOT, a)).put("state", if (o.s("state") == "Done" || o.n("len") > 0 && a >= o.n("len")) "Done" else "Watching") }; Store.toast = Store.Toast("${plural(n, "minute")} added") { Items.save(before) } }
    Shell(Items.title(i), listOf(i.s("skill"), i.s("by")).filter { it.isNotEmpty() }.joinToString(", "), nav, pad, { IcoBtn("pencil", "Change", pal.onWall) { edit = true } }) {
        item("top") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { val s = (i.n("at") * 60).toInt(); Btn(if (s > 0 && Learn.youtube(i.s("link")) != null && i.s("state") != "Done") "Go on at ${Learn.clock(s)}" else "Open the video", Modifier.fillMaxWidth(), i.s("link").isNotEmpty()) { Learn.open(c, i.s("link"), if (i.s("state") == "Done") 0 else s) }; if (i.n("len") > 0) Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(7.dp).clip(CircleShape).background(pal.line)) { Box(Modifier.fillMaxHeight().fillMaxWidth(Learn.part(i)).background(pal.ac)) }
            Txt("I watched", 14.sp, c = pal.mut, m = Modifier.padding(top = 12.dp, bottom = 6.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { listOf(5, 10, 20, 30).forEach { n -> Chip("$n min") { watched(n) } } }; FlowRow(Modifier.offset(x = (-8).dp)) { Lnk("Set where I stopped") { stop = true }; Lnk(if (i.s("state") == "Done") "Not done yet" else "Mark as done") { Items.save(i.put("state", if (i.s("state") == "Done") "Watching" else "Done")) } } } } }
        item("nh") { Head("Notes", notes.size.takeIf { it > 0 }) }; item("new") { Card { Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Field(t, { t = it.filter { x -> x.isDigit() || x == ':' }.take(8) }, "12:40", Modifier.width(92.dp)); Field(w, { w = it }, "What is said there?", Modifier.weight(1f)); IcoBtn("plus", "Add the note", pal.ac) { val s = if (t.isBlank()) 0 else Learn.seconds(t); if (s == null) Store.toast = Store.Toast("Write the time as 12:40") else if (w.isNotBlank()) { Items.save(Item(Store.id(), "clip", mapOf("ref" to id, "t" to "$s", "text" to w.trim()), at = System.currentTimeMillis())); t = ""; w = "" } } } } }
        items(notes, { it.id }) { n -> Card { Row(Modifier.fillMaxWidth().clickable { Learn.open(c, i.s("link"), n.n("t").toInt()) }.padding(start = 16.dp, end = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(Learn.clock(n.n("t").toInt()), 15.sp, FontWeight.SemiBold, pal.ac); Txt(n.s("text"), 16.sp, m = Modifier.weight(1f).padding(vertical = 8.dp), lh = 21.sp); IcoBtn("x", "Remove the note", pal.mut) { Items.delete(n) } } } }
        item("sh") { Head("In short") }; item("sum") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { if (i.s("sum").isNotEmpty()) Txt(i.s("sum"), 16.sp, lh = 23.sp) else Txt("Let Claude shorten a long video. Copy the transcript in YouTube, send it from here, and paste the answer back.", 15.sp, c = pal.mut, lh = 20.sp); Row(Modifier.offset(x = (-8).dp)) { Lnk("Ask Claude for a summary") { script = true } } } } } } }
@Composable private fun Transcript(i: Item, close: () -> Unit) { val c = LocalContext.current; var x by remember { mutableStateOf("") }; var a by remember { mutableStateOf(i.s("sum")) }; Sheet("A summary", close) { val side = Modifier.padding(horizontal = 20.dp, vertical = 5.dp); Txt("1. In YouTube open the description, tap Show transcript, and copy it.\n2. Paste it here and send it to Claude.\n3. Copy the answer and paste it below.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp), lh = 22.sp); Field(x, { x = it }, "Paste the transcript", side.heightIn(max = 130.dp), one = false)
    Btn("Send to Claude", Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) { Claude.ask(c, "Summarise this video for me in Roman Urdu: \"${Items.title(i)}\"" + (if (i.s("link").isNotEmpty()) " ${i.s("link")}" else "") + ". Give the 5 to 8 main points with their time (such as 12:40), then what I should practise. Keep it short." + if (x.isBlank()) "" else "\n\nTranscript:\n" + x.take(60_000)) }
    Field(a, { a = it }, "Claude's answer", side.heightIn(max = 200.dp), one = false); Btn("Save", Modifier.fillMaxWidth().padding(20.dp), a != i.s("sum")) { Items.change(i.id) { it.put("sum", a.trim()) }; close() } } }
