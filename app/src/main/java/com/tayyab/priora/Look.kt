package com.tayyab.priora

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class Pal(val bg: Color, val ink: Color, val mut: Color, val line: Color, val soft: Color, val sheet: Color, val onInk: Color, val dark: Boolean)
private val Day = Pal(Color(0xFFFFFFFF), Color(0xFF141414), Color(0xFF6A6A70), Color(0xFFEBEBED), Color(0xFFF4F4F5), Color(0xFFFFFFFF), Color.White, false)
private val Night = Pal(Color(0xFF121213), Color(0xFFF3F3F4), Color(0xFFA1A1A8), Color(0xFF29292C), Color(0xFF1E1E20), Color(0xFF1A1A1C), Color(0xFF141414), true)
val LocalPal = staticCompositionLocalOf { Day }
val pal: Pal @Composable get() = LocalPal.current

val Geist = FontFamily(Font(R.font.geist_regular, FontWeight.Normal), Font(R.font.geist_medium, FontWeight.Medium), Font(R.font.geist_semibold, FontWeight.SemiBold))

/** Todoist's colour names, so a project has the same colour here and there. */
val Colors = linkedMapOf(
    "red" to Color(0xFFF2503B), "orange" to Color(0xFFFF8A1F), "yellow" to Color(0xFFF5C518), "lime_green" to Color(0xFF8CC63E), "green" to Color(0xFF22A565),
    "teal" to Color(0xFF12A5A0), "sky_blue" to Color(0xFF3BA7FF), "blue" to Color(0xFF3569F0), "violet" to Color(0xFF8E6BFF), "magenta" to Color(0xFFE85BB4),
    "salmon" to Color(0xFFFF7E6B), "taupe" to Color(0xFFB39B82), "berry_red" to Color(0xFFC2185B), "olive_green" to Color(0xFF9BA52A), "mint_green" to Color(0xFF4CCBA0),
    "light_blue" to Color(0xFF7DB8E8), "grape" to Color(0xFF7A3FE0), "lavender" to Color(0xFFC79BEF), "grey" to Color(0xFF9A9AA0), "charcoal" to Color(0xFF6B6B72),
)
fun colorOf(name: String?) = Colors[name] ?: Color(0xFF9A9AA0)
@Composable fun taskColor(t: Task) = if (t.proj == null) (if (pal.dark) Color(0xFF7D7D85) else Color(0xFFB4B4BA)) else colorOf(Store.project(t.proj)?.color)
val Prio = listOf(Color(0xFFE5352B), Color(0xFFF08A00), Color(0xFF2F6FED), Color(0xFF9A9AA0))
/** Text that stays readable on any project colour. */
fun onColor(c: Color) = if (0.299f * c.red + 0.587f * c.green + 0.114f * c.blue > 0.52f) Color(0xFF141414) else Color.White

@Composable fun Look(content: @Composable () -> Unit) {
    val p = if (isSystemInDarkTheme()) Night else Day
    val s = (if (p.dark) darkColorScheme() else lightColorScheme()).copy(primary = p.ink, onPrimary = p.onInk, background = p.bg, surface = p.bg, onSurface = p.ink, onBackground = p.ink,
        surfaceContainerHigh = p.sheet, surfaceContainerHighest = p.soft, surfaceContainerLow = p.sheet, surfaceContainer = p.sheet, surfaceVariant = p.soft, onSurfaceVariant = p.mut, outline = p.mut, outlineVariant = p.line,
        primaryContainer = p.ink, onPrimaryContainer = p.onInk, secondaryContainer = p.soft, onSecondaryContainer = p.ink, tertiaryContainer = p.soft, onTertiaryContainer = p.ink, secondary = p.ink, onSecondary = p.onInk)
    fun TextStyle.g() = copy(fontFamily = Geist)
    val t = Typography().run { copy(displayLarge.g(), displayMedium.g(), displaySmall.g(), headlineLarge.g(), headlineMedium.g(), headlineSmall.g(), titleLarge.g(), titleMedium.g(), titleSmall.g(), bodyLarge.g(), bodyMedium.g(), bodySmall.g(), labelLarge.g(), labelMedium.g(), labelSmall.g()) }
    MaterialTheme(s, typography = t) { CompositionLocalProvider(LocalPal provides p, LocalContentColor provides p.ink, content = content) }
}

