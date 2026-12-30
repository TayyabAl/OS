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

/** Everything the user has collected, in one place: own entries, notes, index, videos and books. Works without internet. */
object Know {
    class Fact(val icon: String, val title: String, val text: String, val topic: String, val from: String, val go: String, val id: String)
    class Found(val f: Fact, val score: Int, val line: String)
    fun all(db: Db, lockOn: Boolean): List<Fact> { val m = db.more; val o = ArrayList<Fact>(); fun shut(p: String) = lockOn && p in m.locked
        m.items.filter { it.kind == "know" }.forEach { o += Fact("layers", it.s("title"), listOf(it.s("text"), it.s("link")).filter { x -> x.isNotEmpty() }.joinToString("\n"), it.s("topic").ifEmpty { "General" }, "Knowledge", "hub", it.id) }
        if (!shut("notes")) db.memos.filter { !it.lock && it.trash == 0L && it.day.isEmpty() && (it.title.isNotBlank() || it.body.isNotBlank()) }.forEach { n -> o += Fact("notebook-pen", n.title.ifBlank { Rich.line(n.body).take(60) }, Rich.plain(n.body), n.tags.firstOrNull() ?: "Notes", "Note", "note", n.id) }
        m.items.filter { it.kind == "index" }.forEach { o += Fact("book-open", it.s("t"), it.s("note"), it.s("list").ifEmpty { "Index" }, "Index", "index", it.id) }
        if (!shut("learn")) { val clips = m.items.filter { it.kind == "clip" }.groupBy { it.s("ref") }; m.items.filter { it.kind == "video" }.forEach { v -> o += Fact("play", v.s("title"), (listOf(v.s("sum"), v.s("note")) + clips[v.id].orEmpty().map { it.s("text") }).filter { it.isNotEmpty() }.joinToString("\n"), v.s("skill").ifEmpty { "Videos" }, "Video", "video", v.id) } }
        if (!shut("books")) db.reads.forEach { b -> o += Fact("bookmark", b.title, (listOf(b.author) + b.marks.filter { it.lit }.map { it.text }).filter { it.isNotEmpty() }.joinToString("\n"), "Books", "Book", "read", b.id) }
        if (!shut("sales")) m.items.filter { it.kind == "product" }.forEach { o += Fact("package", it.s("name"), listOf(if (it.n("price") > 0) "Price ${money(it.n("price"))}" else "", it.s("note")).filter { x -> x.isNotEmpty() }.joinToString("\n"), "Products", "Product", "sales", it.id) }
        return o }
    private val stop = ("the a an is are was were be of to in on for and or with what which how when where who why do does did can my me i you it this that from about tell " +
        "ka ki ke k ko kia kya kyun ku kon konsa kaun kaunsa kaunsi kaise kaisay kab kahan mein main mai se sy par py hai hy hain hen ho hota hoti tha thi the aur or bhi b ye yeh wo woh mera meri mere mujhe mujy batao bataoo do dena kitna kitni kitne ek hoga hogi raha rahi karna karo").split(" ").toSet()
    /** Roman Urdu is written in many ways. This makes "wazeefa", "wazifa" and "wazifah" one word. */
    fun norm(s: String) = s.lowercase().replace("aa", "a").replace("ee", "i").replace("oo", "u").replace("ph", "f").replace("w", "v").replace(Regex("(.)\\1+"), "$1").let { if (it.length > 4 && it.endsWith("h")) it.dropLast(1) else it }
    private val cut = Regex("[^\\p{L}\\p{N}.]+")
    fun words(s: String) = s.lowercase().split(cut).map { it.trim('.') }.filter { it.isNotEmpty() && it !in stop && (it.length > 1 || it[0].isDigit()) }.map(::norm).filter { it.isNotEmpty() }.distinct()
    private fun toks(s: String) = s.lowercase().split(cut).map { norm(it.trim('.')) }.filter { it.isNotEmpty() }.toSet()
    private fun hit(w: String, t: Set<String>) = w in t || w.length >= 4 && t.any { it.startsWith(w) || it.length >= 4 && w.startsWith(it) }
    /** The best places for a question, each with the lines that answer it. */
    fun find(l: List<Fact>, q: String): List<Found> { val w = words(q); if (w.isEmpty()) return emptyList(); val need = (w.size + 1) / 2
        return l.mapNotNull { f -> val a = toks(f.title); val b = toks(f.topic); val c = toks(f.text); val got = w.count { hit(it, a) || hit(it, b) || hit(it, c) }; if (got < need) null else Found(f, got * 10 + w.count { hit(it, a) } * 3 + w.count { hit(it, b) } * 2, passage(f.text, w)) }.sortedByDescending { it.score }.take(20) }
    private fun passage(text: String, w: List<String>): String { val s = text.split(Regex("(?<=[.!?۔])\\s+|\\n+")).map { it.trim() }.filter { it.isNotEmpty() }; if (s.isEmpty()) return ""; val k = s.indices.maxByOrNull { n -> val t = toks(s[n]); w.count { hit(it, t) } * 100 - n } ?: 0; var o = s[k]; var n = k + 1; while (n < s.size && o.length < 160) { o += "\n" + s[n]; n++ }; return o.take(420) }
    fun link(s: String) = Regex("https?://[^\\s<>\"]+").find(s)?.value?.trimEnd('.', ',', ')')
}

