@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Curves of the economy and candles of a price, drawn by the app. */
object Charts {
    /** One candle: open, high, low, close, between 0 and 100. */
    class Bar(val o: Float, val h: Float, val l: Float, val c: Float)
    /** A line from one place to the other; [x] counts candles. */
    class Line(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val dash: Boolean = true)
    class Zone(val x1: Float, val x2: Float, val y1: Float, val y2: Float)
    class Word(val x: Float, val y: Float, val s: String, val up: Boolean)
    class Pic(val bars: List<Bar>, val lines: List<Line> = emptyList(), val zone: Zone? = null, val words: List<Word> = emptyList(), val other: List<Pair<Float, Float>> = emptyList())

    private fun bars(s: String) = s.trim().split(" ").map { b -> b.split(",").map { it.toFloat() }.let { Bar(it[0], it[1], it[2], it[3]) } }
    private fun ln(x1: Number, y1: Number, x2: Number, y2: Number, dash: Boolean = true) = Line(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), dash)
    private fun word(x: Number, y: Number, s: String, up: Boolean = true) = Word(x.toFloat(), y.toFloat(), s, up)
    private fun zone(x1: Number, x2: Number, y1: Number, y2: Number) = Zone(x1.toFloat(), x2.toFloat(), y1.toFloat(), y2.toFloat())
    /** Three candles from each turning point to the next, so turning point n lies at 3n. */
    fun walk(vararg p: Int): List<Bar> = p.toList().zipWithNext().flatMap { (a, b) -> val d = (b - a).toFloat(); val v = if (Math.abs(d) > 12) listOf(0f, .55f, .42f, 1f) else listOf(0f, .33f, .67f, 1f); v.zipWithNext().mapIndexed { n, (x, y) -> val o = a + d * x; val c = a + d * y; Bar(o, maxOf(o, c) + 1.5f + n % 2, minOf(o, c) - 1.5f - (n + 1) % 2, c) } }

    val Pics: Map<String, Pic> by lazy { mapOf(
        "Reading one candle" to Pic(bars("30,90,15,72 74,92,12,34"), words = listOf(word(0.5, 91, "Highest"), word(0.5, 14, "Lowest", false), word(1.5, 93, "Opened high"), word(1.5, 11, "Closed low", false))),
        "Doji" to Pic(bars("25,34,22,32 32,44,30,42 42,55,40,53 53,70,36,54 54,55,42,44"), words = listOf(word(3.5, 72, "Doji"))),
        "Hammer" to Pic(bars("80,82,68,70 70,72,58,60 60,61,48,50 49,56,20,54 54,68,52,66"), words = listOf(word(3.5, 18, "Hammer", false))),
        "Shooting star" to Pic(bars("20,32,18,30 30,42,28,40 40,52,38,50 51,82,46,47 47,48,32,34"), words = listOf(word(3.5, 84, "Shooting star"))),
        "Hanging man" to Pic(bars("30,42,28,40 40,54,38,52 52,68,50,66 70,74,42,67 66,67,50,52"), words = listOf(word(3.5, 76, "Hanging man"))),
        "Bullish engulfing" to Pic(bars("78,80,66,68 68,69,56,58 56,58,44,46 43,66,41,64 64,78,62,76"), words = listOf(word(3.5, 39, "Swallows the red one", false))),
        "Bearish engulfing" to Pic(bars("22,34,20,32 32,44,30,42 44,56,42,54 57,59,34,36 36,38,22,24"), words = listOf(word(3.5, 61, "Swallows the green one"))),
        "Harami" to Pic(bars("80,82,68,70 70,71,34,36 44,54,42,52 52,64,50,62"), words = listOf(word(2.5, 56, "Small one inside"))),
        "Morning star" to Pic(bars("88,90,76,78 78,79,46,48 42,48,36,44 47,76,45,74 74,86,72,84"), words = listOf(word(2.5, 34, "Star", false))),
        "Evening star" to Pic(bars("12,24,10,22 22,54,21,52 57,64,52,55 53,55,26,28 28,29,14,16"), words = listOf(word(2.5, 66, "Star"))),
        "Three white soldiers" to Pic(bars("60,61,48,50 50,51,38,40 34,52,32,50 46,66,44,64 60,82,58,80")),
        "Three black crows" to Pic(bars("40,52,39,50 50,62,49,60 66,68,48,50 54,56,34,36 40,42,18,20")),
        "Marubozu" to Pic(bars("30,38,26,35 35,40,30,32 32,80,32,80 80,88,76,84"), words = listOf(word(2.5, 30, "No wick at all", false))),
        "Tweezer bottom" to Pic(bars("82,84,68,70 70,71,54,56 56,57,30,36 35,58,30,55 55,72,53,70"), listOf(ln(1.6, 30, 4.4, 30)), words = listOf(word(3, 28, "The same low", false))),
        "Head and shoulders" to Pic(walk(20, 50, 38, 72, 38, 50, 16), listOf(ln(4.5, 38, 18, 38)), words = listOf(word(3, 54, "Shoulder"), word(9, 76, "Head"), word(15, 54, "Shoulder"))),
        "Inverse head and shoulders" to Pic(walk(80, 50, 62, 28, 62, 50, 84), listOf(ln(4.5, 62, 18, 62)), words = listOf(word(3, 46, "Shoulder", false), word(9, 24, "Head", false), word(15, 46, "Shoulder", false))),
        "Double top" to Pic(walk(20, 72, 46, 72, 18), listOf(ln(4, 46, 12, 46), ln(2, 75, 10, 75)), words = listOf(word(3, 77, "1"), word(9, 77, "2"))),
        "Double bottom" to Pic(walk(80, 28, 54, 28, 82), listOf(ln(4, 54, 12, 54), ln(2, 25, 10, 25)), words = listOf(word(3, 23, "1", false), word(9, 23, "2", false))),
        "Ascending triangle" to Pic(walk(25, 70, 40, 70, 52, 70, 62, 92), listOf(ln(2, 73, 20, 73), ln(5, 34, 19, 65)), words = listOf(word(9, 76, "Ceiling"))),
        "Descending triangle" to Pic(walk(75, 30, 60, 30, 48, 30, 38, 8), listOf(ln(2, 27, 20, 27), ln(5, 66, 19, 35)), words = listOf(word(9, 24, "Floor", false))),
        "Bull flag" to Pic(walk(10, 66, 54, 62, 50, 92), listOf(ln(3, 70, 12, 62), ln(5, 51, 13, 45)), words = listOf(word(1.5, 8, "Pole", false), word(8, 72, "Flag"))),
        "Bear flag" to Pic(walk(90, 34, 46, 38, 50, 8), listOf(ln(3, 30, 12, 38), ln(5, 49, 13, 55)), words = listOf(word(1.5, 92, "Pole"), word(8, 28, "Flag", false))),
        "Rising wedge" to Pic(walk(20, 50, 38, 62, 52, 70, 62, 26), listOf(ln(2, 51, 18, 77), ln(5, 32, 19, 62))),
        "Falling wedge" to Pic(walk(80, 50, 62, 38, 48, 30, 38, 74), listOf(ln(2, 49, 18, 23), ln(5, 68, 19, 38))),
        "Market structure" to Pic(walk(20, 46, 32, 62, 46, 80), words = listOf(word(3, 50, "High"), word(6, 28, "Higher low", false), word(9, 66, "Higher high"), word(12, 42, "Higher low", false))),
        "Liquidity sweep" to Pic(walk(64, 36, 52, 36, 50, 24, 78), listOf(ln(2, 33, 16.5, 33)), words = listOf(word(5.5, 31, "Many stops lie here", false), word(15, 20, "Sweep", false))),
        "Market structure shift" to Pic(walk(88, 62, 74, 42, 58, 28, 74), listOf(ln(11, 61, 18, 61)), words = listOf(word(12, 65, "Last high"), word(16.7, 79, "Broken"))),
        "Fair value gap" to Pic(bars("26,36,23,34 34,66,33,64 64,76,52,73 73,75,58,60 60,61,42,47 47,70,45,68 68,86,66,84"), zone = zone(0.5, 5.6, 36, 52), words = listOf(word(3.6, 34, "Nobody traded here", false))),
        "Inverse fair value gap" to Pic(bars("84,86,72,74 74,75,45,47 47,60,40,42 42,50,32,37 37,66,36,64 64,84,62,82 82,83,66,70 70,92,67,90"), zone = zone(0.5, 7.4, 60, 72), words = listOf(word(6.3, 57, "Now a floor", false))),
        "Order block" to Pic(bars("56,58,48,50 50,51,38,41 41,62,40,60 60,80,58,78 78,80,60,62 62,63,42,46 46,66,44,64 64,88,62,86"), zone = zone(1, 6.5, 38, 51), words = listOf(word(2.6, 35, "Last red before the jump", false))),
        "Breaker block" to Pic(walk(40, 70, 50, 78, 28, 50, 10), zone = zone(5, 17, 46, 55), words = listOf(word(6, 43, "Was a floor", false), word(15, 58, "Now a ceiling"))),
        "Balanced price range" to Pic(bars("86,88,74,76 76,77,44,46 46,58,40,42 42,50,36,45 45,80,44,78 78,90,66,88 88,89,62,68 68,94,65,92"), zone = zone(0.5, 7.5, 58, 66), words = listOf(word(2.6, 69, "Two gaps overlap"))),
        "Power of three" to Pic(walk(50, 55, 48, 54, 49, 30, 90), zone = zone(0, 12, 45, 59), words = listOf(word(6, 61, "1 Quiet"), word(14.6, 26, "2 Trap", false), word(15.4, 92, "3 Real move"))),
        "SMT divergence" to Pic(walk(42, 18, 30, 8, 44), listOf(ln(2.5, 14, 9.5, 4), ln(2.5, 63, 9.5, 68)), words = listOf(word(6, 52, "Market B holds", false), word(3, 12, "Market A: new low", false)), other = listOf(0f to 90f, 3f to 66f, 6f to 78f, 9f to 71f, 12f to 95f)),
        "Change in delivery" to Pic(bars("62,64,54,55 55,56,45,46 46,47,33,36 36,52,35,50 50,71,49,69 69,70,60,63 63,86,61,84"), listOf(ln(0, 62, 5.5, 62)), words = listOf(word(1.5, 66, "First red opened here"))),
        "Inside bar" to Pic(bars("34,46,30,44 44,76,42,72 68,70,54,58 58,67,55,64 64,92,62,90"), listOf(ln(1, 76, 5, 76), ln(1, 42, 5, 42)), words = listOf(word(1.5, 80, "Mother"), word(2.9, 51, "Inside", false))),
        "Breakout and retest" to Pic(walk(30, 60, 42, 60, 46, 80, 63, 94), listOf(ln(2, 62, 20, 62)), words = listOf(word(6, 65, "Ceiling"), word(18, 59, "Now a floor", false)))) }

    class Curve(val y: (Double) -> Double, val second: ((Double) -> Double)? = null, val flat: Double? = null, val names: Pair<String, String>? = null)
    val Curves: Map<String, Curve> = mapOf(
        "Phillips curve" to Curve({ .1 + .8 * Math.exp(-3.2 * it) }),
        "Laffer curve" to Curve({ .85 * 4 * it * (1 - it) }),
        "Lorenz curve" to Curve({ Math.pow(it, 2.6) * .95 }, { it * .95 }, names = "Real" to "All equal"),
        "Kuznets curve" to Curve({ .12 + .72 * Math.sin(Math.PI * it) }),
        "J curve" to Curve({ .38 - .9 * it + 1.45 * it * it }, flat = .38),
        "Demand curve" to Curve({ .12 + .8 * Math.pow(1 - it, 1.35) }),
        "Supply curve" to Curve({ .1 + .78 * Math.pow(it, 1.3) }),
        "Production possibility curve" to Curve({ .9 * Math.sqrt(1 - it * it) }),
        "Demand meets supply" to Curve({ .88 - .74 * it }, { .12 + .78 * it }, names = "Demand" to "Supply"))

    /** The calculator that belongs to a page. */
    val Sums = mapOf("CAPM" to "capm", "Beta" to "beta", "Volatility drag" to "voldrag", "Price of higher returns" to "sharpe", "Reverse DCF" to "revdcf", "PEG ratio" to "peg", "ROIC" to "roic", "EPS and buybacks" to "eps", "Size of a position" to "possize", "Reward and risk" to "possize", "What one trade is worth" to "expect", "Discounted cash flow" to "npv", "Break-even" to "even", "Margin and markup" to "margin")
    const val NOTE = "Patterns describe the past, they do not know the future. In a study of Brazilian day traders who kept at it for more than 300 days, 97% lost money. Learn first, practise on paper, and never with money that the house needs. This is knowledge, not advice to buy or sell."

    /** Three names, the right one among them. */
    fun ask(seed: Int): Triple<String, List<String>, Int> { val r = java.util.Random(seed * 7919L + 13); val all = Pics.keys.filter { it != "Reading one candle" }; val right = all[r.nextInt(all.size)]; val l = (all.filter { it != right }.shuffled(r).take(2) + right).shuffled(r); return Triple(right, l, l.indexOf(right)) }
}

