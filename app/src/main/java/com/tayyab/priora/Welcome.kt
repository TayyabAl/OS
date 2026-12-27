package com.tayyab.priora

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate

private val Ink = Color(0xFF141414)
private class B(val col: Int, val row: Int, val h: Int, val c: String, val t: String, val s: String, val done: Boolean = false)
/** A piece of someone's week: three days, tall blocks for long work. */
private val week = listOf(B(0, 0, 2, "red", "Board review", "10:00", true), B(0, 2, 1, "yellow", "Pay rent", "Today", true), B(0, 3, 3, "sky_blue", "Write the proposal", "2:00 to 5:00"),
    B(1, 0, 1, "violet", "Gym", "7:00"), B(1, 1, 3, "mint_green", "Site visit with Ali", "11:00"), B(1, 4, 2, "orange", "Call the bank", "4:30"),
    B(2, 0, 3, "yellow", "Plan the launch", "9:00"), B(2, 3, 1, "magenta", "Dentist", "1:00"), B(2, 4, 2, "red", "Dinner, family", "8:00"))

/** 0 is the dark first page, 1 the page with the name. */
var step by mutableIntStateOf(0)

@Composable fun Welcome() {
    BackHandler(step > 0) { step = 0 }
    AnimatedContent(step, label = "welcome") { if (it == 0) First { step = 1 } else Setup() }
}

@Composable private fun First(next: () -> Unit) = Column(Modifier.fillMaxSize().background(Ink)) {
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().statusBarsPadding().clipToBounds().clearAndSetSemantics {}) {
        val gap = 8.dp; val w = (maxWidth - 12.dp * 2 - gap * 2) / 3; val h = (maxHeight + 4.dp) / 6
        week.forEachIndexed { i, b ->
            val a = remember { Animatable(0f) }; LaunchedEffect(Unit) { delay(60L + i * 55L); a.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
            val c = colorOf(b.c); val f = onColor(c)
            Column(Modifier.offset(12.dp + (w + gap) * b.col, h * b.row + 4.dp + 36.dp * (1 - a.value)).alpha(a.value).size(w, h * b.h - gap).background(c, RoundedCornerShape(16.dp)).padding(12.dp)) {
                Txt(b.t, 15.sp, FontWeight.SemiBold, f, max = if (b.h == 1) 1 else 3, lh = 18.sp, strike = b.done); Txt(b.s, 13.sp, c = f.copy(alpha = .8f), max = 1)
                if (b.done && b.h > 1) { Spacer(Modifier.weight(1f)); Box(Modifier.size(26.dp).background(f, CircleShape), Alignment.Center) { Ico("check", 16.dp, c) } }
            }
        }
    }
    Column(Modifier.background(Ink).padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 20.dp).navigationBarsPadding()) {
        Txt("Priora", 44.sp, FontWeight.SemiBold, Color.White, lh = 48.sp)
        Txt("Every task, project and meeting in one calm place. Type it once, and it lands on the right day.", 17.sp, c = Color(0xFFB9B9BF), m = Modifier.padding(top = 8.dp, bottom = 24.dp), lh = 24.sp)
        Btn("Get started", Modifier.fillMaxWidth(), bg = Color.White, fg = Ink, on = next)
    }
}

