package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate

val Moods = listOf("😞" to "Hard", "😕" to "Low", "😐" to "Fine", "🙂" to "Good", "😄" to "Great")

object Memos {
    fun new(): String { val i = Store.id(); Store.edit { it.copy(memos = it.memos + Memo(i, at = System.currentTimeMillis())) }; return i }
    /** The diary page of a day, made when it is first opened. */
    fun page(d: LocalDate): String { Store.db.memos.firstOrNull { it.day == d.toString() }?.let { return it.id }; val i = Store.id(); Store.edit { it.copy(memos = it.memos + Memo(i, day = d.toString(), at = System.currentTimeMillis())) }; return i }
    fun change(id: String, f: (Memo) -> Memo) = Store.edit { d -> d.copy(memos = d.memos.map { if (it.id == id) f(it) else it }) }
    fun blank(m: Memo) = m.title.isBlank() && m.body.isBlank() && m.mood == 0
    fun delete(m: Memo) { Store.edit { d -> d.copy(memos = d.memos.filter { it.id != m.id }) }; if (!blank(m)) Store.toast = Store.Toast(if (m.day.isEmpty()) "Note deleted" else "Page deleted") { Store.edit { it.copy(memos = it.memos + m) } } }
}

@Composable fun NotesPage(nav: Nav, pad: PaddingValues) { var q by remember { mutableStateOf("") }; val diary = nav.notesTab == "Diary"; val now = LocalDate.now()
    val l = Store.db.memos.filter { m -> m.day.isNotEmpty() == diary && (q.isBlank() || (m.title + " " + Rich.line(m.body)).contains(q.trim(), true)) }
    Column(Modifier.fillMaxSize()) { Hero(nav.notesTab, "", pad.calculateTopPadding(), { nav.back() }) { if (!diary) IcoBtn("plus", "New note", pal.onWall) { nav.go("note", Memos.new()) } }
        Segment(listOf("Notes", "Diary"), nav.notesTab, Modifier.padding(horizontal = 12.dp)) { nav.notesTab = it }
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).background(pal.card, RoundedCornerShape(14.dp)).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, if (diary) "Search the diary" else "Search notes", Modifier.padding(vertical = 6.dp), box = false) }
        if (diary) LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
            if (q.isBlank()) item { Card { val t = l.firstOrNull { it.day == now.toString() }; Column(Modifier.fillMaxWidth().clickable { nav.go("note", Memos.page(now)) }.padding(horizontal = 18.dp, vertical = 12.dp)) { Txt("Today", 18.sp, FontWeight.SemiBold); Txt(if (t == null || Memos.blank(t)) "How was your day? Write a few lines." else Rich.line(t.body).ifEmpty { Moods.getOrNull(t.mood - 1)?.second ?: "" }, 15.sp, c = pal.mut, m = Modifier.padding(top = 3.dp), max = 3)
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.SpaceBetween) { Moods.forEachIndexed { i, (e, n) -> val on = t?.mood == i + 1; Box(Modifier.size(50.dp).clip(CircleShape).background(if (on) pal.ac.copy(alpha = .22f) else pal.soft).clickable { val id = Memos.page(now); Memos.change(id) { it.copy(mood = if (on) 0 else i + 1) } }.semantics(true) { contentDescription = n }, Alignment.Center) { Txt(e, 25.sp, lh = 30.sp) } } } } } }
            items(l.filter { (it.day != now.toString() || q.isNotBlank()) && !Memos.blank(it) }.sortedByDescending { it.day }, { it.id }) { m -> val d = LocalDate.parse(m.day); Card(Modifier.animateItem()) { Row(Modifier.fillMaxWidth().clickable { nav.go("note", m.id) }.padding(horizontal = 18.dp, vertical = 9.dp), Arrangement.spacedBy(16.dp)) { Column(Modifier.width(46.dp), horizontalAlignment = Alignment.CenterHorizontally) { Digits("${d.dayOfMonth}", 28.sp, dayInk(d.dayOfWeek, pal.ink)); Txt(fmt(d, "MMM"), 13.sp, c = pal.mut) }; Column(Modifier.weight(1f)) { Txt(fmt(d, "EEEE") + (Moods.getOrNull(m.mood - 1)?.let { "  ${it.first}" } ?: ""), 14.sp, c = pal.mut); Txt(Rich.line(m.body), 15.sp, max = 3) } } } } }
        else if (l.isEmpty()) Empty(if (q.isBlank()) "No notes yet" else "No note matches", if (q.isBlank()) "Ideas, numbers, plans. Tap + to write one." else "Try fewer words.")
        else LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2), Modifier.weight(1f), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = pad.calculateBottomPadding()), verticalItemSpacing = 8.dp, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(l.sortedWith(compareByDescending<Memo> { it.pin }.thenByDescending { it.at }), { it.id }) { m -> Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.card).background(if (m.color.isEmpty()) Color.Transparent else colorOf(m.color).copy(alpha = .16f)).clickable { nav.go("note", m.id) }.padding(14.dp)) {
                Row { Txt(m.title.ifBlank { if (m.body.isBlank()) "Empty note" else "" }, 16.sp, FontWeight.SemiBold, m = Modifier.weight(1f), max = 2); if (m.pin) Ico("star-on", 16.dp, Gold, label = "Pinned") }
                if (m.body.isNotBlank()) androidx.compose.material3.Text(shown(remember(m.body) { Rich.of(m.body) }), color = pal.ink, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = Geist, maxLines = 9, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis); Txt(dayName(dayOf(m.at)), 12.sp, c = pal.mut, m = Modifier.padding(top = 8.dp)) } } } } }

