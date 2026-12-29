package com.tayyab.priora

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

object Claude {
    /** Hand a message to the Claude app. The user sees it there and sends it. */
    fun ask(c: Context, text: String) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { c.startActivity(Intent(i).setPackage("com.anthropic.claude")) } catch (e: ActivityNotFoundException) {
            c.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Question", text))
            Store.toast = Store.Toast("The Claude app is not on this phone. The question is copied") }
    }
    /** Without Todoist Claude can't see the tasks, so the open ones go along as text. */
    fun list(): String { val now = LocalDate.now(); return "\n\nToday is ${fmt(now, "EEEE d MMMM yyyy")}. My open tasks:\n" + Store.db.todo.filter { !it.done && it.parent == null }.sortedWith(smart).take(80).joinToString("\n") { t ->
        "- ${if (t.meets) "${t.kind}: " else ""}${t.t}" + (t.on()?.let { ", ${fmt(it, "EEE d MMM")}" } ?: "") + (t.clock?.let { " ${clockText(it)}" } ?: "") + (if (t.p < 4) ", priority ${t.p}" else "") + (Store.project(t.proj)?.let { ", ${it.name}" } ?: "") } }
    fun ago(ms: Long): String { val m = (System.currentTimeMillis() - ms) / 60000; return if (ms == 0L) "not yet" else if (m < 1) "just now" else if (m < 60) "${plural(m.toInt(), "minute")} ago" else if (m < 1440) "${plural((m / 60).toInt(), "hour")} ago" else dayIn(dayOf(ms)) }
}

@Composable fun ClaudeView(nav: Nav, pad: PaddingValues) {
    val c = LocalContext.current; val on = Store.connected; var token by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }; var off by remember { mutableStateOf(false) }
    if (off) Sure("Disconnect Todoist?", "Your tasks stay on this phone. Claude will no longer see changes you make here.", "Disconnect", { off = false }) { Store.disconnect() }
    var two by remember { mutableStateOf(false) }; if (two) TwiceSheet { two = false }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        Hero("Claude", if (on) "Tell Claude what you need to do. It writes to your Todoist account, and it appears here." else "Connect once, then say \"meeting with Ali on Friday at 3\" or \"add milk to the groceries\", and it appears here.", pad.calculateTopPadding(), { nav.back() })
        Card {
        if (on) {
            val w = Store.db.queue.size
            Row(Modifier.fillMaxWidth().padding(20.dp).background(pal.soft, RoundedCornerShape(16.dp)).padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(if (Store.syncError == null) Colors["green"]!! else Prio[1], CircleShape))
                Column(Modifier.weight(1f)) { Txt(if (Store.syncing) "Syncing" else if (Store.syncError == null) "Connected" else "Needs attention", 16.sp, FontWeight.SemiBold); Txt(Store.syncError ?: ("Last sync " + Claude.ago(Store.db.lastSync) + if (w > 0) ", $w waiting" else ""), 14.sp, c = pal.mut) }
                IcoBtn("refresh-cw", "Sync now") { Store.sync() } }
        } else {
            @Composable fun step(n: Int, title: String, text: String, body: @Composable () -> Unit = {}) = Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(28.dp).background(pal.ac, CircleShape), Alignment.Center) { Txt("$n", 14.sp, FontWeight.SemiBold, pal.onAc) }; Column(Modifier.weight(1f)) { Txt(title, 16.sp, FontWeight.SemiBold); Txt(text, 15.sp, c = pal.mut); body() } }
            Spacer(Modifier.height(10.dp))
            step(1, "Open Todoist's developer page", "Sign in with your free account and copy the API token there.") { Btn2("Open the page", Modifier.padding(top = 10.dp), "link") { runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://app.todoist.com/app/settings/integrations/developer"))) } } }
            step(2, "Paste the token here", "It is kept encrypted on this phone and is only sent to Todoist.") {
                Field(token, { token = it.trim(); err = null }, "API token", Modifier.padding(top = 10.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Password), look = PasswordVisualTransformation())
                if (err != null) Txt(err!!, 14.sp, c = if (pal.dark) androidx.compose.ui.graphics.Color(0xFFFF7A70) else Prio[0], m = Modifier.padding(top = 8.dp))
                Btn(if (Store.syncing) "Connecting" else "Connect", Modifier.fillMaxWidth().padding(top = 10.dp), token.length > 10 && !Store.syncing) { Store.connect(token) { e -> err = e; if (e == null) { token = ""; Store.toast = Store.Toast("Connected. Your tasks are syncing") } } } }
            step(3, "Turn on Todoist in Claude", "In the Claude app, open Settings, then Connectors, and connect Todoist with the same account. Tasks tagged \"event\", \"appointment\" or \"grocery\" go to the right page here.")
        }
        Head("Ask Claude")
        val t = if (on) "" else Claude.list(); val my = if (on) "Look at my Todoist. " else "Look at my task list below. "
        for ((icon, q, text) in listOf(
            Triple("sun", "Plan my day", "${my}Pick up to five tasks for today from what is overdue, due or without a date, in a sensible order. Ask me before you change anything."),
            Triple("layers", "Break a goal into tasks", if (on) "I want to plan a new project in my Todoist. Ask me what the goal and the deadline are, then suggest tasks with dates and priorities. Add them once I agree." else "I want to plan a project. Ask me what the goal and the deadline are, then suggest tasks with dates and priorities."),
            Triple("calendar-clock", "Clear what is overdue", "${my}Go through what is overdue with me, one at a time, and help me choose: do it, move it or drop it."),
            Triple("list-checks", "Review my week", "${my}Tell me what moved forward this week, what is stuck, and the three things that matter most next week.")))
            Row(Modifier.fillMaxWidth().clickable { Claude.ask(c, text + if (q.startsWith("Break")) "" else t) }.heightIn(min = 56.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Ico(icon, 21.dp); Txt(q, 16.sp, m = Modifier.weight(1f)); Ico("chevron-right", 18.dp, pal.mut) }
        Txt(if (on) "The question opens in the Claude app. You send it from there." else "The question opens in the Claude app with a copy of your open tasks. You send it from there.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
        Lnk("Find duplicates", Modifier.padding(start = 12.dp)) { two = true }
        if (on) Lnk("Disconnect Todoist", Modifier.padding(start = 12.dp), pal.mut) { off = true }
        }
        Spacer(Modifier.height(pad.calculateBottomPadding()))
    }
}
