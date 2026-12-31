package com.tayyab.priora

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** Ask for notifications, or open the phone's settings when Android no longer asks. */
@Composable fun rememberNotify(settings: Boolean = true, then: () -> Unit = {}): () -> Unit {
    val c = LocalContext.current; val l = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> resumes++; if (ok) Alarms.plan() else if (settings) runCatching { c.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)) }; then() }
    return { if (Build.VERSION.SDK_INT >= 33 && !Alarms.allowed(c)) l.launch(Manifest.permission.POST_NOTIFICATIONS) else then() }
}

@Composable fun Me(nav: Nav, pad: PaddingValues) {
    val db = Store.db; val c = LocalContext.current; val now = LocalDate.now(); var name by remember { mutableStateOf(db.name) }
    val done = db.todo.filter { it.done && it.parent == null }.groupingBy { dayOf(it.doneAt) }.eachCount()
    var streak = 0; run { var d = if ((done[now] ?: 0) >= db.goal) now else now.minusDays(1); while ((done[d] ?: 0) >= db.goal) { streak++; d = d.minusDays(1) } }
    val cal = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) Store.edit { it.copy(phoneCal = true) } else runCatching { c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${c.packageName}"))) } }
    var mine by remember { mutableStateOf(false) }; if (mine) MyDaySheet { mine = false }
    var cals by remember { mutableStateOf(false) }; if (cals) PickCals { cals = false }
    val notify = rememberNotify(); val ok = remember(resumes) { Alarms.allowed(c) }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState()).imePadding()) {
        Top("Settings", nav)
        val n = done[now] ?: 0
        Txt("$n of ${db.goal} done today", 28.sp, FontWeight.SemiBold, m = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)); Txt(if (streak > 0) "${plural(streak, "day")} in a row at your goal" else "Reach your goal today to start a streak", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        val days = (6L downTo 0L).map { now.minusDays(it) }; val max = maxOf(db.goal, days.maxOf { done[it] ?: 0 }, 1)
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), Arrangement.spacedBy(8.dp)) { days.forEach { d -> val v = done[d] ?: 0; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(110.dp).fillMaxWidth(), Alignment.BottomCenter) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (v > 0) "$v" else "", 14.sp, FontWeight.Medium); Box(Modifier.padding(top = 4.dp).fillMaxWidth().height((80 * v / max).dp.coerceAtLeast(4.dp)).background(if (v >= db.goal) Colors["green"]!! else if (v > 0) Colors["sky_blue"]!! else pal.line, RoundedCornerShape(6.dp))) } }
            Txt(fmt(d, "EEE"), 13.sp, c = pal.mut, m = Modifier.padding(top = 6.dp)) } } }
        @Composable fun row(title: String, sub: String?, click: (() -> Unit)? = null, right: @Composable () -> Unit = {}) = Row(Modifier.fillMaxWidth().then(if (click != null) Modifier.clickable(onClick = click) else Modifier).heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(title, 16.sp); if (sub != null) Txt(sub, 13.sp, c = pal.mut) }; right() }
        @Composable fun sw(v: Boolean, f: (Boolean) -> Unit) = Onoff(v, f)
        row("Daily goal", "Tasks you want to finish each day") { Row(verticalAlignment = Alignment.CenterVertically) { Lnk("−") { Store.edit { it.copy(goal = maxOf(1, it.goal - 1)) } }; Txt("${db.goal}", 17.sp, FontWeight.SemiBold); Lnk("+") { Store.edit { it.copy(goal = minOf(50, it.goal + 1)) } } } }
        row("Completed tasks", null, { nav.go("list", "done") }) { Ico("chevron-right", 18.dp, pal.mut) }
        row("Theme", db.theme + if (db.mode == "Auto") "" else ", ${db.mode.lowercase()}", { nav.go("themes") }) { Ico("chevron-right", 18.dp, pal.mut) }
        row("What My Day shows", (MyDay.Views.first { it.first == MyDay.view }.second) + ", by ${MyDay.sort.lowercase()}, " + (if (MyDay.flat) "as a list" else "as cards"), { mine = true }) { Ico("chevron-right", 18.dp, pal.mut) }
        Rule(Modifier.padding(top = 8.dp)); Head("Reminders")
        if (!ok) row("Notifications are off", "Reminders can't ring until you allow them") { Btn2("Allow", on = notify) }
        row("Task reminders", "Ring at the time of a task") { sw(db.reminders) { v -> Store.edit { it.copy(reminders = v) }; if (v) notify() } }
        row("Next task in notifications", "Its countdown stays there, to the second") { sw(db.pinNext) { v -> Store.edit { it.copy(pinNext = v) }; if (v) notify() } }
        row("Keep ringing", "A reminder rings until you answer it") { sw(db.insist) { v -> Store.edit { it.copy(insist = v) } } }
        row("Morning plan", "What is due today, at 8:00 AM") { sw(db.morning) { v -> Store.edit { it.copy(morning = v) }; if (v) notify() } }
        row("Evening review", "What is done and what is left, at 9:00 PM") { sw(db.evening) { v -> Store.edit { it.copy(evening = v) }; if (v) notify() } }
        row("Voice typing", if (db.voice == "ur-PK") "Urdu. Tap for English" else "English and Roman Urdu. Tap for Urdu", { Store.edit { it.copy(voice = if (it.voice == "ur-PK") "en-PK" else "ur-PK") } }) { Ico("mic", 20.dp, pal.mut) }
        row("Phone calendar", "Show Google and other calendars here", { if (db.phoneCal && PhoneCalendar.allowed(c)) Store.edit { it.copy(phoneCal = false) } else cal.launch(Manifest.permission.READ_CALENDAR) }) { sw(db.phoneCal && PhoneCalendar.allowed(c)) { v -> if (v) cal.launch(Manifest.permission.READ_CALENDAR) else Store.edit { it.copy(phoneCal = false) } } }
        if (db.phoneCal && PhoneCalendar.allowed(c)) row("Calendars to show", db.cals?.let { "${it.size} chosen" } ?: "All accounts", { cals = true }) { Ico("chevron-right", 18.dp, pal.mut) }
        Rule(Modifier.padding(top = 8.dp)); Head("Your name"); Field(name, { v -> name = v; Store.edit { it.copy(name = v.trim()) } }, "Name", Modifier.padding(horizontal = 20.dp))
        Txt("TAYNUM 3.4.3. Prepared by Tayyab Shoukat. Works with Todoist but is not made by Todoist or Anthropic.", 13.sp, c = pal.mut, m = Modifier.padding(20.dp)); Spacer(Modifier.height(pad.calculateBottomPadding()))
    }
}

