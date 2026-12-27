@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/** What the + button starts from. */
class Draft(val text: String = "", val due: LocalDate? = null, val time: LocalTime? = null, val proj: String? = null, val sec: String? = null, val kind: String? = null)

/** Type a task the way it is said. The parts that are understood light up, and the chips show the result. */
@Composable fun QuickAdd(d: Draft, again: (Draft) -> Unit, done: () -> Unit) {
    var s by remember { mutableStateOf(d.text) }; var note by remember { mutableStateOf("") }
    // A choice made with a chip wins over what the text says.
    var due by remember { mutableStateOf(d.due) }; var time by remember { mutableStateOf(d.time) }; var p by remember { mutableStateOf<Int?>(null) }; var rep by remember { mutableStateOf<String?>(null) }
    var proj by remember { mutableStateOf(d.proj) }; var sec by remember { mutableStateOf(d.sec) }; var picked by remember { mutableStateOf(d.proj != null) }; var rem by remember { mutableStateOf<Int?>(0) }; var pick by remember { mutableStateOf("") }
    var kindSet by remember { mutableStateOf(d.kind) }; var place by remember { mutableStateOf("") }; var dur by remember { mutableIntStateOf(30) }; var tags by remember { mutableStateOf(emptyList<String>()) }
    val db = Store.db; val x = remember(s, db.projects) { Parse.line(s, projects = db.projects.map { it.name }) }
    // The words "appointment" and "meeting" choose the kind, until one is tapped.
    val kind = kindSet ?: if (Regex("(?i)\\bappointment\\b").containsMatchIn(s)) "appointment" else if (Regex("(?i)\\b(meeting|event)\\b").containsMatchIn(s)) "event" else "task"; val meets = kind != "task"
    val fDue = x.due ?: due ?: if (time != null || rep != null || meets) LocalDate.now() else null; val fTime = x.time ?: time; val fP = p ?: x.p ?: 4; val fRep = x.rep ?: rep
    val named = x.project?.let { n -> db.projects.firstOrNull { it.name.equals(n, true) || it.name.replace(" ", "").equals(n, true) } }
    val f = remember { FocusRequester() }; val tint = if (pal.dark) Color(0xFF7DB8FF) else Color(0xFF1F5FE0)
    // Closing by accident must not lose what was typed.
    val close = { done(); if (s.isNotBlank()) Store.toast = Store.Toast("Closed without adding") { again(Draft(s, due, time, proj, sec, kindSet)) } }
    fun save() { if (x.title.isBlank()) return
        val pr = if (x.project != null) named?.id ?: if (x.project.equals("inbox", true)) null else Store.addProject(x.project, Colors.keys.elementAt(db.projects.size * 3 % 12)) else proj
        Store.add(Task(Store.id(), x.title, note.trim(), fP, pr, if (x.project == null || pr == proj) sec else null, null, (x.labels + tags).distinct(), fDue?.toString(), if (fDue != null) fTime?.toString()?.take(5) else null, fRep, dur, rem, kind = kind, place = if (meets) place else "", at = System.currentTimeMillis(), order = (db.tasks.maxOfOrNull { it.order } ?: 0) + 1))
        s = ""; note = ""; place = ""; Store.toast = Store.Toast("Added" + (fDue?.let { " for ${dayName(it).let { n -> if (n == "Today" || n == "Tomorrow") n.lowercase() else n }}" } ?: "")) }

    ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(true), containerColor = pal.sheet, contentColor = pal.ink, dragHandle = null, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        LaunchedEffect(Unit) { delay(120); runCatching { f.requestFocus() } }
        Fit { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 18.dp, bottom = 14.dp)) {
            FlowRow(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Kinds.forEach { (k, n, i) -> Chip(n, k == kind, i) { kindSet = k } } }
            Field(s, { v -> if ('\n' in v) save() else s = v }, if (kind == "task") "Call Ali tomorrow 5pm p1 #Work" else if (kind == "event") "Team meeting Friday 3pm" else "Dentist 5 Jan 11am", Modifier.padding(horizontal = 20.dp).focusRequester(f), 20.sp, FontWeight.Medium, box = false, one = false,
                opt = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), act = KeyboardActions(onDone = { save() }),
                look = VisualTransformation { t -> TransformedText(buildAnnotatedString { append(t.text); x.spans.forEach { if (it.last < t.text.length) addStyle(SpanStyle(tint, background = tint.copy(alpha = .13f)), it.first, it.last + 1) } }, OffsetMapping.Identity) })
            Field(note, { note = it }, "Add a description", Modifier.padding(horizontal = 20.dp, vertical = 4.dp), 15.sp, one = false)
            FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
                Chip(fDue?.let(::dayName) ?: "Date", fDue != null, "calendar") { pick = "date" }
                Chip(fTime?.let(::clockText) ?: "Time", fTime != null, "clock") { pick = "time" }
                if (meets) { Chip(lenText(dur), true, "timer") { pick = "dur" }; Chip(place.ifEmpty { "Place" }, place.isNotEmpty(), "map-pin") { pick = "place" } }
                Chip(if (fP == 4) "Priority" else prioText(fP) + " priority", fP < 4, "flag", if (fP < 4) Prio[fP - 1] else null) { pick = "prio" }
                Chip(x.project?.let { named?.name ?: "New: $it" } ?: Store.project(proj)?.let { q -> q.name + (db.sections.firstOrNull { it.id == sec }?.let { " / ${it.name}" } ?: "") } ?: "Inbox", x.project != null || picked && proj != null, "folder") { pick = "proj" }
                Chip(fRep?.let(::repText) ?: "Repeat", fRep != null, "repeat") { pick = "rep" }
                if (fTime != null) Chip(remText(rem), rem != null, "bell") { pick = "rem" }
                Chip((x.labels + tags).distinct().joinToString(", ").ifEmpty { "Tags" }, x.labels.isNotEmpty() || tags.isNotEmpty(), "tag") { pick = "tags" }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), Arrangement.spacedBy(10.dp)) { Btn2("Close", on = close); Btn("Add $kind", Modifier.weight(1f), x.title.isNotBlank()) { save() } }
        } }
    }
    val end = { pick = "" }
    when (pick) {
        "date" -> PickDate(fDue, end) { due = it; if (it == null) { time = null; rep = null } }; "time" -> PickTime(fTime, end) { time = it }; "prio" -> PickPrio(fP, end) { p = it }
        "proj" -> PickProject(proj, sec, end) { a, b -> proj = a; sec = b; picked = true }; "rep" -> PickRepeat(fRep, fDue, end) { rep = it }; "rem" -> PickRem(rem, end) { rem = it }
        "dur" -> PickLen(dur, end) { dur = it }; "place" -> AskName("Place", "Address, room or link", end) { place = it }; "tags" -> PickTags(tags, end) { tags = it }
    }
}