/** A song, a naat, a video or a whole playlist, kept as its link. It plays in its own app. */
object Tunes {
    private val hosts = listOf("music.youtube.com" to "YouTube Music", "youtube.com" to "YouTube", "youtu.be" to "YouTube", "spotify.com" to "Spotify", "soundcloud.com" to "SoundCloud", "tiktok.com" to "TikTok", "instagram.com" to "Instagram", "facebook.com" to "Facebook", "fb.watch" to "Facebook")
    val Lists = listOf("Naat", "Songs", "Motivation", "Travel", "While working", "Tilawat")
    fun app(link: String): String { val h = runCatching { java.net.URI(link.trim().substringBefore('?').substringBefore('#')).host?.lowercase() }.getOrNull() ?: return "Link"; return hosts.firstOrNull { h == it.first || h.endsWith("." + it.first) }?.second ?: h.removePrefix("www.") }
    fun whole(link: String) = Regex("/playlist|/album/|/sets/|[?&]list=(?!RD)").containsMatchIn(link) && !Regex("[?&]v=").containsMatchIn(link)
    fun about(link: String): Pair<String, String>? { val u = when (app(link)) { "YouTube", "YouTube Music" -> "https://www.youtube.com/oembed?format=json&url=" + Uri.encode(link.replace("music.youtube.com", "www.youtube.com")); "TikTok" -> "https://www.tiktok.com/oembed?url=" + Uri.encode(link); "Spotify" -> "https://open.spotify.com/oembed?url=" + Uri.encode(link); "SoundCloud" -> "https://soundcloud.com/oembed?format=json&url=" + Uri.encode(link); else -> return null }
        return runCatching { org.json.JSONObject(Net.get(u)).let { it.optString("title") to it.optString("author_name") } }.getOrNull() }
    fun open(c: Context, link: String) { if (link.isBlank()) { Store.toast = Store.Toast("There is no link yet"); return }; runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(if (link.startsWith("http")) link else "https://$link"))) }.onFailure { Store.toast = Store.Toast("No app opens this link") } }
}