@Composable private fun Setup() {
    var name by remember { mutableStateOf("") }; var sample by remember { mutableStateOf(false) }
    val go = rememberNotify(false) { val s = sample; Store.edit { d -> (if (s) samples(d) else d).copy(name = name.trim(), welcomed = true) } }
    Column(Modifier.fillMaxSize().background(pal.bg).statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Txt("What should we call you?", 30.sp, FontWeight.SemiBold, m = Modifier.padding(top = 36.dp, bottom = 20.dp), lh = 35.sp); Field(name, { name = it }, "Your name")
        for ((i, a, b) in listOf(Triple("notebook-pen", "Type it as you say it", "\"Call Ali tomorrow 5pm p1\" or \"Ali ko call kal 5 baje\""), Triple("bell", "Reminders that ring", "Even without internet. Android will ask you to allow them."), Triple("sparkles", "Claude can add tasks", "Connect it later from the Claude tab. It is free.")))
            Row(Modifier.padding(top = 24.dp), Arrangement.spacedBy(16.dp)) { Ico(i, 24.dp); Column { Txt(a, 16.sp, FontWeight.SemiBold); Txt(b, 15.sp, c = pal.mut) } }
        Txt("Pick your look", 16.sp, FontWeight.SemiBold, m = Modifier.padding(top = 28.dp, bottom = 12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) { Themes.forEach { Mini(it, 168.dp, Modifier.width(138.dp)) } }
        Btn("Start", Modifier.fillMaxWidth().padding(top = 28.dp)) { sample = false; go() }; Btn2("Look around with sample tasks", Modifier.fillMaxWidth().padding(top = 10.dp)) { sample = true; go() }
    }
}

private fun samples(d: Db): Db {
    val n = LocalDate.now(); val at = System.currentTimeMillis()
    val p = listOf(Project("s-w", "Work", "red", 1, sample = true), Project("s-h", "House", "sky_blue", 2, sample = true), Project("s-l", "Product launch", "yellow", 3, sample = true), Project("s-f", "Health", "mint_green", 4, sample = true))
    val s = listOf(Section("s-1", "To do", "s-l", 1), Section("s-2", "Doing", "s-l", 2), Section("s-3", "Review", "s-l", 3)); var o = 0L
    fun t(id: String, x: String, p: Int, pr: String?, day: Int?, time: String? = null, rep: String? = null, sec: String? = null, dur: Int = 30, l: List<String> = emptyList(), par: String? = null, done: Boolean = false, note: String = "", k: String = "task", pl: String = "") =
        Task("s-t$id", x, note, p, pr, sec, par, l, day?.let { n.plusDays(it.toLong()).toString() }, time, rep, dur, 10, null, done, if (done) at - o * 3_600_000L % 80_000_000L else 0, at, ++o, sample = true, kind = k, place = pl)
    return d.copy(projects = d.projects + p, sections = d.sections + s, tasks = d.tasks + listOf(
        t("1", "Send the client proposal", 1, "s-w", 0, "15:00", dur = 60, l = listOf("computer"), note = "Use the new price list."), t("2", "Check the numbers", 4, "s-w", null, par = "s-t1", done = true), t("3", "Export as PDF", 4, "s-w", null, par = "s-t1"),
        t("4", "Team stand-up", 3, "s-w", if (n.dayOfWeek.value > 5) 8 - n.dayOfWeek.value else 0, "10:00", "every weekday", k = "event"), t("5", "Walk 30 minutes", 4, "s-f", 0, "18:30", "every day"), t("6", "Pay the electricity bill", 1, "s-h", -1), t("7", "Buy groceries", 3, "s-h", 0, l = listOf("errands")),
        t("8", "Meet Ali about the site", 2, "s-w", 1, "11:00", dur = 90, k = "event", pl = "Blue Area, Islamabad"), t("9", "Dentist", 2, "s-f", 3, "13:00", dur = 45, l = listOf("errands"), k = "appointment", pl = "Clinic, first floor"), t("10", "Write the launch page", 1, "s-l", 2, "09:30", sec = "s-2", dur = 120), t("11", "Choose three photos", 3, "s-l", 4, sec = "s-1"),
        t("12", "Price list check", 2, "s-l", 1, sec = "s-3"), t("13", "Invite the first ten customers", 2, "s-l", 5, sec = "s-1", l = listOf("phone")), t("14", "Renew the car insurance", 2, "s-h", 6), t("15", "Read about SQL window functions", 4, null, null), t("16", "Call the plumber", 3, null, null, l = listOf("phone")),
        t("17", "Book the venue", 2, "s-l", 0, done = true, sec = "s-3"), t("18", "Weekly report", 2, "s-w", 4, "16:00", "every week", dur = 60)) + listOf("Milk" to "2 l", "Eggs" to "1 dozen", "Potatoes" to "2 kg", "Tomatoes" to "1 kg", "Bread" to "", "Chicken" to "1 kg", "Basmati rice" to "5 kg", "Dish soap" to "").mapIndexed { i, (n, q) -> Task("s-g$i", n, q, kind = "grocery", rem = null, at = at, order = i.toLong(), sample = true) })
}
