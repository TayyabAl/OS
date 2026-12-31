@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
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

@Composable fun LaundryPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val c = LocalContext.current; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val l = m.items.filter { it.kind == "wash" }; val open = l.filter { !it.on("done") }.sortedBy { it.s("back").ifEmpty { "9" } }; val w = m.clothes.filter { it.wash }; val mon = l.filter { it.s("date").startsWith(YearMonth.now().toString()) }.sumOf { it.n("cost") }
    val new = { edit = Items.new("wash", "date" to now.toString(), "back" to now.plusDays(2).toString()) }
    Shell("Laundry", if (mon > 0) "${money(mon)} this month" else "What went, what came back", nav, pad, { IcoBtn("plus", "Give clothes", pal.onWall, on = new) }) {
        if (l.isEmpty()) first("No more lost shirts", "Note what the dhobi took and when it should be back. The pieces in the wash come from your Wardrobe.", "Give clothes", new)
        if (w.isNotEmpty() && open.isEmpty()) item("w") { Card { Lnk("${plural(w.size, "piece")} from the Wardrobe wait for a wash", Modifier.padding(horizontal = 8.dp)) { edit = Items.new("wash", "date" to now.toString(), "back" to now.plusDays(2).toString(), "n" to "${w.size}", "what" to w.joinToString(", ") { it.name }) } } }
        items(open, { it.id }) { i -> Card(Modifier.animateItem()) { Line2(Items.title(i), listOfNotNull(if (i.n("n") > 0) plural(i.n("n").toInt(), "piece") else null, i.d("back")?.let { "back ${dayIn(it)}" }, i.s("what").ifEmpty { null }).joinToString(", "), icon = "washing-machine", end = if (i.n("cost") > 0) money(i.n("cost")) else "", hot = i.d("back")?.let { it < now } == true) { edit = i }; Row(Modifier.padding(horizontal = 8.dp)) { Lnk("All came back") { val o = Store.db.more; more { x -> x.copy(items = x.items.map { if (it.id == i.id) it.put("done", "1") else it }, clothes = x.clothes.map { it.copy(wash = false) }) }; Store.toast = Store.Toast("Clean and counted") { more { it.copy(items = o.items, clothes = o.clothes) } } }; if (i.s("phone").isNotEmpty()) Lnk("Call") { phone(c, i.s("phone")) } } } }
        val done = l.filter { it.on("done") }.sortedByDescending { it.s("date") }.take(20); if (done.isNotEmpty()) { item("dh") { Head("Came back", done.size) }; items(done, { it.id }) { i -> Card { Line2(Items.title(i), listOfNotNull(i.d("date")?.let { fmt(it, "d MMM") }, if (i.n("n") > 0) plural(i.n("n").toInt(), "piece") else null).joinToString(", "), icon = "circle-check", end = if (i.n("cost") > 0) money(i.n("cost")) else "") { edit = i } } } } } }

@Composable fun GaragePage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val l = m.items.filter { it.kind == "car" }; val new = { edit = Items.new("car", "type" to "Car") }
    Shell("Car and bike", "Fuel, wash, service, papers", nav, pad, { IcoBtn("plus", "Add a vehicle", pal.onWall, on = new) }) { if (l.isEmpty()) first("Know what it really costs", "Every fill, wash and oil change. The app works out kilometres a litre and tells you what comes next.", "Add a vehicle", new)
        items(l, { it.id }) { i -> val f = m.items.filter { it.s("ref") == i.id }; val a = Items.average(f.filter { it.kind == "fuel" }); val mon = f.filter { it.s("date").startsWith(YearMonth.now().toString()) }.sumOf { it.n("cost") }; Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(a?.let { "%.1f km a litre".format(java.util.Locale.ROOT, it) }, if (mon > 0) "${money(mon)} this month" else null, i.s("reg").ifEmpty { null }).joinToString(", "), i.files, if (i.s("type") == "Bike") "bike" else "car") { nav.go("vehicle", i.id) } } } } }