private val Up = Color(0xFF22A565); private val Dn = Color(0xFFE5352B)

@Composable fun CandleArt(p: Charts.Pic, tint: Color, words: Boolean = true) { val tm = rememberTextMeasurer(); val ink = pal.ink; val mut = pal.mut
    Canvas(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(210.dp).semantics { contentDescription = "Drawing of candles" }) { val n = p.bars.size; val side = 10.dp.toPx(); val step = minOf((size.width - 2 * side) / n, 64.dp.toPx()); val x0 = (size.width - step * n) / 2; val top = 22.dp.toPx(); val h = size.height - 2 * top
        val lo = minOf(p.bars.minOf { it.l }, p.other.minOfOrNull { it.second } ?: 100f, p.lines.minOfOrNull { minOf(it.y1, it.y2) } ?: 100f); val hi = maxOf(p.bars.maxOf { it.h }, p.other.maxOfOrNull { it.second } ?: 0f, p.lines.maxOfOrNull { maxOf(it.y1, it.y2) } ?: 0f)
        fun y(v: Float) = top + h * (hi - v) / (hi - lo)
        fun x(v: Float) = x0 + step * v
        p.zone?.let { drawRoundRect(tint.copy(alpha = .22f), Offset(x(it.x1), y(it.y2)), Size(x(it.x2) - x(it.x1), y(it.y1) - y(it.y2)), CornerRadius(6.dp.toPx())) }
        p.bars.forEachIndexed { k, b -> val c = if (b.c >= b.o) Up else Dn; val cx = x(k + .5f); val w = (step * .62f).coerceAtMost(26.dp.toPx()); drawLine(c, Offset(cx, y(b.h)), Offset(cx, y(b.l)), 2.dp.toPx(), StrokeCap.Round); val t = y(maxOf(b.o, b.c)); drawRoundRect(c, Offset(cx - w / 2, t), Size(w, maxOf(y(minOf(b.o, b.c)) - t, 2.5.dp.toPx())), CornerRadius(2.dp.toPx())) }
        if (p.other.isNotEmpty()) drawPath(Path().apply { p.other.forEachIndexed { k, (a, b) -> if (k == 0) moveTo(x(a), y(b)) else lineTo(x(a), y(b)) } }, tint, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        p.lines.forEach { drawLine(ink, Offset(x(it.x1), y(it.y1)), Offset(x(it.x2), y(it.y2)), 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 9f))) }
        if (words) p.words.forEach { w -> val t = tm.measure(w.s, TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = Geist)); val tx = (x(w.x) - t.size.width / 2).coerceIn(0f, maxOf(0f, size.width - t.size.width)); val ty = (if (w.up) y(w.y) - t.size.height else y(w.y)).coerceIn(0f, size.height - t.size.height); drawText(t, topLeft = Offset(tx, ty)) } } }

