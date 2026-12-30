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

/** Calculators for electricity and computers, and the fuller statistics. */
object Lab {
    private fun i(k: String, l: String, d: String = "") = Calc.In(k, l, d)
    private fun t(k: String, l: String, d: String) = Calc.In(k, l, d, text = true)
    private fun f(d: Double, n: Int = 2) = Calc.num(d, n)
    private fun rs(d: Double) = if (d.isNaN() || d.isInfinite()) "–" else "Rs " + Calc.num(d, 0)
    private infix fun Double.by(b: Double) = if (b == 0.0) Double.NaN else this / b
    private const val SAFE = "A first estimate. A qualified electrician must confirm wire, breaker and earthing before any work."
    /** Copper wire in a pipe: size in mm² and the amps it carries, already lowered for 45 °C. */
    val Wires = listOf(1.5 to 13.0, 2.5 to 19.0, 4.0 to 25.0, 6.0 to 32.0, 10.0 to 45.0, 16.0 to 60.0, 25.0 to 80.0, 35.0 to 99.0, 50.0 to 119.0, 70.0 to 151.0, 95.0 to 182.0)
    val Breakers = listOf(6, 10, 16, 20, 25, 32, 40, 50, 63, 80, 100, 125, 160, 200)
    /** The smallest breaker with a quarter to spare. */
    fun breaker(a: Double) = Breakers.firstOrNull { it >= a * 1.25 - 1e-9 }
    /** The smallest wire that carries the breaker and loses no more than [drop] percent. Null when none is thick enough. */
    fun wire(a: Double, metres: Double, volt: Double, drop: Double): Pair<Double, Double>? { val b = breaker(a) ?: return null; return Wires.firstOrNull { (mm, amp) -> amp >= b && lost(a, metres, mm) <= volt * drop / 100 } }
    /** Volts lost there and back. */
    fun lost(a: Double, metres: Double, mm: Double) = 2 * metres * a * .0215 / mm
    fun base(s: String, from: Int): java.math.BigInteger? = runCatching { java.math.BigInteger(s.trim().removePrefix("0x").removePrefix("0b").replace(" ", ""), from) }.getOrNull()
    private fun clock(sec: Double) = if (sec.isNaN() || sec.isInfinite()) "–" else if (sec < 60) "${f(sec, 1)} seconds" else if (sec < 3600) "${(sec / 60).toInt()} min ${(sec % 60).toInt()} s" else "${(sec / 3600).toInt()} h ${(sec % 3600 / 60).toInt()} min"
    fun pairs(v: Calc.V): Pair<List<Double>, List<Double>> { val x = Calc.list(v.s("x")); val y = Calc.list(v.s("y")); val n = minOf(x.size, y.size); return x.take(n) to y.take(n) }
    /** Start and slope of the line through points. */
    fun fit(x: List<Double>, y: List<Double>): Pair<Double, Double>? { if (x.size < 2) return null; val mx = x.average(); val my = y.average(); val q = x.sumOf { (it - mx) * (it - mx) }; if (q == 0.0) return null; val b = x.indices.sumOf { (x[it] - mx) * (y[it] - my) } / q; return my - b * mx to b }
    fun quart(l: List<Double>, p: Double): Double { val s = l.sorted(); val k = (s.size - 1) * p; val a = k.toInt(); return s[a] + (k - a) * ((s.getOrNull(a + 1) ?: s[a]) - s[a]) }
    fun bins(l: List<Double>, n: Int): List<Triple<Double, Double, Int>> { if (l.isEmpty()) return emptyList(); val lo = l.min(); val hi = l.max(); if (lo == hi) return listOf(Triple(lo, hi, l.size)); val w = (hi - lo) / n; return (0 until n).map { k -> val a = lo + k * w; Triple(a, a + w, l.count { x -> minOf(((x - lo) / w).toInt(), n - 1) == k }) } }
    private const val E = "Electric"; private const val C = "Computer"; private const val A = "Analysis"
    /** Student's t for 95%, for few values. */
    private fun t95(df: Int) = listOf(12.706, 4.303, 3.182, 2.776, 2.571, 2.447, 2.365, 2.306, 2.262, 2.228, 2.201, 2.179, 2.160, 2.145, 2.131, 2.120, 2.110, 2.101, 2.093, 2.086, 2.080, 2.074, 2.069, 2.064, 2.060, 2.056, 2.052, 2.048, 2.045).getOrElse(df - 1) { 1.96 + 2.4 / df }