@Composable fun VehiclePage(id: String, nav: Nav, pad: PaddingValues) { val i = Items.find(id); if (i == null) { LaunchedEffect(id) { nav.back() }; return }; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val all = Items.of("fuel") + Items.of("service"); val l = all.filter { it.s("ref") == id }.sortedWith(compareByDescending<Item> { it.s("date") }.thenByDescending { it.at }); val fuel = l.filter { it.kind == "fuel" }; val a = Items.average(fuel); val odo = l.maxOfOrNull { it.n("odo") } ?: 0.0
    fun last(w: String) = l.firstOrNull { it.kind == "service" && it.s("what") == w }
    val wash = last("Wash"); val oil = last("Oil change"); val left = if (oil != null && i.n("oil") > 0 && oil.n("odo") > 0) (oil.n("odo") + i.n("oil") - odo).toInt() else null
    val year = l.filter { it.s("date") >= now.minusYears(1).toString() }.sumOf { it.n("cost") }; val mon = l.filter { it.s("date").startsWith(YearMonth.now().toString()) }.sumOf { it.n("cost") }
    Shell(i.s("name"), listOfNotNull(i.s("reg").ifEmpty { null }, if (odo > 0) "%,d km".format(java.util.Locale.ROOT, odo.toLong()) else null).joinToString(", "), nav, pad, { IcoBtn("pencil", "Change", pal.onWall) { edit = i } }) {
        item("top") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Row { Fact("Average", a?.let { "%.1f km/l".format(java.util.Locale.ROOT, it) } ?: "2 full tanks", Modifier.weight(1f)); Fact("This month", money(mon), Modifier.weight(1f)) }; Row(Modifier.padding(top = 10.dp)) { Fact("Last wash", wash?.d("date")?.let { Life.left(-ChronoUnit.DAYS.between(it, now)) } ?: "Not noted", Modifier.weight(1f)); Fact("Oil change", left?.let { if (it <= 0) "Now" else "in %,d km".format(java.util.Locale.ROOT, it) } ?: oil?.d("date")?.let { fmt(it, "d MMM yyyy") } ?: "Not noted", Modifier.weight(1f), left != null && left <= 300) }
            val p = listOfNotNull(i.d("token")?.let { "Token tax ${fmt(it, "d MMM yyyy")}" }, i.d("cover")?.let { "Insurance until ${fmt(it, "d MMM yyyy")}" }, if (year > mon) "${money(year)} in a year" else null); if (p.isNotEmpty()) Txt(p.joinToString(". "), 14.sp, c = pal.mut, m = Modifier.padding(top = 10.dp)) } } }
        item("add") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).background(pal.card, RoundedCornerShape(18.dp)).padding(10.dp), Arrangement.spacedBy(8.dp)) { Btn("Fuel", Modifier.weight(1f)) { edit = Items.new("fuel", "ref" to id, "date" to now.toString(), "full" to "1") }; Btn2("Wash", Modifier.weight(1f)) { val n = Item(Store.id(), "service", mapOf("ref" to id, "what" to "Wash", "date" to now.toString()), at = System.currentTimeMillis()); Items.save(n); Store.toast = Store.Toast("Clean car noted") { more { x -> x.copy(items = x.items - n) } } }; Btn2("Service", Modifier.weight(1f)) { edit = Items.new("service", "ref" to id, "date" to now.toString(), "what" to "Oil change") } } }
        if (l.isNotEmpty()) item("lh") { Head("Log", l.size) }; items(l, { it.id }) { x -> Card(Modifier.animateItem()) { Line2(if (x.kind == "fuel") (if (x.n("litres") > 0) "${x.s("litres")} litres" else "Fuel") else x.s("what"), listOfNotNull(x.d("date")?.let { fmt(it, "d MMM yyyy") }, if (x.n("odo") > 0) "%,d km".format(java.util.Locale.ROOT, x.n("odo").toLong()) else null, x.s("note").ifEmpty { null }).joinToString(", "), x.files, if (x.kind == "fuel") "fuel" else if (x.s("what") == "Wash") "droplets" else "wrench", if (x.n("cost") > 0) money(x.n("cost")) else "") { edit = x } } } } }