@Composable fun PickPrio(p: Int, close: () -> Unit, set: (Int) -> Unit) = Sheet("Priority", close) { listOf("Do it first", "Do it soon", "When there is time", "").forEachIndexed { i, s -> Option(if (i == 3) "No priority" else prioText(i + 1), p == i + 1, "flag", Prio[i], sub = s.ifEmpty { null }) { set(i + 1); close() } } }
@Composable fun PickRem(r: Int?, close: () -> Unit, set: (Int?) -> Unit) = Sheet("Reminder", close) { listOf(null, 0, 5, 10, 15, 30, 60, 1440).forEach { v -> Option(remText(v), r == v, if (v == null) null else "bell") { set(v); close() } } }

@Composable fun PickLen(n: Int, close: () -> Unit, set: (Int) -> Unit) = Sheet("Length", close) { listOf(15, 30, 45, 60, 90, 120, 180, 240, 480).forEach { v -> Option(lenText(v), n == v) { set(v); close() } } }
@Composable fun PickTags(now: List<String>, close: () -> Unit, set: (List<String>) -> Unit) { var new by remember { mutableStateOf("") }; val all = (Store.db.todo.flatMap { it.labels } + now).distinct().sorted()
    Sheet("Tags", close) { all.forEach { l -> Option(l, l in now, "tag") { set(if (l in now) now - l else now + l) } }
        Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Field(new, { new = it.replace(" ", "_").trimStart('@') }, "New tag", Modifier.weight(1f)); IcoBtn("plus", "Add tag") { if (new.isNotBlank()) { set((now + new).distinct()); new = "" } } } } }