    val Forms: List<Calc.Form> = listOf(
        Calc.Form("load", E, "Load of the house", "house", listOf(i("l", "LED lights, 10 W", "8"), i("fa", "Fans, 70 W", "4"), i("ac", "ACs of 1.5 ton, 1600 W", "1"), i("fr", "Fridges, 150 W", "1"), i("tv", "TVs, 110 W", "1"), i("ir", "Irons, 1200 W", "0"), i("mo", "Water pumps, 750 W", "0"), i("x", "Other things, watt", "0"), i("s", "Running at the same time, percent", "80")), "Motors in pumps, fridges and ACs draw several times more for a moment when they start.") { v ->
            val w = v.n("l") * 10 + v.n("fa") * 70 + v.n("ac") * 1600 + v.n("fr") * 150 + v.n("tv") * 110 + v.n("ir") * 1200 + v.n("mo") * 750 + v.n("x"); val r = w * v.n("s") / 100
            listOf("Running load" to f(r, 0) + " W", "Everything connected" to f(w, 0) + " W", "Current at 230 V" to f(r / 230 / .9, 1) + " A", "Inverter, at least" to f(Math.ceil(r * 1.25 / 500) * .5, 1) + " kW") },
        Calc.Form("amps", E, "Watt, ampere, volt", "zap", listOf(i("w", "Load, watt", "3000"), i("v", "Volt", "230"), i("p", "Power factor, 0.5 to 1", "0.9"), Calc.In("h", "Supply", "Single phase", of = listOf("Single phase", "Three phase")))) { v ->
            val k = if (v.s("h") == "Three phase") Math.sqrt(3.0) else 1.0; val a = v.n("w") by (v.n("v") * v.n("p") * k); listOf("Current" to f(a) + " A", "Apparent power" to f(v.n("w") by v.n("p"), 0) + " VA", "Units in one hour" to f(v.n("w") / 1000) + " kWh") },
        Calc.Form("wire", E, "Wire and breaker size", "unplug", listOf(i("w", "Load, watt", "2000"), i("l", "Length one way, feet", "50"), i("v", "Volt", "230"), i("p", "Power factor", "0.9"), i("d", "Voltage loss allowed, percent", "3")), "$SAFE Copper wire in a pipe at 45 °C.") { v ->
            val a = v.n("w") by (v.n("v") * v.n("p")); val m = v.n("l") * .3048; val b = if (a.isNaN()) null else breaker(a); val x = if (a.isNaN()) null else wire(a, m, v.n("v"), v.n("d"))
            listOf("Wire" to (x?.let { "${f(it.first)} mm²" } ?: "Ask an electrician"), "Breaker" to (b?.let { "$it A" } ?: "Ask an electrician"), "Current" to f(a) + " A", "Loss on the way" to (x?.let { "${f(lost(a, m, it.first), 1)} V, ${f(lost(a, m, it.first) * 100 by v.n("v"), 1)}%" } ?: "–"), "This wire carries" to (x?.let { "${f(it.second, 0)} A" } ?: "–")) },
        Calc.Form("ebill", E, "Electricity bill from units", "receipt", listOf(i("a", "Meter before", "0"), i("b", "Meter now", "300"), i("r", "Rate, Rs a unit"), i("x", "Fixed charges, Rs", "0"), i("t", "Taxes on it, percent", "0")), "Rates change often and depend on your slab. Take them from your last bill.") { v ->
            val u = v.n("b") - v.n("a"); val e = u * v.n("r"); val s = (e + v.n("x")) * (1 + v.n("t") / 100); listOf("Bill, about" to rs(s), "Units" to f(u, 0), "Electricity only" to rs(e), "One unit really costs" to "Rs " + f(s by u)) },
        Calc.Form("invsize", E, "Inverter or UPS size", "zap", listOf(i("w", "Running load, watt", "1500"), i("m", "Biggest motor or AC, watt", "0"), i("s", "It starts with so many times", "3"), i("r", "Reserve, percent", "25")), "An inverter AC starts softly: take 1.2 instead of 3.") { v ->
            val need = v.n("w") * (1 + v.n("r") / 100); val peak = v.n("w") + v.n("m") * (v.n("s") - 1).coerceAtLeast(0.0); listOf("Inverter, at least" to f(Math.ceil(need / 500) * .5, 1) + " kW", "For a moment it must give" to f(maxOf(peak, need), 0) + " W", "In VA, power factor 0.8" to f(need / .8, 0) + " VA") },
        Calc.Form("bank", E, "Batteries in series and parallel", "layers", listOf(i("v", "One battery, volt", "12"), i("h", "One battery, Ah", "200"), i("s", "In series", "4"), i("p", "Rows in parallel", "1"), i("d", "Usable, percent", "50")), "Lead-acid is usually used to about 50%, lithium (LiFePO4) to about 90%. Only connect equal batteries of the same age.") { v ->
            val k = v.n("v") * v.n("s") * v.n("h") * v.n("p") / 1000; listOf("Voltage" to f(v.n("v") * v.n("s")) + " V", "Capacity" to f(v.n("h") * v.n("p")) + " Ah", "Energy" to f(k) + " kWh", "Of it usable" to f(k * v.n("d") / 100) + " kWh", "Batteries" to f(v.n("s") * v.n("p"), 0)) },
        Calc.Form("charge", E, "Charging time of a battery", "timer", listOf(i("h", "Battery, Ah", "100"), i("n", "Charge now, percent", "20"), i("g", "Charge to, percent", "100"), i("a", "Charger, ampere", "50"), i("e", "Efficiency, percent", "95")), "Never charge with more ampere than the battery allows.") { v ->
            val x = v.n("h") * (v.n("g") - v.n("n")) / 100; val h = x by (v.n("a") * v.n("e") / 100); listOf("Takes about" to if (h.isNaN() || h < 0) "–" else clock(h * 3600), "Goes in" to f(x) + " Ah", "Charging rate" to f(v.n("a") by v.n("h"), 2) + " C") },
        Calc.Form("motor", E, "Motor and water pump", "wrench", listOf(i("p", "Horsepower", "1"), i("v", "Volt", "230"), i("e", "Efficiency, percent", "75"), i("f", "Power factor", "0.8"), i("h", "Hours a day", "1"), i("r", "Rs a unit", "0"))) { v ->
            val w = v.n("p") * 746 by (v.n("e") / 100); val a = w by (v.n("v") * v.n("f")); listOf("Draws" to f(w, 0) + " W", "Current" to f(a, 1) + " A", "When it starts, up to" to f(a * 6, 0) + " A", "Units a month" to f(w * v.n("h") * 30 / 1000, 1), "Costs a month" to rs(w * v.n("h") * 30 / 1000 * v.n("r"))) },
        Calc.Form("download", C, "Download time", "download", listOf(i("g", "Size, GB", "5"), i("s", "Internet, Mbps", "20"), i("e", "Really reached, percent", "85")), "Mbps are bits. Eight bits are one byte, so 20 Mbps load 2.5 MB a second at best.") { v ->
            val m = v.n("s") * v.n("e") / 100 / 8; listOf("Takes" to clock(v.n("g") * 1000 by m), "Speed" to f(m) + " MB a second", "In one hour" to f(m * 3.6) + " GB") },
        Calc.Form("cctv", C, "CCTV storage", "video", listOf(i("n", "Cameras", "4"), i("b", "One camera, Mbps", "4"), i("h", "Hours a day", "24"), i("d", "Days to keep", "15")), "Usual with H.264: 2 MP about 4 Mbps, 4 MP about 6 to 8. H.265 needs roughly half.") { v ->
            val g = v.n("n") * v.n("b") / 8 * 3600 * v.n("h") / 1000; val tb = g * v.n("d") / 1000; listOf("Hard disk" to f(tb) + " TB", "Buy" to (listOf(1, 2, 4, 6, 8, 10, 12, 16, 20).firstOrNull { it * .93 >= tb }?.let { "$it TB" } ?: "More than one disk"), "A day" to f(g, 0) + " GB", "Internet to watch all" to f(v.n("n") * v.n("b"), 0) + " Mbps up") },
        Calc.Form("store", C, "What fits on a disk", "package", listOf(i("g", "Disk, GB", "256"), i("u", "System and apps, GB", "40"), i("p", "One photo, MB", "4"), i("v", "One minute of video, MB", "130"), i("s", "One song, MB", "5"))) { v ->
            val m = (v.n("g") * .93 - v.n("u")).coerceAtLeast(0.0) * 1000; listOf("Photos" to f(m by v.n("p"), 0), "Or hours of video" to f((m by v.n("v")) / 60, 0), "Or songs" to f(m by v.n("s"), 0), "Really free" to f(m / 1000, 0) + " GB") },
        Calc.Form("bases", C, "Binary, hex and decimal", "hash", listOf(Calc.In("x", "Number", "255", word = true), Calc.In("b", "Written as", "Decimal", of = listOf("Decimal", "Binary", "Hex", "Octal")))) { v ->
            val n = base(v.s("x"), when (v.s("b")) { "Binary" -> 2; "Hex" -> 16; "Octal" -> 8; else -> 10 }); if (n == null) listOf("Result" to "This is not a ${v.s("b").lowercase()} number") else listOf("Decimal" to n.toString(), "Binary" to n.toString(2), "Hex" to n.toString(16).uppercase(), "Octal" to n.toString(8), "Bits it needs" to "${n.bitLength()}") },
        Calc.Form("screen", C, "Screen size and sharpness", "smartphone", listOf(i("w", "Pixels across", "1920"), i("h", "Pixels down", "1080"), i("d", "Diagonal, inch", "24"))) { v ->
            val p = Math.hypot(v.n("w"), v.n("h")); val ppi = p by v.n("d"); listOf("Sharpness" to f(ppi, 0) + " ppi", "Width" to f(v.n("w") by ppi, 1) + " inch, " + f((v.n("w") by ppi) * 2.54, 1) + " cm", "Height" to f(v.n("h") by ppi, 1) + " inch, " + f((v.n("h") by ppi) * 2.54, 1) + " cm", "Megapixels" to f(v.n("w") * v.n("h") / 1e6)) },
        Calc.Form("psu", C, "Power supply of a PC", "zap", listOf(i("c", "Processor, watt", "65"), i("g", "Graphics card, watt", "120"), i("d", "Disks", "2"), i("r", "RAM sticks", "2"), i("f", "Fans", "3"), i("h", "Hours a day", "8"), i("p", "Rs a unit", "0"))) { v ->
            val w = v.n("c") + v.n("g") + v.n("d") * 8 + v.n("r") * 4 + v.n("f") * 3 + 50; listOf("Power supply" to f(Math.ceil(w * 1.4 / 50) * 50, 0) + " W", "Draws at most" to f(w, 0) + " W", "Units a month, half loaded" to f(w * .5 * v.n("h") * 30 / 1000, 1), "Costs a month" to rs(w * .5 * v.n("h") * 30 / 1000 * v.n("p"))) },
        Calc.Form("subnet", C, "IP network", "layout-grid", listOf(Calc.In("x", "Address", "192.168.1.10", word = true), i("p", "Prefix, 1 to 30", "24"))) { v ->
            val b = v.s("x").trim().split(".").mapNotNull { it.toLongOrNull()?.takeIf { x -> x in 0..255 } }; val p = v.n("p").toInt(); if (b.size != 4 || p !in 1..30) listOf("Result" to "Write it as 192.168.1.10 with a prefix from 1 to 30") else { val ip = b.fold(0L) { a, x -> a * 256 + x }; val size = 1L shl (32 - p); val net = ip / size * size; fun s(n: Long) = "${n shr 24 and 255}.${n shr 16 and 255}.${n shr 8 and 255}.${n and 255}"
        listOf("First to last device" to "${s(net + 1)} to ${s(net + size - 2)}", "Devices" to f((size - 2).toDouble(), 0), "Mask" to s((0xFFFFFFFFL shl (32 - p)) and 0xFFFFFFFFL), "Network" to s(net), "Broadcast" to s(net + size - 1)) } },
        Calc.Form("regress", A, "Regression, x gives y", "trending-up", listOf(t("x", "x, such as ad spend", "10 20 30 40 50"), t("y", "y, such as sales", "12 25 31 38 55"), i("p", "Tell y for x of", "60")), "The same number of values in both. Far outside your numbers the line is only a guess.") { v ->
            val (x, y) = pairs(v); val r = fit(x, y); if (r == null) listOf("Result" to "Write at least two different x and their y") else { val (a, b) = r; val my = y.average(); val all = y.sumOf { (it - my) * (it - my) }; val err = x.indices.sumOf { k -> (y[k] - a - b * x[k]).let { it * it } }; listOf("y for x of ${f(v.n("p"))}" to f(a + b * v.n("p")), "Equation" to "y = ${f(b, 3)} x ${if (a < 0) "−" else "+"} ${f(Math.abs(a), 3)}", "One more x changes y by" to f(b, 3), "How well it fits" to if (all == 0.0) "100%" else f((1 - err / all) * 100, 1) + "%", "Pairs used" to "${x.size}") } },
        Calc.Form("weighted", A, "Weighted average", "sliders-horizontal", listOf(t("x", "Values", "80 90 70"), t("y", "Weights, in the same order", "50 30 20")), "Such as the average price of stock: prices above, pieces below.") { v ->
            val (x, w) = pairs(v); val s = w.sum(); listOf("Weighted average" to f(x.indices.sumOf { x[it] * w[it] } by s), "Plain average" to if (x.isEmpty()) "–" else f(x.average()), "Weights together" to f(s), "Value times weight, together" to f(x.indices.sumOf { x[it] * w[it] })) },
        Calc.Form("confid", A, "Confidence interval", "target", listOf(t("x", "Your sample", "12 15 11 19 22 15 14 18")), "With 95% confidence the true average lies between the two numbers, if the sample was taken by chance.") { v ->
            val l = Calc.list(v.s("x")); if (l.size < 2) listOf("Result" to "Write two numbers or more") else { val m = l.average(); val sd = Math.sqrt(l.sumOf { (it - m) * (it - m) } / (l.size - 1)); val e = t95(l.size - 1) * sd / Math.sqrt(l.size.toDouble()); listOf("Average, 95% sure" to "${f(m - e)} to ${f(m + e)}", "Average" to f(m), "Plus or minus" to f(e), "Standard deviation" to f(sd), "Count" to "${l.size}") } },
        Calc.Form("histo", A, "Histogram and quartiles", "chart-column", listOf(t("x", "Your numbers", "12 15 11 19 22 15 14 18 25 16 13 17 20 15"), i("n", "Groups", "5"))) { v ->
            val l = Calc.list(v.s("x")); val n = v.n("n").toInt().coerceIn(2, 20); if (l.isEmpty()) emptyList() else { val a = quart(l, .25); val c = quart(l, .75); val far = l.filter { it < a - 1.5 * (c - a) || it > c + 1.5 * (c - a) }; listOf("Middle half lies" to "${f(a)} to ${f(c)}", "Median" to f(quart(l, .5)), "Unusual values" to if (far.isEmpty()) "None" else far.joinToString(", ") { f(it) }) + bins(l, n).map { (p, q, k) -> "${f(p, 1)} to ${f(q, 1)}" to "$k" } } })
}