/** A curve that a finger can walk along. */
@Composable fun CurveArt(f: Frames.One, tint: Color) { val q = Charts.Curves[f.name] ?: return; var at by rememberSaveable(f.id) { mutableFloatStateOf(.5f) }; val tm = rememberTextMeasurer(); val ink = pal.ink; val mut = pal.mut; val line = pal.line
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Txt(f.boxes[0], 14.sp, FontWeight.SemiBold)
        Canvas(Modifier.fillMaxWidth().height(220.dp).pointerInput(f.id) { detectHorizontalDragGestures { ch, _ -> at = (ch.position.x / size.width).coerceIn(0f, 1f) } }.pointerInput(f.id) { detectTapGestures { at = (it.x / size.width).coerceIn(0f, 1f) } }.semantics { contentDescription = "Curve of ${f.boxes[0]} and ${f.boxes[1]}" }) { val b = 6.dp.toPx(); val w = size.width - 2 * b; val h = size.height - 2 * b
            fun p(x: Double, y: Double) = Offset((b + w * x).toFloat(), (b + h * (1 - y)).toFloat())
            for (k in 1..3) drawLine(line, p(0.0, k / 4.0), p(1.0, k / 4.0), 1.dp.toPx())
            drawLine(ink, p(0.0, 0.0), p(0.0, 1.0), 2.dp.toPx(), StrokeCap.Round); drawLine(ink, p(0.0, 0.0), p(1.0, 0.0), 2.dp.toPx(), StrokeCap.Round)
            q.flat?.let { drawLine(mut, p(0.0, it), p(1.0, it), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f))) }
            fun path(y: (Double) -> Double) = Path().apply { (0..100).forEach { k -> val o = p(k / 100.0, y(k / 100.0)); if (k == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
            q.second?.let { drawPath(path(it), mut, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = if (f.name == "Lorenz curve") PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null)) }
            drawPath(path(q.y), tint, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            q.names?.let { (a, c) -> val s = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = Geist); val ta = tm.measure(a, s.copy(color = tint)); val tc = tm.measure(c, s.copy(color = mut)); val pa = p(.7, q.y(.7)); val pc = p(.7, q.second!!(.7)); drawText(ta, topLeft = Offset(pa.x + 4.dp.toPx(), pa.y + 10.dp.toPx())); drawText(tc, topLeft = Offset(pc.x - tc.size.width - 8.dp.toPx(), pc.y - tc.size.height)) }
            val o = p(at.toDouble(), q.y(at.toDouble())); drawLine(tint.copy(alpha = .4f), Offset(o.x, b), Offset(o.x, b + h), 1.5.dp.toPx()); drawCircle(Color.White, 10.dp.toPx(), o); drawCircle(tint, 7.dp.toPx(), o) }
        Row { Spacer(Modifier.weight(1f)); Txt(f.boxes[1], 14.sp, FontWeight.SemiBold) }
        val k = if (at < .34f) 2 else if (at < .67f) 3 else 4; Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = .14f)).padding(14.dp)) { Txt(listOf("Left", "Middle", "Right")[k - 2], 13.sp, c = pal.mut); Txt(f.boxes[k], 16.sp, FontWeight.Medium, m = Modifier.padding(top = 2.dp).heightIn(min = 44.dp), lh = 22.sp) }; Txt("Slide your finger along the curve", 13.sp, c = pal.mut) } }

