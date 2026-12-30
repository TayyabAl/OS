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
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File

/** What the calculators can do beyond one result: understand a sentence, draw, work backwards, and keep a result. */
object Reckon {
    class Hit(val form: Calc.Form, val v: Map<String, String>)
    private class Tok(val n: Double, val u: String)
    private val rx = Regex("(\\d[\\d,]*(?:\\.\\d+)?)\\s*(lakhs?|lacs?|crores?|cr|arab|k|hazar|hazaar|thousand|million)?(?![A-Za-z])\\s*(%|percent|fisad|feesad|months?|mahin\\w*|maheen\\w*|years?|saal\\w*|sal\\b|days?|din\\b|km|litres?|liters?|units?|watts?|w\\b|kw\\b|ah\\b|volts?|v\\b|feet|foot|ft\\b|marla|people|log\\b|logon|ghant\\w*|hours?|mbps|gb\\b|tb\\b|amps?|ampere|ton\\b)?", RegexOption.IGNORE_CASE)
    private fun toks(s: String) = rx.findAll(s).map { m -> val n = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: 0.0; val k = m.groupValues[2].lowercase(); val x = n * when { k.isEmpty() -> 1.0; k.startsWith("la") -> 1e5; k.startsWith("cr") -> 1e7; k == "arab" -> 1e9; k == "million" -> 1e6; else -> 1e3 }; val u = m.groupValues[3].lowercase()
        Tok(if (u == "kw") x * 1000 else if (u == "tb") x * 1000 else x, when { u.isEmpty() -> ""; u == "%" || u == "percent" || u.startsWith("fi") || u.startsWith("fee") && u.endsWith("sad") -> "%"; u.startsWith("mon") || u.startsWith("mah") -> "month"; u.startsWith("y") || u.startsWith("sa") -> "year"; u.startsWith("day") || u == "din" -> "day"; u.startsWith("li") -> "litre"; u.startsWith("u") -> "unit"; u.startsWith("w") || u == "kw" -> "watt"; u == "ah" -> "ah"; u.startsWith("v") -> "volt"; u.startsWith("fe") || u.startsWith("fo") || u == "ft" -> "ft"; u == "people" || u.startsWith("log") -> "people"; u.startsWith("g") && u != "gb" || u.startsWith("h") -> "hour"; u == "gb" || u == "tb" -> "gb"; u.startsWith("am") -> "amp"; else -> u }) }.toList()
    private fun p(d: Double) = Calc.num(d, 4).replace(",", "")
    /** "5 lakh ki EMI 24 mahine 18%" becomes the right calculator with its numbers filled in. */
    fun ask(s: String): Hit? { val q = " " + s.lowercase() + " "; if (q.none { it.isDigit() }) return null; val t = toks(q)
        val cash = t.filter { it.u.isEmpty() }.map { it.n }; val pct = t.filter { it.u == "%" }.map { it.n }; fun u(x: String) = t.firstOrNull { it.u == x }?.n
        fun has(r: String) = Regex("(?:$r)").containsMatchIn(q)
        val months = u("month") ?: u("year")?.let { it * 12 }
        fun hit(id: String, vararg v: Pair<String, Double?>): Hit? { val f = Calc.form(id) ?: return null; val m = v.filter { it.second != null }.associate { it.first to p(it.second!!) }; return if (m.isEmpty()) null else Hit(f, f.ins.associate { it.k to it.start } + m) }
        return when {
            has("emi|qist|kist|instal+ment") && cash.isNotEmpty() -> hit("emi", "p" to cash.max(), "d" to if (cash.size > 1 && has("down|advance|pehle|booking")) cash.min() else null, "r" to pct.firstOrNull(), "n" to months)
            has("margin|markup|munafa|profit on") && cash.isNotEmpty() -> hit("margin", "c" to cash[0], "p" to cash.getOrNull(1), "w" to pct.firstOrNull())
            has("discount| off |riayat|rayat") && cash.isNotEmpty() -> hit("discount", "p" to cash.max(), "a" to pct.firstOrNull(), "b" to (pct.getOrNull(1) ?: 0.0))
            has("commission|kameeshan|komishan") && cash.isNotEmpty() -> hit("deal", "p" to cash.max(), "a" to pct.firstOrNull(), "b" to (pct.getOrNull(1) ?: 0.0))
            has(" gst| tax") && cash.isNotEmpty() -> hit("tax", "p" to cash.max(), "t" to pct.firstOrNull())
            has("save|saving|bachat|jama") && cash.isNotEmpty() -> hit("goal", "g" to cash.max(), "h" to if (cash.size > 1) cash.min() else 0.0, "m" to months, "r" to pct.firstOrNull())
            has("wire|cable| taar| tar |breaker") -> hit("wire", "w" to (u("watt") ?: u("amp")?.let { it * 207 } ?: u("ton")?.let { it * 1070 }), "l" to u("ft"))
            has("charg") && u("ah") != null -> hit("charge", "h" to u("ah"), "a" to u("amp"))
            has("backup|back up|chaleg|chalay|chalein") && (u("watt") != null || u("ah") != null) -> hit("backup", "w" to u("watt"), "h" to u("ah"), "v" to u("volt"))
            has("solar") -> hit("solar", "u" to (u("unit") ?: cash.firstOrNull()))
            has("download|upload") -> hit("download", "g" to u("gb"), "s" to u("mbps"))
            has("bijli|electricity|meter") && u("unit") != null -> hit("ebill", "a" to 0.0, "b" to u("unit"), "r" to cash.firstOrNull())
            has("petrol|fuel|diesel| safar") && u("km") != null -> hit("fuel", "k" to u("km"), "p" to cash.firstOrNull(), "n" to u("people"))
            has("kiraya|kiraye| rent") && cash.size > 1 -> hit("yield", "p" to cash.max(), "r" to cash.min())
            has("brick|eent| int ") && u("ft") != null -> t.filter { it.u == "ft" }.let { l -> hit("brick", "l" to l[0].n, "h" to l.getOrNull(1)?.n) }
            has("split|each|taqseem| per head") && cash.isNotEmpty() -> hit("split", "p" to cash.max(), "n" to (u("people") ?: cash.getOrNull(1)))
            pct.isNotEmpty() && cash.isNotEmpty() && has("%|percent|fisad") && !Regex("[-+*/×÷^]").containsMatchIn(q) -> hit("percent", "a" to pct[0], "b" to cash[0])
            else -> null } }

