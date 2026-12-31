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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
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

/** [ac] is the colour of buttons and of whatever is chosen. */
data class Pal(val bg: Color, val ink: Color, val mut: Color, val line: Color, val soft: Color, val sheet: Color, val ac: Color, val onAc: Color, val dark: Boolean,
    /** Words and icons straight on the wallpaper, and the cards that lie on it. */
    val onWall: Color = Color.White, val card: Color = Color.White)

/** A scene and the colours that go with it, by day and by night. */
class Theme(val name: String, private val ac: Long, private val tint: Long, private val night: Long, private val acNight: Long, val scene: Scene? = null, val img: Int = 0, val pale: Boolean = false, val file: String = "") {
    private fun c(v: Long) = Color(0xFF000000 or v)
    val base get() = if (scene != null) c(scene.sky.first) else if (pale) light.bg else c(night)
    val light = Pal(lerp(Color.White, c(tint), .07f), Color(0xFF141416), lerp(Color(0xFF63636A), c(tint), .08f), lerp(Color(0xFFEAEAED), c(tint), .16f), lerp(Color(0xFFF4F4F6), c(tint), .16f), lerp(Color.White, c(tint), .03f), c(ac), onColor(c(ac)), false,
        if (pale) Color(0xFF17181C) else Color.White, Color.White.copy(alpha = .95f))
    val dark = Pal(lerp(Color(0xFF101012), c(night), .34f), Color(0xFFF3F3F5), lerp(Color(0xFFA3A3AA), c(acNight), .12f), lerp(Color(0xFF2B2B2E), c(night), .5f), lerp(Color(0xFF202023), c(night), .55f), lerp(Color(0xFF1B1B1E), c(night), .5f), c(acNight), onColor(c(acNight)), true,
        Color.White, lerp(Color(0xFF1C1C1F), c(night), .45f).copy(alpha = .94f))
}
val Themes = listOf(
    Theme("Emerald", 0x0F6B4F, 0xBFE0D0, 0x0B3A2C, 0xE9C46A, img = R.drawable.wall_emerald, pale = false),
    Theme("Valley", 0x23704F, 0xBBDCC8, 0x143A2A, 0x8FD6AE, img = R.drawable.wall_valley, pale = true),
    Theme("Horizon", 0xB4482A, 0xF3D9B8, 0x26323C, 0xF2A27C, img = R.drawable.wall_horizon, pale = true),
    Theme("Strategy", 0x2A2622, 0xE6D6C4, 0x2B2520, 0xE9B566, img = R.drawable.wall_chess, pale = true),
    Theme("Maple", 0xC4471B, 0xF8CFA8, 0x3A2116, 0xFFA877, img = R.drawable.wall_autumn, pale = true),
    Theme("Harbour", 0x1C62A0, 0xB9D7EE, 0x122F48, 0x8CC6F5, img = R.drawable.wall_harbour, pale = true),
    Theme("Coffee", 0x96431F, 0xEBCFA4, 0x372519, 0xEBAA7C, img = R.drawable.wall_coffee, pale = true),
    Theme("Study", 0x44648A, 0xC4D5E8, 0x1D2C3E, 0xA6C4E8, img = R.drawable.wall_study, pale = true),
    Theme("Grove", 0x9E3F6A, 0xF3C6D4, 0x352231, 0xF2A3C0, img = R.drawable.wall_grove, pale = true),
    Theme("Summit", 0x1D3F8F, 0xBDD6F8, 0x16264A, 0xF7C548, img = R.drawable.wall_summit, pale = true),
    Theme("Midnight", 0x2C3E96, 0x8FA0DD, 0x101736, 0x9DB0FF, Scene(false, 3f, 0x070B24 to 0x2B3A7C, listOf(0x33438A, 0x22306B, 0x141F4B, 0x0A1130), orb = Light(0.86f, 0.42f, 0.065f, 0xF3EFE0, 0.5f), stars = true)),
    Theme("Onyx", 0x17171A, 0x8A8A92, 0x1D1D20, 0xF3F3F4, Scene(true, 7f, 0x0B0B0D to 0x1B1B20, listOf(0x3A3A42, 0x26262C, 0x4A4A54, 0x1D1D22, 0x0C0C0E), glow = Light(0.8f, 0.1f, 0.9f, 0x8A8A99, 0.35f))),
    Theme("Ocean", 0x0A5CAD, 0x9CC6F5, 0x0B2A4A, 0x7CC4FF, Scene(true, 2f, 0x04264F to 0x0A5FA8, listOf(0x1279C4, 0x0A5AA0, 0x1C96CF, 0x07427F, 0x032A57), glow = Light(0.85f, 0.05f, 0.8f, 0x7FD8FF, 0.45f))),
    Theme("Aurora", 0x5B2F9E, 0xC9B2F0, 0x241640, 0xB79CFF, Scene(true, 11f, 0x160B2E to 0x3A1C66, listOf(0x7A2FA0, 0x4A2A9A, 0x1F8F9E, 0x3A1F7A, 0x1A0F3D), glow = Light(0.7f, 0.2f, 0.7f, 0x57E0C0, 0.4f))),
    Theme("Sunset", 0xB23A52, 0xF5B7AC, 0x3A1C36, 0xFF9E8A, Scene(false, 8f, 0x3B1A4A to 0xF0805A, listOf(0xC9546A, 0x8F3A63, 0x562652, 0x2A1536), orb = Light(0.85f, 0.45f, 0.075f, 0xFFE0A8, 0.65f))),
    Theme("Forest", 0x1F6351, 0xA9D3BC, 0x12342C, 0x86D9B8, Scene(false, 14f, 0x1C4A43 to 0x8DB8A0, listOf(0x5C917D, 0x437A69, 0x23554A, 0x0E332D), orb = Light(0.86f, 0.42f, 0.065f, 0xF7F3DC, 0.45f))),
    Theme("Desert", 0x9A4A22, 0xF0CDA6, 0x3B2316, 0xF2B27C, Scene(true, 5f, 0x7A3F24 to 0xE9AB6B, listOf(0xD98D4E, 0xB9683A, 0xE2A35F, 0x93492B, 0x5F2B1C), glow = Light(0.85f, 0.05f, 0.8f, 0xFFF0CF, 0.45f))),
    Theme("Rose", 0xA93562, 0xF5BFD0, 0x431E2F, 0xFFA9C4, Scene(true, 9f, 0x7D2C4F to 0xE58BA3, listOf(0xD9708F, 0xB14A72, 0xEE9DB0, 0x8F3560, 0x5C1F44), glow = Light(0.8f, 0.05f, 0.8f, 0xFFE0DC, 0.5f))),
    Theme("Jade", 0x0B6B57, 0xA6DCCB, 0x0D3229, 0x74E0C0, Scene(true, 12f, 0x06382F to 0x15846C, listOf(0x1F9E82, 0x0F6F5B, 0x46BFA0, 0x0A4D40, 0x053029), glow = Light(0.85f, 0.05f, 0.8f, 0xC8FFE6, 0.4f))),
    Theme("Glacier", 0x2563A0, 0xB5D5EE, 0x16304A, 0x9CCBF5, Scene(false, 21f, 0x255A8C to 0x9CC3DF, listOf(0x7FAACB, 0x5D8FB9, 0x3A6D9E, 0x1A4670), orb = Light(0.86f, 0.42f, 0.065f, 0xFFFFFF, 0.55f))))
