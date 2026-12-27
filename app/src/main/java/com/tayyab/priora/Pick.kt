@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** A sheet from the bottom with a title. */
@Composable fun Sheet(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) =
    ModalBottomSheet(close, Modifier.statusBarsPadding(), sheetState = rememberModalBottomSheetState(true), containerColor = pal.sheet, contentColor = pal.ink, dragHandle = null, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Fit { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(title, 18.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); IcoBtn("x", "Close", on = close) }
            body()
        } }
    }

@Composable fun Option(s: String, on: Boolean, icon: String? = null, tint: Color = pal.ink, dot: Color? = null, sub: String? = null, click: () -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(onClick = click).heightIn(min = 52.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        if (icon != null) Ico(icon, 20.dp, tint); if (dot != null) Box(Modifier.size(12.dp).background(dot, CircleShape))
        Column(Modifier.weight(1f)) { Txt(s, 16.sp, if (on) FontWeight.SemiBold else FontWeight.Normal); if (sub != null) Txt(sub, 13.sp, c = pal.mut) }; if (on) Ico("check", 20.dp)
    }

@Composable fun PickDate(now: LocalDate?, close: () -> Unit, set: (LocalDate?) -> Unit) {
    val st = rememberDatePickerState((now ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(close, { TextButton({ st.selectedDateMillis?.let { set(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }; close() }) { Text("Set") } },
        dismissButton = { TextButton({ set(null); close() }) { Text("No date") } }, colors = DatePickerDefaults.colors(containerColor = pal.sheet)) { DatePicker(st, showModeToggle = false, title = null, headline = null, colors = DatePickerDefaults.colors(containerColor = pal.sheet)) }
}

@Composable fun PickTime(now: LocalTime?, close: () -> Unit, set: (LocalTime?) -> Unit) {
    val n = now ?: LocalTime.of((LocalTime.now().hour + 1) % 24, 0)
    val st = rememberTimePickerState(n.hour, n.minute, DateFormat.is24HourFormat(LocalContext.current))
    AlertDialog(close, { TextButton({ set(LocalTime.of(st.hour, st.minute)); close() }) { Text("Set") } }, dismissButton = { TextButton({ set(null); close() }) { Text("No time") } }, text = { TimePicker(st) }, containerColor = pal.sheet)
}

@Composable fun PickRepeat(rep: String?, due: LocalDate?, close: () -> Unit, set: (String?) -> Unit) {
    val names = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
    val b = rep?.let(Parse::base); var days by remember { mutableStateOf(names.filter { b != null && it in b }.toSet()) }
    var n by remember { mutableStateOf(Regex("every (\\d+) days").matchEntire(b ?: "")?.groupValues?.get(1) ?: "") }
    Sheet("Repeat", close) {
        for (o in listOf(null, "every day", "every weekday", "every week", "every month", "every year")) Option(if (o == null) "Does not repeat" else repText(o) + when (o) { "every week" -> due?.let { " on ${fmt(it, "EEEE")}" } ?: ""; "every month" -> due?.let { " on day ${it.dayOfMonth}" } ?: ""; else -> "" }, b == o) { set(o); close() }
        Txt("On these days", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), Arrangement.SpaceBetween) { names.forEach { d -> val on = d in days
            Box(Modifier.size(42.dp).clip(CircleShape).background(if (on) pal.ac else pal.soft).clickable { days = if (on) days - d else days + d }, Alignment.Center) { Txt(d.take(2).replaceFirstChar(Char::uppercase), 14.sp, FontWeight.Medium, if (on) pal.onAc else pal.ink) } } }
        Txt("Or every few days", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp))
        Field(n, { n = it.filter(Char::isDigit).take(3) }, "Number of days", Modifier.padding(horizontal = 20.dp), opt = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
        Btn("Set repeat", Modifier.fillMaxWidth().padding(20.dp), days.isNotEmpty() || (n.toIntOrNull() ?: 0) > 0) { set(if (days.isNotEmpty()) "every " + names.filter { it in days }.joinToString(", ") else "every ${n.toInt()} days"); close() }
    }
}

@Composable fun PickProject(now: String?, sec: String?, close: () -> Unit, set: (String?, String?) -> Unit) {
    var new by remember { mutableStateOf(false) }
    if (new) { EditProject(null, { new = false }) { set(it, null); close() }; return }
    Sheet("Project", close) {
        Option("Inbox", now == null, "inbox") { set(null, null); close() }
        Store.db.projects.forEach { p ->
            Option(p.name, now == p.id && sec == null, dot = colorOf(p.color)) { set(p.id, null); close() }
            Store.db.sections.filter { it.proj == p.id }.forEach { s -> Box(Modifier.padding(start = 26.dp)) { Option(s.name, sec == s.id) { set(p.id, s.id); close() } } }
        }
        Option("New project", false, "plus") { new = true }
    }
}

@Composable fun EditProject(p: Project?, close: () -> Unit, saved: (String) -> Unit = {}) {
    var name by remember { mutableStateOf(p?.name ?: "") }; var color by remember { mutableStateOf(p?.color ?: Colors.keys.elementAt(Store.db.projects.size * 3 % 12)) }
    Sheet(if (p == null) "New project" else "Edit project", close) {
        Field(name, { name = it }, "Project name", Modifier.padding(horizontal = 20.dp))
        FlowRow(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(10.dp)) { Colors.forEach { (k, c) -> Box(Modifier.size(44.dp).clip(CircleShape).background(c).clickable(onClickLabel = k) { color = k }, Alignment.Center) { if (k == color) Ico("check", 22.dp, onColor(c), label = "$k chosen") } } }
        Btn(if (p == null) "Create project" else "Save", Modifier.fillMaxWidth().padding(horizontal = 20.dp), name.isNotBlank()) {
            val id = if (p == null) Store.addProject(name.trim(), color) else { Store.changeProject(p.id) { it.copy(name = name.trim(), color = color) }; p.id }; close(); saved(id) }
    }
}

@Composable fun AskName(title: String, hint: String, close: () -> Unit, first: String = "", set: (String) -> Unit) { var v by remember { mutableStateOf(first) }
    Sheet(title, close) { Field(v, { v = it }, hint, Modifier.padding(horizontal = 20.dp)); Btn("Save", Modifier.fillMaxWidth().padding(20.dp), v.isNotBlank() || first.isNotEmpty()) { set(v.trim()); close() } } }
@Composable fun Sure(title: String, text: String, yes: String, close: () -> Unit, go: () -> Unit) = AlertDialog(close, { TextButton({ go(); close() }) { Text(yes, color = Prio[0]) } }, dismissButton = { TextButton(close) { Text("Cancel") } }, title = { Text(title) }, text = { Text(text) }, containerColor = pal.sheet)