@Composable fun NotePage(id: String, nav: Nav, pad: PaddingValues) { val m = Store.db.memos.firstOrNull { it.id == id }; if (m == null) { LaunchedEffect(id) { nav.back() }; return }
    var title by remember(id) { mutableStateOf(m.title) }; var body by remember(id) { mutableStateOf(Rich.of(m.body)) }; val day = m.day.isNotEmpty()
    fun put() { val x = Store.db.memos.firstOrNull { it.id == id } ?: return; val b = body.md().trim(); if (x.title != title.trim() || x.body != b) Memos.change(id) { it.copy(title = title.trim(), body = b, at = System.currentTimeMillis()) } }
    LaunchedEffect(title, body) { delay(700); put() }
    // A page left empty is not kept.
    DisposableEffect(id) { onDispose { put(); Store.db.memos.firstOrNull { it.id == id }?.let { if (Memos.blank(it)) Memos.delete(it) } } }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).imePadding()) { Top(if (day) dayName(LocalDate.parse(m.day)) else "", nav) { if (!day) IcoBtn(if (m.pin) "star-on" else "star", if (m.pin) "Unpin" else "Pin", if (m.pin) Gold else pal.ink) { Memos.change(id) { it.copy(pin = !it.pin) } }
            Menu("ellipsis", "Note options", listOf("Make a task of it" to { put(); nav.add(text = title.ifBlank { Rich.line(body.md()).take(80) }) }, "Delete" to { put(); val x = Store.db.memos.first { it.id == id }; nav.back(); Memos.delete(x) })) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            if (day) { val d = LocalDate.parse(m.day); Txt(fmt(d, "EEEE, d MMMM yyyy"), 24.sp, FontWeight.SemiBold, lh = 30.sp); Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.SpaceBetween) { Moods.forEachIndexed { i, (e, n) -> val on = m.mood == i + 1; Column(Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) pal.ac.copy(alpha = .2f) else Color.Transparent).clickable { Memos.change(id) { it.copy(mood = if (on) 0 else i + 1) } }.padding(horizontal = 9.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(e, 27.sp, lh = 32.sp); Txt(n, 12.sp, c = pal.mut) } } }
                val done = Store.db.todo.count { it.done && it.parent == null && dayOf(it.doneAt) == d }; val f = Store.db.focused[m.day] ?: 0; if (done + f > 0) Txt("${plural(done, "task")} done" + if (f > 0) ", $f minutes of focus" else "", 14.sp, c = pal.mut, m = Modifier.padding(bottom = 10.dp)) }
            else Field(title, { title = it }, "Title", size = 24.sp, w = FontWeight.SemiBold, box = false, one = false)
            RichField(body, { body = it }, if (day) "What happened today?" else "Write here", Modifier.padding(top = 6.dp), 320.dp, box = false)
            if (!day) Row(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(10.dp)) { (listOf("") + listOf("yellow", "green", "sky_blue", "violet", "magenta", "orange")).forEach { k -> Box(Modifier.size(34.dp).clip(CircleShape).background(if (k.isEmpty()) pal.soft else colorOf(k)).clickable(onClickLabel = k.ifEmpty { "No colour" }) { Memos.change(id) { it.copy(color = k) } }, Alignment.Center) { if (m.color == k) Ico("check", 18.dp, if (k.isEmpty()) pal.ink else onColor(colorOf(k))) } } } } } }