    /** The number in a result such as "Rs 12,500", "3 h 20 min" or "14%". */
    fun head(s: String): Double? { Regex("^(\\d+) h (\\d+) min$").find(s)?.let { return it.groupValues[1].toDouble() + it.groupValues[2].toDouble() / 60 }; val m = Regex("(-?)(?:Rs )?(-?\\d[\\d,]*(?:\\.\\d+)?)").find(s) ?: return null; if (s.take(m.range.first).any { it.isLetter() }) return null; return m.groupValues[2].replace(",", "").toDoubleOrNull()?.let { if (m.groupValues[1] == "-") -it else it } }
    fun nums(f: Calc.Form) = f.ins.filter { !it.text && !it.word && it.of.isEmpty() }
    private fun run(f: Calc.Form, v: Map<String, String>, k: String, x: Double, out: Int): Double? = runCatching { f.out(Calc.V(v + (k to p(x)))).getOrNull(out)?.second?.let(::head) }.getOrNull()
    /** How the result moves when one number moves from half to one and a half times. */
    fun curve(f: Calc.Form, v: Map<String, String>, k: String): Formula.Plot? { val x0 = Calc.V(v).n(k); if (x0 == 0.0) return null; val a = minOf(x0 * .5, x0 * 1.5); val b = maxOf(x0 * .5, x0 * 1.5); val l = (0..40).mapNotNull { n -> val x = a + (b - a) * n / 40; run(f, v, k, x, 0)?.takeIf { !it.isNaN() && !it.isInfinite() }?.let { x to it } }
        if (l.size < 30 || l.maxOf { it.second } - l.minOf { it.second } < 1e-9) return null; val now = run(f, v, k, x0, 0); return Formula.Plot(f.ins.first { it.k == k }.label, f.out(Calc.V(v))[0].first, listOf("" to l), now?.let { x0 to it }) }
    /** Works backwards: which [k] makes result number [out] equal to [want]? */
    fun seek(f: Calc.Form, v: Map<String, String>, k: String, out: Int, want: Double): Double? { val x0 = Calc.V(v).n(k); val base = maxOf(Math.abs(x0), 1.0); fun g(x: Double) = run(f, v, k, x, out)?.let { it - want }
        val xs = listOf(0.0) + (0..600).map { base * Math.pow(10.0, -3 + it / 100.0) }; var best: Double? = null; var pa: Double? = null; var pg: Double? = null
        for (x in xs) { val y = g(x); if (y != null && !y.isNaN()) { val a = pa; val h = pg; if (y == 0.0 || h != null && a != null && h * y <= 0) { var lo = a ?: x; var hi = x; val up = (h ?: 0.0) < y
                repeat(70) { val m = (lo + hi) / 2; val z = g(m) ?: return@repeat; if ((z < 0) == up) lo = m else hi = m }
                val r = (lo + hi) / 2; val e = g(r); if (e != null && Math.abs(e) <= maxOf(Math.abs(want) * .02, 1.0) && (best == null || Math.abs(r - x0) < Math.abs(best!! - x0))) best = r }; pa = x; pg = y } else { pa = null; pg = null } }
        return best }
    /** Graphs that say more than the curve of one number. */
    fun plot(id: String, v: Calc.V): Formula.Plot? = when (id) {
        "emi" -> { val pr = v.n("p") - v.n("d"); val n = v.n("n").toInt(); val e = Calc.emi(pr, v.n("r"), v.n("n")); if (pr <= 0 || n !in 2..600 || e.isNaN()) null else { var left = pr; val l = arrayListOf(0.0 to pr); for (k in 1..n) { left = left * (1 + v.n("r") / 1200) - e; l += k.toDouble() to maxOf(0.0, left) }; Formula.Plot("Months", "What you still owe", listOf("" to l)) } }
        "grow" -> { val n = (v.n("y") * 12).toInt(); if (n !in 2..720) null else { var x = v.n("p"); val a = arrayListOf(0.0 to x); val b = arrayListOf(0.0 to x); for (k in 1..n) { x = x * (1 + v.n("r") / 1200) + v.n("a"); a += k / 12.0 to x; b += k / 12.0 to v.n("p") + v.n("a") * k }; if (x <= 0) null else Formula.Plot("Years", "Your savings", listOf("With profit" to a, "What you put in" to b)) } }
        "forecast" -> { val l = Calc.list(v.s("x")); if (l.size < 3) null else { val (a, b) = Calc.line(l); Formula.Plot("Step", "Your numbers and what comes next", listOf("Trend" to (0..l.size + 2).map { it + 1.0 to a + b * it }, "Your numbers" to l.mapIndexed { n, x -> n + 1.0 to x })) } }
        "regress" -> { val (x, y) = Lab.pairs(v); val r = Lab.fit(x, y); if (r == null) null else { val xs = (x + v.n("p")).sorted(); Formula.Plot("x", "y", listOf("Line" to listOf(xs.first(), xs.last()).map { it to r.first + r.second * it }, "Your numbers" to x.indices.map { x[it] to y[it] }.sortedBy { it.first }), v.n("p") to r.first + r.second * v.n("p")) } }
        "stats", "histo", "confid" -> { val l = Calc.list(v.s("x")); val n = if (id == "histo") v.n("n").toInt().coerceIn(2, 20) else maxOf(3, Math.sqrt(l.size.toDouble()).toInt() + 1); if (l.size < 3 || l.min() == l.max()) null else { val b = Lab.bins(l, n); Formula.Plot("Your numbers", "How many in each group", listOf("" to listOf(b[0].first to 0.0) + b.flatMap { (p, q, k) -> listOf(p to k.toDouble(), q to k.toDouble()) } + (b.last().second to 0.0)), fill = l.min() to l.max()) } }
        "even" -> { val g = v.n("p") - v.n("c"); val n = if (g <= 0) 0.0 else Math.ceil(v.n("x") / g); if (n <= 0) null else Formula.Plot("Pieces sold", "Money in and money out", listOf("Sales" to listOf(0.0 to 0.0, n * 2 to n * 2 * v.n("p")), "Costs" to listOf(0.0 to v.n("x"), n * 2 to v.n("x") + n * 2 * v.n("c"))), n to n * v.n("p")) }
        else -> null }
}