private var mine: Pair<String, Theme>? = null
/** The chosen theme. "Photo" is made from the user's own picture. */
fun theme(): Theme { val d = Store.db; if (d.theme != "Photo" || d.photo.isEmpty()) return Themes.firstOrNull { it.name == d.theme } ?: Themes[0]
    mine?.let { if (it.first == d.photo) return it.second }
    fun mix(a: Long, b: Long, t: Float) = listOf(16, 8, 0).fold(0L) { o, s -> o or (((a shr s and 255) * (1 - t) + (b shr s and 255) * t).toLong() shl s) }
    return Theme("Photo", d.photoAc, mix(d.photoAc, 0xFFFFFF, .7f), mix(d.photoAc, 0, .7f), mix(d.photoAc, 0xFFFFFF, .55f), pale = d.photoPale, file = d.photo).also { mine = d.photo to it } }
val Gold = Color(0xFFE2B04A)
/** Rows and headings lie as cards on the wallpaper. */
val LocalCard = staticCompositionLocalOf { false }
/** Very large phone text is followed up to a point where buttons still fit. */
@Composable fun Fit(max: Float = 1.2f, content: @Composable () -> Unit) { val d = LocalDensity.current; CompositionLocalProvider(LocalDensity provides Density(d.density, minOf(d.fontScale, max)), content = content) }
val LocalTheme = staticCompositionLocalOf { Themes[0] }
@Composable fun palOf(t: Theme) = if (when (Store.db.mode) { "Light" -> false; "Dark" -> true; else -> isSystemInDarkTheme() }) t.dark else t.light
/** Is this colour light enough for dark status bar icons? */
fun pale(c: Color) = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue > 0.52f
val LocalPal = staticCompositionLocalOf { Themes[0].light }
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
    val th = theme(); val p = palOf(th)
    val s = (if (p.dark) darkColorScheme() else lightColorScheme()).copy(primary = p.ac, onPrimary = p.onAc, background = p.bg, surface = p.bg, onSurface = p.ink, onBackground = p.ink,
        surfaceContainerHigh = p.sheet, surfaceContainerHighest = p.soft, surfaceContainerLow = p.sheet, surfaceContainer = p.sheet, surfaceVariant = p.soft, onSurfaceVariant = p.mut, outline = p.mut, outlineVariant = p.line,
        primaryContainer = p.ac, onPrimaryContainer = p.onAc, secondaryContainer = p.soft, onSecondaryContainer = p.ink, tertiaryContainer = p.soft, onTertiaryContainer = p.ink, secondary = p.ink, onSecondary = p.bg)
    fun TextStyle.g() = copy(fontFamily = Geist)
    val t = Typography().run { copy(displayLarge.g(), displayMedium.g(), displaySmall.g(), headlineLarge.g(), headlineMedium.g(), headlineSmall.g(), titleLarge.g(), titleMedium.g(), titleSmall.g(), bodyLarge.g(), bodyMedium.g(), bodySmall.g(), labelLarge.g(), labelMedium.g(), labelSmall.g()) }
    MaterialTheme(s, typography = t) { CompositionLocalProvider(LocalPal provides p, LocalTheme provides th, LocalContentColor provides p.ink) { Fit(content = content) } }
}