/** Something shared to the app that goes to the hub ("know") or to a playlist ("tune"). */
@Composable fun KeepShared(kind: String, text: String, close: () -> Unit) {
    var x by remember { mutableStateOf<Item?>(null) }
    LaunchedEffect(Unit) { val l = Know.link(text) ?: ""; val words = text.replace(l, " ").trim(); val a = if (l.isEmpty()) null else withContext(Dispatchers.IO) { Tunes.about(l) }; val short = words.lines().firstOrNull { it.isNotBlank() }.orEmpty().trim().take(120)
        x = if (kind == "tune") Items.new("tune", "title" to (a?.first?.ifEmpty { null } ?: short), "by" to (a?.second ?: ""), "link" to l, "list" to (Items.of("tune").maxByOrNull { it.at }?.s("list") ?: ""))
        else Items.new("know", "title" to (a?.first?.ifEmpty { null } ?: short), "link" to l, "text" to if (words.length > short.length || a != null) words.take(8000) else "") }
    x?.let { i -> EditItem(i, close) { Store.toast = Store.Toast(if (kind == "tune") "In your playlist" else "In your knowledge") } }
}

@Composable fun HubPage(nav: Nav, pad: PaddingValues) {
    val db = Store.db; val c = LocalContext.current; val all = remember(db) { Know.all(db, Lock.on) }; var q by rememberSaveable { mutableStateOf("") }; var topic by rememberSaveable { mutableStateOf("") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var see by remember { mutableStateOf<String?>(null) }
    val hits = remember(q, all) { Know.find(all, q) }
    fun open(f: Know.Fact) { if (f.go == "hub") see = f.id else nav.go(f.go, f.id) }
    Items.find(see.orEmpty())?.let { i -> Sheet(i.s("title"), { see = null }) { Txt(i.s("topic").ifEmpty { "General" }, 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); if (i.s("text").isNotEmpty()) Txt(i.s("text"), 17.sp, m = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), lh = 26.sp); if (i.s("link").isNotEmpty()) Lnk("Open ${Tunes.app(i.s("link"))}", Modifier.padding(horizontal = 12.dp)) { Tunes.open(c, i.s("link")) }
        Items.find(i.s("aim"))?.let { a -> Lnk("For the goal: ${a.s("name")}", Modifier.padding(horizontal = 12.dp)) { see = null; nav.go("aim", a.id) } }
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { Btn2("Delete", Modifier.weight(1f), c = Prio[0]) { see = null; Items.delete(i) }; Btn2("Send", Modifier.weight(1f)) { sendCard(c, "*${i.s("title")}*\n${i.s("text")}\n${i.s("link")}".trim(), emptyList()) }; Btn("Edit", Modifier.weight(1f)) { see = null; edit = i } } } }
    fun claude() { val top = hits.take(6); Claude.ask(c, "Answer my question in Roman Urdu, short and clear. Use my own notes below first and say when something is not in them.\n\nQuestion: ${q.trim()}" + if (top.isEmpty()) "" else "\n\nMy notes:\n" + top.joinToString("\n\n") { "## ${it.f.title}\n${it.f.text.take(3000)}" }) }
    Shell("Knowledge", if (all.isEmpty()) "Ask what you once wrote down" else "${all.size} things in one place", nav, pad, { IcoBtn("plus", "Add knowledge", pal.onWall) { edit = Items.new("know", "topic" to topic) } }) {
        item("q") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Ask your own knowledge", Modifier.weight(1f).padding(vertical = 7.dp), box = false); if (q.isNotEmpty()) IcoBtn("x", "Clear the question", pal.mut) { q = "" } } }
        if (q.isNotBlank()) {
            if (hits.isEmpty()) item("no") { Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) { Txt("Not in your knowledge yet", 18.sp, FontWeight.SemiBold); Txt("Nothing you saved answers this. Add it once and it is here next time.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp), lh = 21.sp); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Btn2("Ask Claude", Modifier.weight(1f)) { claude() }; Btn("Add it", Modifier.weight(1f)) { edit = Items.new("know", "title" to q.trim()) } } } } }
            else { val h = hits[0]; item("a") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF17181B)).clickable { open(h.f) }.padding(18.dp)) { Txt(h.f.title, 19.sp, FontWeight.SemiBold, Gold, lh = 25.sp); if (h.line.isNotEmpty()) Txt(h.line, 17.sp, c = Color.White, m = Modifier.padding(top = 8.dp), lh = 25.sp); Txt("${h.f.from}, ${h.f.topic}", 14.sp, c = Color.White.copy(alpha = .7f), m = Modifier.padding(top = 10.dp)) } }
                if (hits.size > 1) item("more") { Card { hits.drop(1).take(12).forEach { x -> Line2(x.f.title, x.line.replace('\n', ' ').take(90).ifEmpty { "${x.f.from}, ${x.f.topic}" }, icon = x.f.icon) { open(x.f) } } } }
                item("cl") { Card { Lnk("Ask Claude with these notes", Modifier.padding(horizontal = 8.dp)) { claude() } } } }
        } else if (all.isEmpty()) first("Your second memory", "Whatever you want to know again: a product, a rule, a price, an idea. Notes, index, videos and books are searched too. In any app tap Share, then TAYNUM, then Knowledge.", "Add the first") { edit = Items.new("know") }
        else { val g = all.groupBy { it.topic }.toList().sortedByDescending { it.second.size }; if (topic !in g.map { it.first }) topic = ""
            item("t") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { Chip("All", topic.isEmpty()) { topic = "" }; g.forEach { (n, x) -> Chip("$n ${x.size}", topic == n) { topic = n } } } }
            val show = if (topic.isEmpty()) all else all.filter { it.topic == topic }
            show.groupBy { it.from }.forEach { (n, x) -> item("h$n") { Head(n, x.size) }; item("c$n") { Card { x.take(if (topic.isEmpty()) 6 else 200).forEach { f -> Line2(f.title, f.text.replace('\n', ' ').take(90).ifEmpty { f.topic }, icon = f.icon) { open(f) } }; if (topic.isEmpty() && x.size > 6) Txt("${x.size - 6} more. Ask above, or choose a topic.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) } } } }
    }
}

@Composable fun PlaylistPage(nav: Nav, pad: PaddingValues) {
    val c = LocalContext.current; val l = Items.of("tune"); var on by rememberSaveable { mutableStateOf("All") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var paste by remember { mutableStateOf(false) }; var got by remember { mutableStateOf<String?>(null) }; got?.let { KeepShared("tune", it) { got = null } }
    if (paste) AskName("Add to a playlist", "Paste the link of a song, video or playlist", { paste = false }) { s -> if (s.isNotBlank()) got = if (Know.link(s) != null || '.' !in s) s else "https://${s.trim()}" }
    val g = l.groupBy { it.s("list").ifEmpty { "Other" } }.toList().sortedByDescending { it.second.size }; if (on != "All" && g.none { it.first == on }) on = "All"
    Shell("Playlist", if (l.isEmpty()) "Songs, naats and videos you like" else "${plural(l.size, "link")}, ${plural(g.size, "list")}", nav, pad, { IcoBtn("plus", "Add a link", pal.onWall) { paste = true } }) {
        if (l.isEmpty()) first("What you like, sorted your way", "In YouTube, Spotify or TikTok tap Share, then TAYNUM, then Playlist. One song or a whole playlist. It plays in its own app.", "Paste a link") { paste = true }
        else { item("t") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { Chip("All", on == "All") { on = "All" }; g.forEach { (n, x) -> Chip("$n ${x.size}", on == n) { on = n } } } }
            g.filter { on == "All" || it.first == on }.forEach { (n, x) -> item("h$n") { Head(n, x.size) { IcoBtn("shuffle", "Play any of $n") { Tunes.open(c, x.random().s("link")) } } }; item("c$n") { Card { x.sortedByDescending { it.at }.forEach { i -> Line2(i.s("title").ifEmpty { "Without a name" }, listOf(i.s("by"), Tunes.app(i.s("link")), if (Tunes.whole(i.s("link"))) "whole playlist" else "").filter { it.isNotEmpty() }.joinToString(", "), icon = if (Tunes.whole(i.s("link"))) "list" else "play", right = { IcoBtn("pencil", "Change ${i.s("title")}", pal.mut) { edit = i } }) { Tunes.open(c, i.s("link")) } } } } } }
    }
}