// ---- words ----
fun plural(n: Int, w: String) = "$n $w${if (n == 1) "" else "s"}"
private val fTime = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
fun clockText(t: LocalTime): String = t.format(fTime)
fun fmt(d: LocalDate, p: String): String = d.format(DateTimeFormatter.ofPattern(p, Locale.ENGLISH))
fun dayName(d: LocalDate, now: LocalDate = LocalDate.now()): String = when (ChronoUnit.DAYS.between(now, d)) {
    0L -> "Today"; 1L -> "Tomorrow"; -1L -> "Yesterday"; in 2L..6L -> fmt(d, "EEEE")
    else -> fmt(d, if (d.year == now.year) "d MMM" else "d MMM yyyy")
}
fun repText(r: String) = Parse.base(r).split(", ").joinToString(", ") { w -> w.split(" ").joinToString(" ") { if (it.endsWith("day") && it !in listOf("day", "weekday", "workday", "everyday")) it.replaceFirstChar(Char::uppercase) else it } }.replaceFirstChar(Char::uppercase)
val Kinds = listOf(Triple("task", "Task", "circle-check"), Triple("event", "Event", "calendar-days"), Triple("appointment", "Appointment", "user"))
fun lenText(m: Int) = if (m < 60) "$m min" else if (m % 60 == 0) plural(m / 60, "hour") else "${m / 60} h ${m % 60} min"
fun remText(r: Int?) = when (r) { null -> "No reminder"; 0 -> "At the time"; 60 -> "1 hour before"; 1440 -> "1 day before"; else -> "$r minutes before" }

/** What to do first: earlier day, then the clock, then importance. */
val smart = compareBy<Task>({ it.on()?.toString() ?: "9" }, { it.time ?: "99" }, { it.p }, { it.order }, { it.at })
fun sorter(s: String): Comparator<Task> = when (s) {
    "Priority" -> compareBy<Task> { it.p }.then(smart); "Name" -> compareBy { it.t.lowercase() }; "Newest" -> compareByDescending { it.at }
    "My order" -> compareBy({ it.order }, { it.at }); else -> smart
}

// ---- pieces ----
@Composable fun Txt(s: String, size: TextUnit = 16.sp, w: FontWeight = FontWeight.Normal, c: Color = pal.ink, m: Modifier = Modifier, max: Int = Int.MAX_VALUE, strike: Boolean = false, lh: TextUnit = size * 1.35f) =
    Text(s, m, c, size, fontWeight = w, fontFamily = Geist, maxLines = max, overflow = TextOverflow.Ellipsis, lineHeight = lh, letterSpacing = 0.sp, textDecoration = if (strike) TextDecoration.LineThrough else null)
@Composable fun Ico(n: String, size: Dp = 22.dp, c: Color = pal.ink, m: Modifier = Modifier, label: String? = null) = Icon(Ic[n], label, m.size(size), c)
@Composable fun IcoBtn(n: String, label: String, c: Color = pal.ink, m: Modifier = Modifier, on: () -> Unit) = Box(m.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = on), Alignment.Center) { Ico(n, 22.dp, c, label = label) }
@Composable fun Btn(s: String, m: Modifier = Modifier, enabled: Boolean = true, bg: Color = pal.ink, fg: Color = pal.onInk, on: () -> Unit) =
    Button(on, m.heightIn(min = 52.dp), enabled, RoundedCornerShape(14.dp), ButtonDefaults.buttonColors(bg, fg, pal.soft, pal.mut), elevation = null) { Text(s, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = Geist) }