@Composable fun TaskView(id: String, nav: Nav, pad: PaddingValues) {
    val t = Store.task(id); if (t == null) { LaunchedEffect(id) { nav.back() }; return }
    val c = LocalContext.current; var title by remember(id) { mutableStateOf(t.t) }; var note by remember(id) { mutableStateOf(t.note) }; var step by remember(id) { mutableStateOf("") }; var pick by remember { mutableStateOf("") }
    val key = LocalDate.now().toString(); val p = Store.project(t.proj); val steps = Store.steps(id)
    // Text is saved a moment after typing stops, and when the screen closes.
    val put = { if (title.isNotBlank()) Store.change(id) { it.copy(t = title.trim(), note = note.trim()) } }
    LaunchedEffect(title, note) { if (title.trim() != t.t || note.trim() != t.note) { delay(700); put() } }
    DisposableEffect(id) { onDispose { if (Store.task(id) != null) put() } }
    fun ch(f: (Task) -> Task) = Store.change(id, f)
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).imePadding()) {
        Top(Store.task(t.parent)?.t ?: "", nav) {
            Menu("ellipsis", "Task options", listOfNotNull(("Focus on this" to { Focus.start("Focus", id); nav.tab("focus"); nav.focusTab = "Focus" }).takeIf { !t.done && !t.meets }, "Duplicate" to { val n = Store.id(); Store.add(t.copy(id = n, t = "$title copy", done = false, hist = false, at = System.currentTimeMillis())); steps.forEach { Store.add(it.copy(id = Store.id(), parent = n, done = false)) }; nav.back(); Store.toast = Store.Toast("Duplicated") },
                "Ask Claude about it" to { Claude.ask(c, "Help me with this task: \"$title\"." + (if (note.isBlank()) "" else " Notes: $note.") + " Break it into small steps" + if (Store.connected) " and add them as subtasks in my Todoist." else ".") },
                "Delete ${t.kind}" to { nav.back(); Store.delete(id) }))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.padding(start = 8.dp, end = 20.dp), verticalAlignment = Alignment.Top) {
                if (t.meets) Box(Modifier.size(44.dp), Alignment.Center) { Box(Modifier.size(30.dp).background(taskColor(t), RoundedCornerShape(9.dp)), Alignment.Center) { Ico(Kinds.first { it.first == t.kind }.third, 18.dp, onColor(taskColor(t))) } }
                else Tick(t.done, Prio[t.p - 1], if (t.done) "Reopen" else "Complete", 26.dp) { put(); if (t.done) { if (!t.hist) Store.reopen(id) } else { Store.complete(id); if (t.rep == null) nav.back() } }
                Field(title, { title = it }, "Task name", Modifier.padding(start = 4.dp), 22.sp, FontWeight.SemiBold, box = false, one = false) }
            Field(note, { note = it }, "Add a description", Modifier.padding(horizontal = 20.dp, vertical = 8.dp), one = false)
            Rule(Modifier.padding(top = 8.dp))
            @Composable fun line(icon: String, label: String, value: String, on: Boolean, tint: Color = pal.ink, click: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = click).heightIn(min = 52.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Ico(icon, 21.dp, if (on) tint else pal.mut); Txt(label, 16.sp, c = pal.mut, m = Modifier.width(92.dp)); Txt(value, 16.sp, if (on) FontWeight.Medium else FontWeight.Normal, if (on) pal.ink else pal.mut, Modifier.weight(1f), 2) }
            if (!t.hist) {
                if (t.parent == null) Kinds.first { it.first == t.kind }.let { line(it.third, "Type", it.second, true) { pick = "kind" } }
                if (!t.meets) line("sun", "My day", if (t.day == key || t.due == key) "In today's list" else "Add to today", t.day == key || t.due == key) { if (t.due != key) ch { it.copy(day = if (it.day == key) null else key) } }
                line("calendar", "Date", t.date?.let { dayName(it) + if (dayName(it).any(Char::isDigit)) "" else ", ${fmt(it, "d MMM")}" } ?: "Set a date", t.due != null) { pick = "date" }
                line("clock", "Time", t.clock?.let(::clockText) ?: "Set a time", t.time != null) { pick = "time" }
                if (t.meets) line("map-pin", "Place", t.place.ifEmpty { "Add a place" }, t.place.isNotEmpty()) { pick = "place" }
                if (t.time != null) { line("bell", "Reminder", remText(t.rem), t.rem != null) { pick = "rem" }; line("timer", "Length", lenText(t.dur), true) { pick = "dur" } }
                line("repeat", "Repeat", t.rep?.let(::repText) ?: "Does not repeat", t.rep != null) { pick = "rep" }
                line("flag", "Priority", prioText(t.p), t.p < 4, Prio[t.p - 1]) { pick = "prio" }
                if (t.parent == null) line("folder", "Project", (p?.name ?: "Inbox") + (Store.db.sections.firstOrNull { it.id == t.sec }?.let { " / ${it.name}" } ?: ""), true, p?.let { colorOf(it.color) } ?: pal.ink) { pick = "proj" }
                line("tag", "Tags", t.labels.joinToString(", ").ifEmpty { "Add tags" }, t.labels.isNotEmpty()) { pick = "tags" }
            }
            if (t.parent == null && !t.hist) {
                Rule(Modifier.padding(top = 6.dp)); Head("Steps", null) { if (steps.isNotEmpty()) Txt("${steps.count { it.done }} of ${steps.size}", 14.sp, c = pal.mut, m = Modifier.padding(end = 8.dp)) }
                steps.forEach { key(it.id) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { Plain(it, nav, showProject = false) }; IcoBtn("x", "Delete step ${it.t}", pal.mut, Modifier.padding(end = 8.dp)) { Store.delete(it.id) } } } }
                val addStep = { if (step.isNotBlank()) { val now = System.currentTimeMillis(); Store.add(Task(Store.id(), step.trim(), proj = t.proj, sec = t.sec, parent = id, at = now, order = (steps.maxOfOrNull { it.order } ?: 0) + 1)); step = "" } }
                Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) { Field(step, { step = it }, "Add a step", Modifier.weight(1f), opt = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), act = KeyboardActions(onDone = { addStep() })); IcoBtn("plus", "Add step") { addStep() } }
            }
            Txt("Added ${dayName(dayOf(t.at))}" + if (t.done) ", done ${dayName(dayOf(t.doneAt))}" else "", 13.sp, c = pal.mut, m = Modifier.padding(20.dp)); Spacer(Modifier.height(pad.calculateBottomPadding()))
        }
    }
    val end = { pick = "" }
    when (pick) {
        "date" -> PickDate(t.date, end) { d -> ch { if (d == null) it.copy(due = null, time = null, rep = null) else it.copy(due = d.toString()) } }
        "time" -> PickTime(t.clock, end) { x -> ch { it.copy(time = x?.toString()?.take(5), due = it.due ?: if (x != null) key else null) } }
        "prio" -> PickPrio(t.p, end) { n -> ch { it.copy(p = n) } }; "rem" -> PickRem(t.rem, end) { n -> ch { it.copy(rem = n) } }
        "rep" -> PickRepeat(t.rep, t.date, end) { r -> ch { it.copy(rep = r, due = it.due ?: if (r != null) key else null) } }
        "proj" -> PickProject(t.proj, t.sec, end) { a, b -> ch { it.copy(proj = a, sec = b) } }
        "dur" -> PickLen(t.dur, end) { n -> ch { it.copy(dur = n) } }; "tags" -> PickTags(t.labels, end) { l -> ch { it.copy(labels = l) } }
        "place" -> AskName("Place", "Address, room or link", end, t.place) { x -> ch { it.copy(place = x) } }
        "kind" -> Sheet("Type", end) { Kinds.forEach { (k, n, i) -> Option(n, k == t.kind, i) { ch { it.copy(kind = k, due = it.due ?: if (k != "task") key else null) }; end() } } }
    }
}