/** Guess the drawing. */
@Composable fun GuessCard() { var n by rememberSaveable { mutableIntStateOf((System.currentTimeMillis() / 1000 % 100000).toInt()) }; var said by rememberSaveable { mutableIntStateOf(-1) }; var good by rememberSaveable { mutableIntStateOf(0) }; var all by rememberSaveable { mutableIntStateOf(0) }; val (name, l, right) = remember(n) { Charts.ask(n) }
    Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) { Row { Txt("Which one is it?", 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); if (all > 0) Txt("$good of $all right", 14.sp, c = pal.mut) }; CandleArt(Charts.Pics.getValue(name), Color(0xFF5B7CFA), said >= 0)
        l.forEachIndexed { k, s -> Row(Modifier.fillMaxWidth()) { Chip(s + if (said >= 0 && k == right) ", right" else "", said == k || said >= 0 && k == right, if (said < 0) null else if (k == right) "check" else if (k == said) "x" else null) { if (said < 0) { said = k; all++; if (k == right) good++ } } } }
        if (said >= 0) { Frames.All.firstOrNull { it.name == name }?.let { Txt(it.ur, 15.sp, c = pal.mut, lh = 21.sp) }; Btn2("Next one", Modifier.fillMaxWidth()) { n++; said = -1 } } } } }