@Composable fun Onoff(v: Boolean, f: (Boolean) -> Unit) = Switch(v, f, colors = SwitchDefaults.colors(checkedTrackColor = pal.ac, checkedThumbColor = pal.onAc, uncheckedTrackColor = pal.soft, uncheckedBorderColor = pal.mut, uncheckedThumbColor = pal.mut))

@Composable fun Backup(nav: Nav, pad: PaddingValues) { val db = Store.db; val c = LocalContext.current; val now = LocalDate.now(); var ask by remember { mutableStateOf<LocalDate?>(null) }
    val sc = rememberCoroutineScope(); var busy by remember { mutableStateOf("") }
    val out = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { u -> if (u != null) sc.launch { busy = "Saving. Large books and videos take a while"; val ok = withContext(Dispatchers.IO) { runCatching { Store.pack(c.contentResolver.openOutputStream(u)!!) }.isSuccess }; busy = ""; if (ok) more { it.copy(saved = System.currentTimeMillis()) }; Store.toast = Store.Toast(if (ok) "Backup saved" else "The backup could not be saved") } }
    val inn = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) sc.launch { busy = "Bringing everything back"; val ok = withContext(Dispatchers.IO) { runCatching { c.contentResolver.openInputStream(u)!!.use { Store.unpack(it) } }.getOrDefault(false) }; busy = ""; Store.toast = Store.Toast(if (ok) "Backup restored" else "This file is not a TAYNUM backup") } }
    ask?.let { d -> Sure("Bring back ${dayName(d)}?", "What was there that day and is missing now comes back. Nothing you have now is removed.", "Bring back", { ask = null }) { Store.toast = Store.Toast(if (Store.copy(d)) "Brought back" else "That copy could not be read") } }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState())) { Top("Backup and restore", nav)
        Txt("One file with everything: tasks, notes, family, papers, photos, recordings and books. Save it to Google Drive, so that it is there when the phone is not. Your PIN is not in it, and anyone who has the file can read it.", 16.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { Btn2("Save backup", Modifier.weight(1f), "download") { if (busy.isEmpty()) out.launch("TAYNUM backup $now.zip") }; Btn2("Restore", Modifier.weight(1f), "upload") { if (busy.isEmpty()) inn.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json", "text/*", "application/octet-stream")) } }
        if (busy.isNotEmpty()) Txt(busy, 15.sp, FontWeight.Medium, pal.ac, Modifier.padding(horizontal = 20.dp)) else if (db.more.saved > 0) Txt("Last saved ${dayIn(dayOf(db.more.saved))}", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp))
        AutoCard()
        Head("Daily copies"); Txt("Kept on this phone by itself, for a week, without photos. They go when the app is removed.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp))
        val l = remember { Store.copies() }; if (l.isEmpty()) Txt("The first copy is made tomorrow.", 15.sp, m = Modifier.padding(20.dp)); l.forEach { d -> Row(Modifier.fillMaxWidth().clickable { ask = d }.heightIn(min = 54.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) { Txt(dayName(d), 16.sp, m = Modifier.weight(1f)); Txt("Bring back", 14.sp, FontWeight.SemiBold, pal.ac) } }
        Spacer(Modifier.height(pad.calculateBottomPadding())) } }