// ---- words ----
fun plural(n: Int, w: String) = "$n $w${if (n == 1) "" else "s"}"
private val fTime = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
fun clockText(t: LocalTime): String = t.format(fTime)
fun fmt(d: LocalDate, p: String): String = d.format(DateTimeFormatter.ofPattern(p, Locale.ENGLISH))
/** The day inside a sentence: "today", but "Monday" and "4 Jan". */
fun dayIn(d: LocalDate) = dayName(d).let { if (it.startsWith("To") || it.startsWith("Yes")) it.lowercase() else it }
fun dayName(d: LocalDate, now: LocalDate = LocalDate.now()): String = when (ChronoUnit.DAYS.between(now, d)) {
    0L -> "Today"; 1L -> "Tomorrow"; -1L -> "Yesterday"; in 2L..6L -> fmt(d, "EEEE")
    else -> fmt(d, if (d.year == now.year) "d MMM" else "d MMM yyyy")
}
fun repText(r: String) = Parse.base(r).split(", ").joinToString(", ") { w -> w.split(" ").joinToString(" ") { if (it.endsWith("day") && it !in listOf("day", "weekday", "workday", "everyday")) it.replaceFirstChar(Char::uppercase) else it } }.replaceFirstChar(Char::uppercase)
val Kinds = listOf(Triple("task", "Task", "circle-check"), Triple("event", "Event", "calendar-days"), Triple("appointment", "Appointment", "user"))
fun lenText(m: Int) = if (m < 60) "$m min" else if (m % 60 == 0) plural(m / 60, "hour") else "${m / 60} h ${m % 60} min"
fun prioText(p: Int) = when (p) { 1 -> "High"; 2 -> "Medium"; 3 -> "Low"; else -> "None" }
fun remText(r: Int?) = when (r) { null -> "No reminder"; 0 -> "At the time"; 60 -> "1 hour before"; 1440 -> "1 day before"; else -> "$r minutes before" }