/** A calculator the user writes: words are what is asked, such as "price * qty * 5%". */
object MyCalc { private val known = setOf("sin", "cos", "tan", "asin", "acos", "atan", "ln", "log", "abs", "e", "pi"); private val word = Regex("[A-Za-z_][A-Za-z0-9_]*")
    fun vars(s: String) = word.findAll(s).map { it.value }.filter { it.lowercase() !in known }.distinct().toList()
    fun work(s: String, v: Calc.V): Double = Calc.eval(word.replace(s) { m -> if (m.value.lowercase() in known) (if (m.value.lowercase() == "pi") "π" else m.value.lowercase()) else "(" + Calc.num(v.n(m.value), 8).replace(",", "") + ")" })
    fun ok(s: String) = s.isNotBlank() && vars(s).isNotEmpty() && runCatching { work(s, Calc.V(vars(s).associateWith { "2" })) }.isSuccess
    fun form(i: Item): Calc.Form { val s = i.s("formula"); return Calc.Form("my:${i.id}", "My calculators", i.s("name"), "calculator", vars(s).map { Calc.In(it, it.replace('_', ' ').replaceFirstChar(Char::uppercase)) }, listOf(s, i.s("note")).filter { it.isNotEmpty() }.joinToString("\n")) { v -> listOf(i.s("name") to runCatching { Calc.show(work(s, v)) }.getOrDefault("–")) } }
    fun find(id: String): Calc.Form? = if (id.startsWith("my:")) Items.find(id.drop(3))?.let(::form) else null }