@Composable fun ThingsPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var q by remember { mutableStateOf("") }; val all = m.items.filter { it.kind == "thing" }; val l = all.filter { q.isBlank() || (it.s("name") + it.s("room") + it.s("note") + it.s("shop")).contains(q.trim(), true) }; val new = { edit = Items.new("thing") }
    Shell("Inventory", if (all.isEmpty()) "What is in the house" else "${plural(all.size, "thing")}, ${money(all.sumOf { it.n("price") })}", nav, pad, { IcoBtn("plus", "Add a thing", pal.onWall, on = new) }) { if (all.isEmpty()) first("Where is the warranty card?", "Keep a photo of the thing and its bill, the price, and the day the warranty ends. You are told a month before.", "Add a thing", new)
        if (all.size > 4) item("q") { Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp).background(pal.card, RoundedCornerShape(14.dp)).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Search things", Modifier.weight(1f).padding(vertical = 7.dp), box = false) } }
        l.groupBy { it.s("room").ifEmpty { "Elsewhere" } }.toSortedMap().forEach { (r, x) -> item("h$r") { Head(r, x.size) }; items(x.sortedBy { it.s("name") }, { it.id }) { i -> val d = i.d("till")?.let { ChronoUnit.DAYS.between(now, it) }; Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(d?.let { if (it < 0) "warranty is over" else if (it < 60) "warranty ends in ${plural(it.toInt(), "day")}" else "warranty until ${fmt(i.d("till")!!, "MMM yyyy")}" }, i.s("shop").ifEmpty { null }).joinToString(", "), i.files, "package", if (i.n("price") > 0) money(i.n("price")) else "", d != null && d in 0..30) { edit = i } } } } } }

@Composable fun CleaningPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val l = m.items.filter { it.kind == "clean" }.map { it to Items.nextClean(it, now) }.sortedBy { it.second }; val due = l.count { it.second <= now }; val who = m.people.associateBy { it.id }; val new = { edit = Items.new("clean", "every" to "7") }
    /** Done today. A child who did it earns a star. */
    fun done(i: Item) { val o = Store.db.more.items; val p = who[i.s("who")]; more { x -> x.copy(items = x.items.map { if (it.id == i.id) it.copy(log = (it.log + Entry(now.toString())).takeLast(100)) else it } + (if (p?.kid == true) listOf(Item(Store.id(), "star", mapOf("who" to p.id, "n" to "1", "text" to i.s("name"), "date" to now.toString()))) else emptyList())) }; Store.toast = Store.Toast(if (p?.kid == true) "Done. A star for ${p.name}" else "Done") { more { it.copy(items = o) } } }
    Shell("Cleaning", if (l.isEmpty()) "A clean home, a little each day" else if (due == 0) "Nothing is due" else "${plural(due, "job")} due", nav, pad, { IcoBtn("plus", "Add a job", pal.onWall, on = new) }) { if (l.isEmpty()) { first("A little each day", "Say how often each job comes back and whose turn it is. Children earn stars for theirs.", "Add a job", new); item("std") { Card { Lnk("Start with 8 usual jobs", Modifier.padding(horizontal = 8.dp)) { more { x -> x.copy(items = x.items + listOf(Triple("Sweep and mop", "Whole house", 1), Triple("Clean the bathrooms", "Bathroom", 3), Triple("Kitchen counters and stove", "Kitchen", 1), Triple("Change the bed sheets", "Bedroom", 7), Triple("Dust the shelves", "Lounge", 7), Triple("Clean the fridge", "Kitchen", 30), Triple("Clean the fans", "Whole house", 30), Triple("Wash the water tank", "Outside", 180)).map { (n, r, e) -> Item(Store.id(), "clean", mapOf("name" to n, "room" to r, "every" to "$e"), log = listOf(Entry(now.minusDays((n.length % e).toLong()).toString())), at = System.currentTimeMillis()) }) } } } } }
        item("away") { AwayClothes(nav) }
        items(l, { it.first.id }) { (i, d) -> val late = ChronoUnit.DAYS.between(d, now); Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(who[i.s("who")]?.name, i.s("room").ifEmpty { null }, if (late > 0) "${plural(late.toInt(), "day")} late" else if (late == 0L) "due today" else "in ${plural(-late.toInt(), "day")}").joinToString(", "), icon = "brush-cleaning", hot = late > 0, right = { Tick(i.log.any { it.day == now.toString() }, pal.ac, "Done, ${i.s("name")}", 27.dp) { if (i.log.none { it.day == now.toString() }) done(i) else Items.save(i.copy(log = i.log.filter { it.day != now.toString() })) } }) { edit = i } } } } }