/** What to do first: earlier day, then the clock, then importance. */
val smart = compareBy<Task>({ it.on()?.toString() ?: "9" }, { it.time ?: "99" }, { it.p }, { it.order }, { it.at })
fun sorter(s: String): Comparator<Task> = when (s) {
    "Priority" -> compareBy<Task> { it.p }.then(smart); "Name" -> compareBy { it.t.lowercase() }; "Newest" -> compareByDescending { it.at }
    "My order" -> compareBy({ it.order }, { it.at }); else -> smart
}

// ---- pieces ----
@Composable fun Txt(s: String, size: TextUnit = 16.sp, w: FontWeight = FontWeight.Normal, c: Color = pal.ink, m: Modifier = Modifier, max: Int = Int.MAX_VALUE, strike: Boolean = false, lh: TextUnit = size * 1.35f, center: Boolean = false) =
    Text(s, m, c, size, fontWeight = w, fontFamily = Geist, maxLines = max, overflow = TextOverflow.Ellipsis, lineHeight = lh, letterSpacing = 0.sp, textAlign = if (center) androidx.compose.ui.text.style.TextAlign.Center else null, textDecoration = if (strike) TextDecoration.LineThrough else null)
@Composable fun Ico(n: String, size: Dp = 22.dp, c: Color = pal.ink, m: Modifier = Modifier, label: String? = null) = Icon(Ic[n], label, m.size(size), c)
@Composable fun IcoBtn(n: String, label: String, c: Color = pal.ink, m: Modifier = Modifier, on: () -> Unit) = Box(m.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = on), Alignment.Center) { Ico(n, 22.dp, c, label = label) }
@Composable fun Btn(s: String, m: Modifier = Modifier, enabled: Boolean = true, bg: Color = pal.ac, fg: Color = pal.onAc, on: () -> Unit) =
    Button(on, m.heightIn(min = 52.dp), enabled, RoundedCornerShape(14.dp), ButtonDefaults.buttonColors(bg, fg, pal.soft, pal.mut), elevation = null) { Text(s, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = Geist) }
@Composable fun Btn2(s: String, m: Modifier = Modifier, icon: String? = null, c: Color = pal.ink, on: () -> Unit) =
    OutlinedButton(on, m.heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, pal.line), colors = ButtonDefaults.outlinedButtonColors(contentColor = c), contentPadding = PaddingValues(horizontal = 16.dp)) {
        if (icon != null) { Ico(icon, 18.dp, c); Spacer(Modifier.width(8.dp)) }; Text(s, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = Geist, maxLines = 1) }
@Composable fun Lnk(s: String, m: Modifier = Modifier, c: Color = pal.ac, on: () -> Unit) = Box(m.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = on).padding(horizontal = 8.dp), Alignment.Center) { Txt(s, 14.sp, FontWeight.SemiBold, c) }
@Composable fun Chip(s: String, on: Boolean = false, icon: String? = null, tint: Color? = null, m: Modifier = Modifier, click: () -> Unit) {
    val bg by animateColorAsState(if (on) pal.ac else pal.soft, label = "chip")
    Row(m.height(40.dp).clip(RoundedCornerShape(20.dp)).background(bg).clickable(role = Role.Button, onClick = click).padding(horizontal = 14.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        if (icon != null) Ico(icon, 17.dp, tint ?: if (on) pal.onAc else pal.ink); Txt(s, 14.sp, FontWeight.Medium, if (on) pal.onAc else pal.ink, max = 1) }
}
@Composable fun Head(s: String, n: Int? = null, m: Modifier = Modifier, c: Color = pal.ink, right: @Composable RowScope.() -> Unit = {}) =
    if (LocalCard.current) Row(m.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card).heightIn(min = 50.dp).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(s, 17.sp, FontWeight.SemiBold, c); if (n != null && n > 0) Txt("$n", 15.sp, c = pal.mut, m = Modifier.padding(start = 8.dp)); Spacer(Modifier.weight(1f)); right() }
    else Row(m.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(s, 17.sp, FontWeight.SemiBold, c); if (n != null && n > 0) Txt("$n", 15.sp, c = pal.mut, m = Modifier.padding(start = 8.dp)); Spacer(Modifier.weight(1f)); right() }