@Composable fun Btn2(s: String, m: Modifier = Modifier, icon: String? = null, c: Color = pal.ink, on: () -> Unit) =
    OutlinedButton(on, m.heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, pal.line), colors = ButtonDefaults.outlinedButtonColors(contentColor = c), contentPadding = PaddingValues(horizontal = 16.dp)) {
        if (icon != null) { Ico(icon, 18.dp, c); Spacer(Modifier.width(8.dp)) }; Text(s, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = Geist, maxLines = 1) }
@Composable fun Lnk(s: String, m: Modifier = Modifier, c: Color = pal.ink, on: () -> Unit) = Box(m.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = on).padding(horizontal = 8.dp), Alignment.Center) { Txt(s, 14.sp, FontWeight.SemiBold, c) }
@Composable fun Chip(s: String, on: Boolean = false, icon: String? = null, tint: Color? = null, m: Modifier = Modifier, click: () -> Unit) {
    val bg by animateColorAsState(if (on) pal.ink else pal.soft, label = "chip")
    Row(m.height(40.dp).clip(RoundedCornerShape(20.dp)).background(bg).clickable(role = Role.Button, onClick = click).padding(horizontal = 14.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        if (icon != null) Ico(icon, 17.dp, tint ?: if (on) pal.onInk else pal.ink); Txt(s, 14.sp, FontWeight.Medium, if (on) pal.onInk else pal.ink, max = 1) }
}
@Composable fun Head(s: String, n: Int? = null, m: Modifier = Modifier, c: Color = pal.ink, right: @Composable RowScope.() -> Unit = {}) =
    Row(m.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(s, 17.sp, FontWeight.SemiBold, c); if (n != null && n > 0) Txt("$n", 15.sp, c = pal.mut, m = Modifier.padding(start = 8.dp)); Spacer(Modifier.weight(1f)); right() }
@Composable fun Rule(m: Modifier = Modifier) = Box(m.fillMaxWidth().height(1.dp).background(pal.line))
@Composable fun Empty(title: String, text: String, m: Modifier = Modifier) = Column(m.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp)) { Txt(title, 18.sp, FontWeight.SemiBold); Txt(text, 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp)) }

@Composable fun Tick(done: Boolean, color: Color, label: String, size: Dp = 24.dp, on: () -> Unit) {
    val h = LocalHapticFeedback.current; val s by animateFloatAsState(if (done) 1f else 0f, label = "tick")
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Checkbox) { h.performHapticFeedback(HapticFeedbackType.LongPress); on() }.semantics { contentDescription = label }, Alignment.Center) {
        Box(Modifier.size(size).border(2.dp, color, CircleShape).background(if (color == Prio[3]) Color.Transparent else color.copy(alpha = .1f), CircleShape))
        Box(Modifier.size(size).scale(s).background(color, CircleShape), Alignment.Center) { Ico("check", size * .66f, Color.White) }
    }
}

@Composable fun Field(value: String, set: (String) -> Unit, hint: String, m: Modifier = Modifier, size: TextUnit = 16.sp, w: FontWeight = FontWeight.Normal, box: Boolean = true, one: Boolean = true,
                      opt: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), act: KeyboardActions = KeyboardActions.Default, look: VisualTransformation = VisualTransformation.None) =
    BasicTextField(value, set, m.fillMaxWidth().semantics { contentDescription = hint }, textStyle = TextStyle(pal.ink, size, w, fontFamily = Geist, lineHeight = size * 1.35f), singleLine = one, keyboardOptions = opt, keyboardActions = act, cursorBrush = SolidColor(pal.ink), visualTransformation = look,
        decorationBox = { inner -> Box(if (box) Modifier.background(pal.soft, RoundedCornerShape(14.dp)).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 14.dp) else Modifier.padding(vertical = 6.dp), Alignment.CenterStart) { if (value.isEmpty()) Txt(hint, size, w, pal.mut.copy(alpha = .8f)); inner() } })