@Composable fun BillsPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val l = m.items.filter { it.kind == "bill" }; val open = l.filter { !it.on("paid") }.sortedBy { it.s("due").ifEmpty { "9" } }; val done = l.filter { it.on("paid") }.sortedByDescending { it.s("due") }; val new = { edit = Items.new("bill", "type" to "Electricity", "due" to now.plusDays(7).toString()) }
    Shell("Bills", if (open.isEmpty()) "Nothing to pay" else "${money(open.sumOf { it.n("sum") })} to pay", nav, pad, { IcoBtn("plus", "Add a bill", pal.onWall, on = new) }) { if (l.isEmpty()) first("Never a late fee", "Add a bill when it comes. You are reminded two days before, and you see how it changes over the months.", "Add a bill", new)
        items(open, { it.id }) { i -> val d = i.d("due"); Card(Modifier.animateItem()) { Line2(i.s("type"), listOfNotNull(d?.let { "by ${dayIn(it)}" }, i.s("no").ifEmpty { null }).joinToString(", "), i.files, "receipt", money(i.n("sum")), d != null && d < now, right = { Tick(false, pal.ac, "Paid, ${i.s("type")}", 26.dp) { Items.save(i.put("paid", "1").copy(log = listOf(Entry(now.toString(), i.n("sum"))))); Store.toast = Store.Toast("Paid") { Items.save(i) } } }) { edit = i } } }
        done.groupBy { it.s("type") }.filter { it.value.size > 1 }.forEach { (t, x) -> val s = x.sortedBy { it.s("due") }; item("t$t") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Row { Txt(t, 16.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); Txt("${money(s.map { it.n("sum") }.average())} on average", 14.sp, c = pal.mut) }; Trend(s.takeLast(12).map { it.n("sum") }, Modifier.padding(top = 8.dp).fillMaxWidth().height(50.dp)) } } } }
        if (done.isNotEmpty()) { item("dh") { Head("Paid", done.size) }; items(done.take(40), { it.id }) { i -> Card { Line2(i.s("type"), i.d("due")?.let { fmt(it, "d MMM yyyy") } ?: "", i.files, "circle-check", money(i.n("sum"))) { edit = i } } } } } }

@Composable fun HelpersPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val c = LocalContext.current; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val l = m.items.filter { it.kind == "helper" }.sortedWith(compareByDescending<Item> { it.n("stars") }.thenBy { it.s("name") }); val new = { edit = Items.new("helper") }
    Shell("Helpers", "The right number, when you need it", nav, pad, { IcoBtn("plus", "Add a helper", pal.onWall, on = new) }) { if (l.isEmpty()) first("Who fixed it last time?", "Plumber, electrician, maid, driver. Their number, what they take, and how good they were.", "Add a helper", new)
        items(l, { it.id }) { i -> val paid = i.log.any { it.day.startsWith(YearMonth.now().toString()) }; val monthly = i.s("job") in listOf("Maid", "Driver", "Milkman", "Gardener", "Dhobi"); Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(i.s("job").ifEmpty { null }, if (i.n("pay") > 0) money(i.n("pay")) else null, i.s("note").ifEmpty { null }).joinToString(", "), icon = "hard-hat", right = { if (i.n("stars") > 0) Stars(i.n("stars").toInt(), 13.dp); if (i.s("phone").isNotEmpty()) IcoBtn("phone", "Call ${i.s("name")}", pal.ac) { phone(c, i.s("phone")) } }) { edit = i }; if (monthly && i.n("pay") > 0) Lnk(if (paid) "${fmt(now, "MMMM")} is paid" else "Pay for ${fmt(now, "MMMM")}", Modifier.padding(horizontal = 8.dp), if (paid) pal.mut else pal.ac) { Items.save(if (paid) i.copy(log = i.log.filter { !it.day.startsWith(YearMonth.now().toString()) }) else i.copy(log = i.log + Entry(now.toString(), i.n("pay")))) } } } } }