@Composable fun EditMyCalc(i: Item, close: () -> Unit) { var n by remember { mutableStateOf(i.s("name")) }; var f by remember { mutableStateOf(i.s("formula")) }; var t by remember { mutableStateOf(i.s("note")) }; val side = Modifier.padding(horizontal = 20.dp, vertical = 5.dp); val ok = MyCalc.ok(f)
    Sheet(if (i.id.isEmpty()) "Your own calculator" else i.s("name"), close) { Field(n, { n = it }, "Name, such as My commission", side); Field(f, { f = it }, "Formula, such as price * qty * 5%", side, one = false); Txt(if (f.isBlank()) "Write words for what changes. Use + - * / ( ) and %." else if (ok) "It will ask for: " + MyCalc.vars(f).joinToString(", ") { it.replace('_', ' ') } else "This formula does not work yet. Two words need a _ between them, such as unit_price.", 14.sp, c = if (f.isNotBlank() && !ok) Prio[0] else pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 4.dp), lh = 20.sp); Field(t, { t = it }, "Note (optional)", side)
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (i.id.isNotEmpty()) Btn2("Delete", Modifier.weight(1f), c = Prio[0]) { close(); Items.delete(i) }; Btn("Save", Modifier.weight(1f), n.isNotBlank() && ok) { Items.save(Item(i.id.ifEmpty { Store.id() }, "mycalc", mapOf("name" to n.trim(), "formula" to f.trim(), "note" to t.trim()).filterValues { it.isNotEmpty() }, at = System.currentTimeMillis())); close() } } } }

/** Results kept under a name. Opening one puts its numbers back. */
object Kept { private fun sp(c: Context) = c.getSharedPreferences("calc", Context.MODE_PRIVATE)
    fun fill(c: Context, id: String, v: Map<String, String>) { val e = sp(c).edit(); v.forEach { (k, x) -> e.putString("$id/$k", x) }; e.apply() }
    fun values(i: Item) = i.v.filterKeys { it.startsWith("i_") }.mapKeys { it.key.drop(2) }
    fun open(c: Context, i: Item, nav: Nav) { if (Calc.form(i.s("form")) == null) { Store.toast = Store.Toast("This calculator is no longer here"); return }; fill(c, i.s("form"), values(i)); nav.go("calcone", i.s("form")) }
    fun save(f: Calc.Form, name: String, v: Map<String, String>, out: List<Pair<String, String>>) { val old = Items.of("kept").firstOrNull { it.s("form") == f.id && it.s("name").equals(name.trim(), true) }; Items.save(Item(old?.id ?: Store.id(), "kept", mapOf("name" to name.trim(), "form" to f.id, "res" to (out.firstOrNull()?.let { "${it.first}: ${it.second}" } ?: "")) + v.mapKeys { "i_" + it.key }, at = System.currentTimeMillis())); Store.toast = Store.Toast("Saved. It is at the top of Calculator") } }