/** A white sheet of paper on the wallpaper. */
@Composable fun Card(m: Modifier = Modifier, body: @Composable ColumnScope.() -> Unit) = Column(m.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card).padding(vertical = 6.dp)) { CompositionLocalProvider(LocalCard provides false) { body() } }
@Composable fun Rule(m: Modifier = Modifier) = Box(m.fillMaxWidth().height(1.dp).background(pal.line))
@Composable fun Empty(title: String, text: String, m: Modifier = Modifier) = Column((if (LocalCard.current) m.padding(horizontal = 12.dp, vertical = 6.dp).background(pal.card, RoundedCornerShape(18.dp)) else m).fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp)) { Txt(title, 18.sp, FontWeight.SemiBold); Txt(text, 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp)) }

@Composable fun Tick(done: Boolean, color: Color, label: String, size: Dp = 24.dp, on: () -> Unit) {
    val h = LocalHapticFeedback.current; val s by animateFloatAsState(if (done) 1f else 0f, label = "tick")
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Checkbox) { h.performHapticFeedback(HapticFeedbackType.LongPress); on() }.semantics { contentDescription = label }, Alignment.Center) {
        Box(Modifier.size(size).border(2.dp, color, CircleShape).background(if (color == Prio[3]) Color.Transparent else color.copy(alpha = .1f), CircleShape))
        Box(Modifier.size(size).scale(s).background(color, CircleShape), Alignment.Center) { Ico("check", size * .66f, Color.White) }
    }
}

@Composable fun Field(value: String, set: (String) -> Unit, hint: String, m: Modifier = Modifier, size: TextUnit = 16.sp, w: FontWeight = FontWeight.Normal, box: Boolean = true, one: Boolean = true,
                      opt: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), act: KeyboardActions = KeyboardActions.Default, look: VisualTransformation = VisualTransformation.None, say: String = hint) =
    BasicTextField(value, set, m.fillMaxWidth().semantics { contentDescription = say }, textStyle = TextStyle(pal.ink, size, w, fontFamily = Geist, lineHeight = size * 1.35f), singleLine = one, keyboardOptions = opt, keyboardActions = act, cursorBrush = SolidColor(pal.ink), visualTransformation = look,
        decorationBox = { inner -> Box(if (box) Modifier.background(pal.soft, RoundedCornerShape(14.dp)).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 14.dp) else Modifier.padding(vertical = 6.dp), Alignment.CenterStart) { if (value.isEmpty()) Txt(hint, size, w, pal.mut.copy(alpha = .8f)); inner() } })

/** The icon of a part: a white sign on its own colour, lit from above. */
@Composable fun Jewel(icon: String, color: Color, size: androidx.compose.ui.unit.Dp, m: Modifier = Modifier, dim: Boolean = false) { val c = if (color.red * .3f + color.green * .59f + color.blue * .11f > .66f) lerp(color, Color(0xFF7A3E00), .2f) else color; val shape = RoundedCornerShape(size * .3f)
    Box(m.size(size).clip(shape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(lerp(c, Color.White, .24f), c, lerp(c, Color.Black, .2f))), alpha = if (dim) .28f else 1f).background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.White.copy(alpha = .22f), .5f to Color.Transparent)), Alignment.Center) { Ico(icon, size * .5f, Color.White) } }