/** Under the numbers of a calculator: save, compare, work backwards, PDF. */
@Composable fun FormTools(f: Calc.Form, v: Map<String, String>, out: List<Pair<String, String>>, set: (String, String) -> Unit) { val c = LocalContext.current; var save by remember { mutableStateOf(false) }; var back by remember { mutableStateOf(false) }; var opts by remember(f.id) { mutableStateOf(listOf<Map<String, String>>()) }; val nums = Reckon.nums(f); val aims = out.indices.filter { Reckon.head(out[it].second) != null }
    if (save) AskName("Save this result", "Name, such as Quotation for Ahmed", { save = false }) { n -> if (n.isNotBlank()) Kept.save(f, n, v, out) }
    if (back) { var o by remember { mutableIntStateOf(aims.first()) }; var k by remember { mutableStateOf((nums.firstOrNull { Calc.V(v).n(it.k) != 0.0 } ?: nums.first()).k) }; var w by remember { mutableStateOf("") }; val want = w.replace(",", "").toDoubleOrNull(); val r = remember(o, k, w) { want?.let { Reckon.seek(f, v, k, o, it) } }
        Sheet("Work backwards", { back = false }) { val side = Modifier.padding(horizontal = 20.dp, vertical = 5.dp); Txt("I want this result", 15.sp, c = pal.mut, m = side); FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { aims.take(6).forEach { x -> Chip(out[x].first, o == x) { o = x } } }; Field(w, { s -> w = s.filter { it.isDigit() || it == '.' || it == '-' }.take(14) }, "to be, such as ${out[o].second}", side, opt = KeyboardOptions(keyboardType = KeyboardType.Decimal)); Txt("by changing", 15.sp, c = pal.mut, m = side); FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { nums.forEach { x -> Chip(x.label, k == x.k) { k = x.k } } }
            if (want != null) Txt(if (r == null) "No value of ${f.ins.first { it.k == k }.label} gives this." else "${f.ins.first { it.k == k }.label}: ${Calc.num(r)}", 20.sp, FontWeight.SemiBold, if (r == null) pal.mut else pal.ac, side.padding(top = 8.dp), lh = 27.sp); Btn("Use it", Modifier.fillMaxWidth().padding(20.dp), r != null) { set(k, Calc.num(r!!).replace(",", "")); back = false } } }
    Card { FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Chip("Save", icon = "bookmark") { save = true }; Chip(if (opts.isEmpty()) "Compare" else "Add to compare", icon = "columns-3") { if (opts.size == 4) opts = opts.drop(1); if (opts.lastOrNull() != v) opts = opts + v; if (opts.size == 1) Store.toast = Store.Toast("Kept as option A. Change a number and add the next") }; if (nums.isNotEmpty() && aims.isNotEmpty()) Chip("Work backwards", icon = "rotate-ccw") { back = true }; Chip("PDF", icon = "file-text") { Bill.share(c, f.name, "", f.ins.filter { !it.text && v[it.k].orEmpty().isNotEmpty() }.map { listOf(it.label, v[it.k].orEmpty()) }, out, "") } } }
    if (opts.isNotEmpty()) { val res = opts.map { o -> runCatching { f.out(Calc.V(o)) }.getOrDefault(emptyList()) }; Card { Row(Modifier.padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Side by side", 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); Lnk("Clear") { opts = emptyList() } }
        @Composable fun line(n: String, l: List<String>, low: Int = -1, bold: Boolean = false) = Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp)) { Txt(n, 14.sp, c = pal.mut, m = Modifier.weight(1.2f), lh = 18.sp); l.forEachIndexed { k, s -> Txt(s, 14.sp, if (bold || k == low) FontWeight.SemiBold else FontWeight.Normal, if (k == low) pal.ac else pal.ink, Modifier.weight(1f), lh = 18.sp) } }
        line("", opts.indices.map { "Option ${'A' + it}" }, bold = true); f.ins.filter { x -> !x.text && opts.map { it[x.k].orEmpty() }.distinct().size > 1 }.forEach { x -> line(x.label, opts.map { it[x.k].orEmpty().ifEmpty { "0" } }) }; Rule(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        res[0].indices.take(6).forEach { n -> val s = res.map { it.getOrNull(n)?.second ?: "–" }; val h = s.map(Reckon::head); line(res[0][n].first, s, if (opts.size > 1 && h.all { it != null } && h.distinct().size > 1) h.indexOf(h.filterNotNull().min()) else -1) }; Txt(if (opts.size > 1) "In colour: the lowest of each line." else "Change a number above, then tap Add to compare.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) } }
}
/** The graph under a calculator. When there is no special one, any number can be moved to see what happens. */
@Composable fun FormGraph(f: Calc.Form, v: Map<String, String>) { val own = remember(v) { runCatching { Reckon.plot(f.id, Calc.V(v)) }.getOrNull() }; if (own != null) Card { PlotView(own) }
    val nums = Reckon.nums(f).filter { Calc.V(v).n(it.k) != 0.0 }; if (nums.isEmpty() || f.id in listOf("bases", "subnet")) return; var k by remember(f.id) { mutableStateOf("") }; val at = k.takeIf { x -> nums.any { it.k == x } } ?: nums[0].k; val pl = remember(v, at) { runCatching { Reckon.curve(f, v, at) }.getOrNull() }
    if (pl == null && k.isEmpty()) return
    Card { Txt("What if this changes?", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp)) { nums.forEach { x -> Chip(x.label, x.k == at) { k = x.k } } }; if (pl == null) Txt("This number does not change the first result.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) else PlotView(pl) } }

/** A page of A4: a quotation or a result. */
object Bill { fun share(c: Context, title: String, to: String, rows: List<List<String>>, sums: List<Pair<String, String>>, note: String) { runCatching { val d = PdfDocument(); var pg = d.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create()); var no = 1; val fr = c.resources.getFont(R.font.geist_regular); val fb = c.resources.getFont(R.font.geist_semibold); val p = Paint(Paint.ANTI_ALIAS_FLAG); var y = 64f; val ink = 0xFF141416.toInt(); val mut = 0xFF6A6A70.toInt()
        fun put(s: String, x: Float, size: Float, bold: Boolean = false, col: Int = ink, right: Boolean = false, max: Float = 495f) { p.typeface = if (bold) fb else fr; p.textSize = size; p.color = col; p.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT; var t = s; while (t.length > 2 && p.measureText(t) > max) t = t.dropLast(2) + "…"; pg.canvas.drawText(t, x, y, p) }
        fun room(h: Float) { if (y + h > 790) { d.finishPage(pg); no++; pg = d.startPage(PdfDocument.PageInfo.Builder(595, 842, no).create()); y = 64f } }
        fun rule() { p.color = 0xFFE0E0E4.toInt(); pg.canvas.drawRect(50f, y, 545f, y + 1f, p) }
        val biz = Items.of("biz").firstOrNull(); val me = Store.db.contact; val from = biz?.s("name")?.ifEmpty { null } ?: Sales.goals(Store.db.more.items).s("company").ifEmpty { me.name.ifEmpty { Store.db.name } }; val tel = biz?.s("phone")?.ifEmpty { null } ?: me.phone
        if (from.isNotBlank()) { put(from, 50f, 15f, true); y += 17; if (tel.isNotBlank()) { put(tel, 50f, 11f, col = mut); y += 14 }; y += 18 }
        put(title, 50f, 25f, true); y += 22; put(fmt(LocalDate.now(), "d MMMM yyyy") + if (to.isBlank()) "" else ", for $to", 50f, 12f, col = mut); y += 26; rule(); y += 22
        rows.forEach { r -> room(24f); put(r[0], 50f, 12f, max = if (r.size > 2) 230f else 330f); if (r.size == 2) put(r[1], 545f, 12f, right = true, max = 160f) else r.drop(1).forEachIndexed { n, s -> put(s, listOf(335f, 440f, 545f).getOrElse(n) { 545f }, 12f, right = true, max = 100f) }; y += 22 }
        y += 2; rule(); y += 24; sums.forEachIndexed { n, (a, b) -> room(24f); put(a, 50f, if (n == 0) 15f else 12f, n == 0, if (n == 0) ink else mut, max = 300f); put(b, 545f, if (n == 0) 15f else 12f, true, right = true, max = 240f); y += if (n == 0) 26 else 21 }
        if (note.isNotBlank()) { y += 14; note.lines().forEach { l -> var left = l; p.typeface = fr; p.textSize = 11f; do { room(16f); val k = p.breakText(left, true, 495f, null).let { if (it < left.length) left.lastIndexOf(' ', it).takeIf { s -> s > 0 } ?: it else it }.coerceAtLeast(minOf(1, left.length)); put(left.take(k), 50f, 11f, col = mut, max = 520f); y += 16; left = left.drop(k).trim() } while (left.isNotEmpty()) } }
        d.finishPage(pg); val o = File(c.cacheDir, "share").apply { mkdirs() }; val file = File(o, (title + " " + to).filter { it.isLetterOrDigit() || it == ' ' }.trim().take(50).ifEmpty { "Result" } + ".pdf"); file.outputStream().use { d.writeTo(it) }; d.close()
        c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, Att.uri(c, file)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Send the PDF")) }.onFailure { android.util.Log.w("Bill", it); Store.toast = Store.Toast("The PDF could not be made") } }
    /** Name, pieces, price of one. */
    fun rows(i: Item): List<Triple<String, Double, Double>> = i.s("rows").lines().mapNotNull { l -> val x = l.split("\t"); if (x.size < 3 || x[0].isBlank()) null else Triple(x[0], x[1].toDoubleOrNull() ?: 0.0, x[2].toDoubleOrNull() ?: 0.0) }
    fun sum(i: Item) = rows(i).sumOf { it.second * it.third }
    fun total(i: Item) = (sum(i) - i.n("less")).coerceAtLeast(0.0) + i.n("more") }
@Composable fun QuotePage(id: String, nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val l = Items.of("quote").sortedByDescending { it.at }
    if (id.isEmpty()) { fun new() { val n = Item(Store.id(), "quote", mapOf("till" to LocalDate.now().plusDays(7).toString()), at = System.currentTimeMillis()); Items.save(n); nav.go("quote", n.id) }
        Shell("Quotations", if (l.isEmpty()) "Items, prices, PDF" else plural(l.size, "quotation"), nav, pad, { IcoBtn("plus", "New quotation", pal.onWall) { new() } }) { if (l.isEmpty()) first("A quotation in one minute", "Write what the customer wants with pieces and price. It becomes a clean PDF with your name for WhatsApp.", "New quotation") { new() }; items(l, { it.id }) { i -> Card { Line2(i.s("to").ifEmpty { "Without a name" }, "${fmt(dayOf(i.at), "d MMM")}, ${plural(Bill.rows(i).size, "item")}", icon = "file-text", end = money(Bill.total(i))) { nav.go("quote", i.id) } } } }; return }
    val i = Items.find(id); if (i == null) { LaunchedEffect(id) { nav.back() }; return }; var rows by remember(id) { mutableStateOf(i.s("rows").lines().filter { it.isNotBlank() }.map { (it.split("\t") + listOf("", "", "")).take(3) }.ifEmpty { listOf(listOf("", "1", "")) }) }; var v by remember(id) { mutableStateOf(i.v) }
    fun put(n: Map<String, String>, r: List<List<String>> = rows) { v = n; rows = r; Items.change(id) { it.copy(v = (n + ("rows" to r.joinToString("\n") { x -> x.joinToString("\t") { s -> s.replace('\t', ' ').replace('\n', ' ') } })).filterValues { it.isNotEmpty() }) } }
    val now = i; val num = KeyboardOptions(keyboardType = KeyboardType.Decimal); fun digits(s: String) = s.filter { it.isDigit() || it == '.' }.take(12)
    var date by remember { mutableStateOf(false) }; if (date) PickDate(now.d("till"), { date = false }) { d -> put(v + ("till" to (d?.toString() ?: ""))) }; val prod = Items.of("product")
    Shell("Quotation", money(Bill.total(now)), nav, pad, { IcoBtn("trash-2", "Delete the quotation", pal.onWall) { val o = now; nav.back(); Items.delete(o) } }) {
        item("to") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Field(v["to"].orEmpty(), { put(v + ("to" to it)) }, "Customer"); Spacer(Modifier.height(8.dp)); Field(v["phone"].orEmpty(), { put(v + ("phone" to it)) }, "WhatsApp number", opt = KeyboardOptions(keyboardType = KeyboardType.Phone)) } } }
        items(rows.size, { "r$it" }) { n -> val r = rows[n]; fun cell(k: Int, s: String) = put(v, rows.mapIndexed { a, x -> if (a == n) x.mapIndexed { b, y -> if (b == k) s else y } else x })
            Card { Column(Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Field(r[0], { cell(0, it) }, "Item ${n + 1}", Modifier.weight(1f)); IcoBtn("x", "Remove item ${n + 1}", pal.mut) { put(v, rows.filterIndexed { k, _ -> k != n }.ifEmpty { listOf(listOf("", "1", "")) }) } }
                if (r[0].isBlank() && prod.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), Arrangement.spacedBy(8.dp)) { prod.take(8).forEach { x -> Chip(x.s("name")) { put(v, rows.mapIndexed { a, y -> if (a == n) listOf(x.s("name"), y[1].ifEmpty { "1" }, Calc.num(x.n("price")).replace(",", "")) else y }) } } }
                Row(Modifier.padding(top = 8.dp, end = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Field(r[1], { cell(1, digits(it)) }, "Pieces", Modifier.weight(.7f), opt = num); Field(r[2], { cell(2, digits(it)) }, "Price of one", Modifier.weight(1.2f), opt = num); Txt(money((r[1].toDoubleOrNull() ?: 0.0) * (r[2].toDoubleOrNull() ?: 0.0)), 15.sp, FontWeight.SemiBold, m = Modifier.weight(1.1f), max = 1) } } } }
        item("add") { Card { Lnk("Add an item", Modifier.padding(horizontal = 8.dp)) { put(v, rows + listOf(listOf("", "1", ""))) } } }
        item("sum") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Field(v["less"].orEmpty(), { put(v + ("less" to digits(it))) }, "Discount, Rs", Modifier.weight(1f), opt = num); Field(v["more"].orEmpty(), { put(v + ("more" to digits(it))) }, "Delivery and fitting, Rs", Modifier.weight(1f), opt = num) }; Row(Modifier.padding(vertical = 8.dp)) { Chip(now.d("till")?.let { "Valid until ${fmt(it, "d MMM")}" } ?: "Valid until", now.d("till") != null, "calendar") { date = true } }; Field(v["note"].orEmpty(), { put(v + ("note" to it)) }, "Terms: warranty, delivery, payment", Modifier.heightIn(max = 160.dp), one = false); Row(Modifier.padding(top = 12.dp)) { Txt("Total", 18.sp, m = Modifier.weight(1f)); Txt(money(Bill.total(now)), 20.sp, FontWeight.SemiBold, pal.ac) } } } }
        item("go") { val ok = Bill.rows(now).isNotEmpty(); val sums = listOf("Total" to money(Bill.total(now))) + listOfNotNull(("Items" to money(Bill.sum(now))).takeIf { now.n("less") + now.n("more") > 0 }, ("Discount" to money(now.n("less"))).takeIf { now.n("less") > 0 }, ("Delivery and fitting" to money(now.n("more"))).takeIf { now.n("more") > 0 }, now.d("till")?.let { "Valid until" to fmt(it, "d MMMM yyyy") })
            Card { Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp)) { Btn2("WhatsApp text", Modifier.weight(1f)) { if (ok) whatsapp(c, now.s("phone"), "*Quotation*" + (if (now.s("to").isEmpty()) "" else " for ${now.s("to")}") + "\n\n" + Bill.rows(now).joinToString("\n") { "• ${it.first}: ${Calc.num(it.second)} x ${money(it.third)}" } + "\n\n" + sums.joinToString("\n") { "${it.first}: ${it.second}" } + (if (now.s("note").isEmpty()) "" else "\n\n${now.s("note")}")) else Store.toast = Store.Toast("Write an item first") }; Btn("PDF", Modifier.weight(1f), ok) { Bill.share(c, "Quotation", now.s("to"), listOf(listOf("Item", "Pieces", "Price", "Amount")) + Bill.rows(now).map { listOf(it.first, Calc.num(it.second), money(it.third), money(it.second * it.third)) }, sums, now.s("note")) } } } }
    } }
