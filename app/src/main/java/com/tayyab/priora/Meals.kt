@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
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

/** [slots] holds B, L and D for breakfast, lunch and dinner. [tags] are what a diet can rule out. */
data class Dish(val name: String, val local: String, val slots: String, val tags: String, val needs: String, val own: Boolean = false) { val list get() = needs.split(",").map { it.trim() }.filter { it.isNotEmpty() } }
val Diets = listOf("Less salt" to "salty", "Less sugar" to "sweet", "Less spice" to "spicy", "Less fried food" to "fried", "No beef" to "beef", "No mutton" to "mutton", "No chicken" to "chicken", "No fish" to "fish", "No egg" to "egg", "No milk" to "milk", "No wheat" to "wheat")
val Times3 = listOf("B" to "Breakfast", "L" to "Lunch", "D" to "Dinner")
object Kitchen { val base = listOf(
        Dish("Paratha and omelette", "Paratha anda", "B", "egg,wheat,fried", "Flour,Eggs,Onions,Oil"),
        Dish("Potato paratha with yogurt", "Aloo paratha", "B", "wheat,milk,fried", "Flour,Potatoes,Yogurt,Oil"),
        Dish("Radish paratha", "Mooli paratha", "B", "wheat,fried", "Flour,Radish,Oil"),
        Dish("Chickpeas and roti", "Chana roti", "B", "wheat", "Chickpeas,Flour,Onions,Tomatoes"),
        Dish("Halwa puri", "Halwa puri", "B", "wheat,sweet,fried", "Flour,Semolina,Sugar,Chickpeas,Oil"),
        Dish("Toast and eggs", "Double roti anda", "B", "egg,wheat", "Bread,Eggs,Butter"),
        Dish("French toast", "Meetha toast", "B", "egg,milk,wheat,sweet", "Bread,Eggs,Milk,Sugar"),
        Dish("Oats with banana", "Oats aur kela", "B", "milk", "Oats,Milk,Bananas"),
        Dish("Porridge", "Daliya", "B", "milk,wheat", "Porridge,Milk"),
        Dish("Boiled eggs and tea", "Uble anday", "B", "egg,milk", "Eggs,Tea,Milk"),
        Dish("Fruit and yogurt", "Phal aur dahi", "B", "milk", "Fruit,Yogurt"),
        Dish("Sandwich", "Sandwich", "BL", "wheat,egg", "Bread,Eggs,Cucumber,Tomatoes"),
        Dish("Lentils and rice", "Daal chawal", "LD", "", "Lentils,Rice,Onions,Tomatoes,Garlic"),
        Dish("Yellow lentils", "Moong daal", "LD", "", "Moong lentils,Onions,Garlic,Ghee"),
        Dish("White lentils", "Maash ki daal", "LD", "", "Maash lentils,Ginger,Garlic,Green chillies"),
        Dish("Gram lentils with gourd", "Lauki chana daal", "LD", "", "Gram lentils,Bottle gourd,Onions,Tomatoes"),
        Dish("Chickpea curry", "Cholay", "LD", "", "Chickpeas,Onions,Tomatoes,Ginger"),
        Dish("Red beans and rice", "Rajma chawal", "LD", "", "Red beans,Rice,Onions,Tomatoes"),
        Dish("White beans", "Lobia", "LD", "", "White beans,Onions,Tomatoes"),
        Dish("Yogurt curry with fritters", "Kadhi pakora", "LD", "milk,fried", "Yogurt,Gram flour,Onions,Potatoes"),
        Dish("Potatoes and peas", "Aloo matar", "LD", "", "Potatoes,Peas,Onions,Tomatoes"),
        Dish("Potatoes and cauliflower", "Aloo gobi", "LD", "", "Potatoes,Cauliflower,Onions,Tomatoes"),
        Dish("Potatoes and spinach", "Aloo palak", "LD", "", "Potatoes,Spinach,Onions,Garlic"),
        Dish("Potatoes and fenugreek", "Aloo methi", "LD", "", "Potatoes,Fenugreek,Onions"),
        Dish("Potatoes with egg", "Aloo anda", "LD", "egg", "Potatoes,Eggs,Onions,Tomatoes"),
        Dish("Dry potatoes", "Aloo bhujia", "LD", "spicy", "Potatoes,Onions,Tomatoes"),
        Dish("Okra", "Bhindi", "LD", "", "Okra,Onions,Tomatoes"),
        Dish("Bitter gourd", "Karela", "LD", "", "Bitter gourd,Onions,Tomatoes"),
        Dish("Eggplant mash", "Baingan bharta", "LD", "", "Eggplant,Onions,Tomatoes,Green chillies"),
        Dish("Ridge gourd", "Tori", "LD", "", "Ridge gourd,Onions,Tomatoes"),
        Dish("Bottle gourd", "Lauki", "LD", "", "Bottle gourd,Onions,Tomatoes"),
        Dish("Apple gourd", "Tinday", "LD", "", "Apple gourd,Onions,Tomatoes"),
        Dish("Mixed vegetables", "Mix sabzi", "LD", "", "Potatoes,Carrots,Peas,Cauliflower,Onions"),
        Dish("Turnips", "Shaljam", "LD", "", "Turnips,Onions,Tomatoes"),
        Dish("Mustard greens", "Sarson ka saag", "LD", "milk", "Mustard greens,Spinach,Butter,Garlic"),
        Dish("Cabbage and potatoes", "Band gobi aloo", "LD", "", "Cabbage,Potatoes,Onions"),
        Dish("Capsicum and potatoes", "Shimla mirch aloo", "LD", "", "Capsicum,Potatoes,Onions"),
        Dish("Vegetable pulao", "Sabzi pulao", "LD", "", "Rice,Peas,Carrots,Potatoes,Onions"),
        Dish("Chickpea pulao", "Chana pulao", "LD", "", "Rice,Chickpeas,Onions"),
        Dish("Cottage cheese curry", "Paneer handi", "LD", "milk", "Cottage cheese,Onions,Tomatoes,Cream"),
        Dish("Chicken curry", "Murghi ka salan", "LD", "chicken", "Chicken,Onions,Tomatoes,Yogurt"),
        Dish("Chicken karahi", "Chicken karahi", "LD", "chicken,spicy", "Chicken,Tomatoes,Green chillies,Ginger"),
        Dish("Chicken biryani", "Chicken biryani", "LD", "chicken,spicy", "Chicken,Rice,Yogurt,Onions,Tomatoes"),
        Dish("Chicken pulao", "Chicken pulao", "LD", "chicken", "Chicken,Rice,Onions"),
        Dish("Chicken with potatoes", "Aloo chicken", "LD", "chicken", "Chicken,Potatoes,Onions,Tomatoes"),
        Dish("Chicken korma", "Chicken korma", "LD", "chicken,milk", "Chicken,Yogurt,Onions"),
        Dish("Chicken haleem", "Haleem", "LD", "chicken,wheat,spicy", "Chicken,Lentils,Porridge,Onions"),
        Dish("Grilled chicken", "Tikka", "LD", "chicken", "Chicken,Yogurt,Lemons"),
        Dish("Chicken jalfrezi", "Jalfrezi", "LD", "chicken,spicy", "Chicken,Capsicum,Onions,Tomatoes"),
        Dish("Chicken noodles", "Chicken noodles", "LD", "chicken,wheat", "Noodles,Chicken,Carrots,Cabbage"),
        Dish("Chicken fried rice", "Fried rice", "LD", "chicken,egg", "Rice,Chicken,Eggs,Carrots,Capsicum"),
        Dish("Pasta", "Pasta", "LD", "wheat,milk", "Pasta,Tomatoes,Cheese,Capsicum"),
        Dish("Chicken soup", "Yakhni", "LD", "chicken", "Chicken,Garlic,Carrots"),
        Dish("Mince and peas", "Qeema matar", "LD", "beef", "Beef mince,Peas,Onions,Tomatoes"),
        Dish("Mince and potatoes", "Aloo qeema", "LD", "beef", "Beef mince,Potatoes,Onions,Tomatoes"),
        Dish("Beef stew", "Beef salan", "LD", "beef", "Beef,Onions,Tomatoes,Yogurt"),
        Dish("Kebabs and rice", "Shami kabab chawal", "LD", "beef,egg,fried", "Beef,Gram lentils,Eggs,Rice"),
        Dish("Chapli kebabs", "Chapli kabab", "LD", "beef,fried,spicy", "Beef mince,Tomatoes,Onions,Gram flour"),
        Dish("Nihari", "Nihari", "LD", "beef,spicy,salty,wheat", "Beef,Flour,Ginger"),
        Dish("Meat with spinach", "Palak gosht", "LD", "mutton", "Mutton,Spinach,Onions,Garlic"),
        Dish("Mutton curry", "Mutton salan", "LD", "mutton", "Mutton,Onions,Tomatoes,Yogurt"),
        Dish("Mutton karahi", "Mutton karahi", "LD", "mutton,spicy", "Mutton,Tomatoes,Green chillies,Ginger"),
        Dish("Meatball curry", "Kofta", "LD", "beef,egg", "Beef mince,Eggs,Onions,Yogurt"),
        Dish("Fried fish", "Tali machli", "LD", "fish,fried", "Fish,Gram flour,Lemons,Oil"),
        Dish("Fish curry", "Machli ka salan", "LD", "fish", "Fish,Onions,Tomatoes,Yogurt"),
        Dish("Rice with yogurt and salad", "Dahi chawal", "LD", "milk", "Rice,Yogurt,Cucumber"),
        Dish("Lentil soup and salad", "Daal soup", "LD", "", "Lentils,Carrots,Garlic,Lemons"),
        Dish("Khichdi", "Khichdi", "LD", "", "Rice,Moong lentils,Ghee"))
    fun all(m: Extra) = base + m.items.filter { it.kind == "recipe" }.map { i -> Dish(i.s("name"), "", Times3.filter { it.second in i.l("when") }.joinToString("") { it.first }.ifEmpty { "LD" }, i.l("has").joinToString(",") { it.lowercase() }, i.s("needs"), true) }
    private fun words(s: String) = s.lowercase().split(Regex("[,;\\n]+")).map { it.trim() }.filter { it.length > 1 }
    private fun names(d: Dish, w: String): Boolean { val t = (d.name + " " + d.local + " " + d.needs).lowercase(); val stem = w.removeSuffix("es").removeSuffix("s"); return w in t || stem.length > 3 && stem in t || Shop.picture(w).let { p -> p != "🛒" && d.list.any { Shop.picture(it) == p } } }
    /** What everybody at the table may and wants to eat. */
    fun fits(d: Dish, diets: List<Item>): Boolean { val no = diets.flatMap { i -> i.l("avoid").mapNotNull { a -> Diets.firstOrNull { it.first == a }?.second } }.toSet(); if (d.tags.split(",").any { it in no }) return false; return diets.flatMap { words(it.s("never")) + words(it.s("dislike")) }.none { names(d, it) } }
    fun liked(d: Dish, diets: List<Item>) = diets.flatMap { words(it.s("like")) }.any { names(d, it) }
    private val meat = setOf("beef", "mutton", "chicken", "fish"); fun meat(d: Dish) = d.tags.split(",").any { it in meat }
    /** One dish for a slot: not one of [recent], and meat not at both meals of a day. */
    fun pick(l: List<Dish>, slot: String, recent: List<String>, day: List<Dish>, diets: List<Item>, r: java.util.Random): Dish? { val x = l.filter { slot in it.slots }; val fresh = x.filter { it.name !in recent }.ifEmpty { x.filter { it.name !in recent.takeLast(1) } }.ifEmpty { x }; val s = fresh.filter { d -> day.none { it.name == d.name } && !(meat(d) && day.any(::meat)) }.ifEmpty { fresh }; if (s.isEmpty()) return null; val w = s.flatMap { d -> List(if (liked(d, diets)) 3 else 1) { d } }; return w[r.nextInt(w.size)] }
    fun plan(all: List<Dish>, diets: List<Item>, from: LocalDate, days: Int, seed: Long): Map<LocalDate, Map<String, String>> { val r = java.util.Random(seed); val l = all.filter { fits(it, diets) }; val recent = HashMap<String, ArrayList<String>>(); val o = LinkedHashMap<LocalDate, Map<String, String>>()
        for (n in 0 until days) { val day = ArrayList<Dish>(); val v = LinkedHashMap<String, String>(); for ((k, _) in Times3) { val re = recent.getOrPut(if (k == "B") "B" else "X") { ArrayList() }; pick(l, k, re.takeLast(if (k == "B") 4 else 12), day, diets, r)?.let { v[k] = it.name; day += it; re += it.name } }; o[from.plusDays(n.toLong())] = v }; return o }
    fun of(d: LocalDate, m: Extra = Store.db.more) = m.items.firstOrNull { it.id == "meal/$d" }
    fun set(d: LocalDate, slot: String, name: String) { val o = of(d) ?: Item("meal/$d", "meal", at = System.currentTimeMillis()); val n = if (name.isEmpty()) o.copy(v = o.v - slot) else o.put(slot, name); more { m -> m.copy(items = m.items.filter { it.id != n.id } + (if (n.v.isEmpty()) emptyList() else listOf(n))) } }
    /** What has to be bought for these days, without what is at home. */
    fun buy(days: List<LocalDate>, m: Extra): List<String> { val by = all(m).associateBy { it.name }; val home = home(m); return days.flatMap { d -> of(d, m)?.v?.values.orEmpty().flatMap { by[it]?.list.orEmpty() } }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.filter { it !in home } }
    fun home(m: Extra) = m.items.firstOrNull { it.id == "pantry" }?.l("list").orEmpty()
    fun home(n: String) = more { m -> val o = home(m); m.copy(items = m.items.filter { it.id != "pantry" } + Item("pantry", "pantry", mapOf("list" to (if (n in o) o - n else o + n).joinToString("|")))) }
    /** Dishes by how little is missing. */
    fun cook(m: Extra): List<Pair<Dish, List<String>>> { val h = home(m).toSet(); val diets = m.items.filter { it.kind == "diet" }; return all(m).filter { fits(it, diets) && it.list.isNotEmpty() }.map { d -> d to d.list.filter { it !in h } }.filter { (d, miss) -> miss.size < d.list.size && miss.size <= 2 }.sortedWith(compareBy({ it.second.size }, { -it.first.list.size })) } }

@Composable fun MealsPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val now = LocalDate.now(); var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Plan") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }, if (it.kind == "diet") listOf("for") else emptyList()) }; var diet by remember { mutableStateOf(false) }; if (diet) DietSheet({ diet = false }) { edit = it }; var make by remember { mutableStateOf(false) }; if (make) MakePlan { make = false }; var slot by remember { mutableStateOf<Pair<LocalDate, String>?>(null) }; slot?.let { (d, s) -> PickMeal(d, s) { slot = null } }
    val all = Kitchen.all(m); val by = all.associateBy { it.name }; val diets = m.items.filter { it.kind == "diet" }; val days = m.items.filter { it.kind == "meal" }.mapNotNull { runCatching { LocalDate.parse(it.id.removePrefix("meal/")) }.getOrNull() }.filter { it >= now }.sorted(); var q by remember { mutableStateOf("") }
    Shell("Meal planner", if (days.isEmpty()) "What do we cook today?" else "Planned until ${fmt(days.last(), "d MMMM")}", nav, pad, { IcoBtn("sliders-horizontal", "Diet and dislikes", pal.onWall) { diet = true }; IcoBtn("plus", "Add your own dish", pal.onWall) { edit = Items.new("recipe", "when" to "Lunch|Dinner") } }, { Segment(listOf("Plan", "At home", "Dishes"), tab, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { tab = it } }) {
        when (tab) { "Plan" -> { if (days.isEmpty()) first("No more asking every day", "One tap fills a week or a month with breakfast, lunch and dinner. Dislikes and diets are left out, and nothing comes back too soon.", "Make a plan") { make = true }
                else item("do") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).background(pal.card, RoundedCornerShape(18.dp)).padding(10.dp), Arrangement.spacedBy(8.dp)) { Btn2("New plan", Modifier.weight(1f)) { make = true }; Btn("To Groceries", Modifier.weight(1.4f)) { val x = Kitchen.buy(days.filter { it < now.plusDays(7) }, m); if (x.isEmpty()) Store.toast = Store.Toast("Everything is at home") else { Shop.add(x.map { Triple(it, "", 0.0) }); Store.toast = Store.Toast("${plural(x.size, "thing")} for 7 days added") } } } }
                items(days, { it.toString() }) { d -> val v = Kitchen.of(d, m); val today = d == now; Card(Modifier.animateItem()) { Row(Modifier.padding(start = 16.dp, end = 12.dp, top = 3.dp, bottom = 3.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { if (today) Box(Modifier.background(Gold, RoundedCornerShape(8.dp)).padding(horizontal = 9.dp, vertical = 2.dp)) { Txt("Today", 13.sp, FontWeight.SemiBold, Color(0xFF241C05)) }; Txt(if (today) fmt(d, "EEEE") else dayName(d), 16.sp, FontWeight.SemiBold) }
                    Times3.forEach { (k, n) -> val x = v?.s(k).orEmpty(); Row(Modifier.fillMaxWidth().clickable { slot = d to k }.padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Txt(n, 14.sp, c = pal.mut, m = Modifier.width(84.dp)); Column(Modifier.weight(1f)) { Txt(x.ifEmpty { "Choose" }, 16.sp, if (x.isEmpty()) FontWeight.Normal else FontWeight.Medium, if (x.isEmpty()) pal.mut else pal.ink); by[x]?.local?.takeIf { it.isNotEmpty() && it != x }?.let { Txt(it, 13.sp, c = pal.mut) } }; Ico("chevron-right", 16.dp, pal.mut) } } } } }
            "At home" -> { val h = Kitchen.home(m); val list = (all.flatMap { it.list }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }); item("have") { Card { Txt("Tap what you have at home", 16.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { list.take(42).forEach { n -> Chip("${Shop.picture(n)} $n", n in h) { Kitchen.home(n) } } } } }
                val c = Kitchen.cook(m); item("ch") { Head("You can cook", c.count { it.second.isEmpty() }) }; if (c.isEmpty()) item("cn") { Card { Txt("Mark a few things and see what they make.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)) } }; items(c.take(30), { it.first.name }) { (d, miss) -> Card(Modifier.animateItem()) { Line2(d.name, listOfNotNull(d.local.takeIf { it.isNotEmpty() && it != d.name }, if (miss.isEmpty()) "everything is here" else "buy ${miss.joinToString(" and ").lowercase()}").joinToString(", "), icon = "cooking-pot", right = { IcoBtn("calendar-plus", "Cook ${d.name} today", pal.ac) { val s = if ("D" in d.slots) "D" else d.slots.take(1); val o = m.items; Kitchen.set(now, s, d.name); Store.toast = Store.Toast("Today's ${Times3.first { it.first == s }.second.lowercase()}") { more { it.copy(items = o) } } } }) { val s = if ("D" in d.slots) "D" else d.slots.take(1); slot = now to s } } } }
            else -> { item("q") { Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp).background(pal.card, RoundedCornerShape(14.dp)).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Search dishes", Modifier.weight(1f).padding(vertical = 7.dp), box = false) } }
                items(all.filter { q.isBlank() || (it.name + " " + it.local + " " + it.needs).contains(q.trim(), true) }, { it.name + it.own }) { d -> val ok = Kitchen.fits(d, diets); Card { Line2(d.name, listOfNotNull(d.local.takeIf { it.isNotEmpty() && it != d.name }, if (ok) d.list.joinToString(", ").lowercase() else "left out by your diet or dislikes").joinToString(". "), icon = if (d.own) "chef-hat" else "utensils-crossed", hot = !ok) { if (d.own) edit = m.items.firstOrNull { it.kind == "recipe" && it.s("name") == d.name } else { more { x -> val o = x.items.firstOrNull { it.id == "diet/all" } ?: Item("diet/all", "diet"); val w = o.s("dislike").split(",").map { it.trim() }.filter { it.isNotEmpty() }; val z = o.put("dislike", (if (d.name in w) w - d.name else w + d.name).joinToString(", ")); x.copy(items = x.items.filter { it.id != z.id } + z) }; Store.toast = Store.Toast(if (ok) "${d.name} is left out from now on" else "Changed") } } } } } } } }
@Composable private fun MakePlan(close: () -> Unit) { val now = LocalDate.now(); var n by remember { mutableIntStateOf(7) }; var keep by remember { mutableStateOf(true) }; val m = Store.db.more; val diets = m.items.filter { it.kind == "diet" }; Sheet("Make a plan", close) { FlowRow(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) { listOf(7 to "One week", 14 to "Two weeks", 30 to "One month").forEach { (d, t) -> Chip(t, n == d) { n = d } } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Keep the meals already planned", 16.sp, m = Modifier.weight(1f)); Onoff(keep) { keep = it } }; Txt("${Kitchen.all(m).count { Kitchen.fits(it, diets) }} dishes fit your table" + if (diets.isEmpty()) ". Set diets and dislikes with the sliders at the top." else ".", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp))
    Btn("Fill the days", Modifier.fillMaxWidth().padding(20.dp)) { val o = m.items; val p = Kitchen.plan(Kitchen.all(m), diets, now, n, System.nanoTime()); more { x -> val new = p.map { (d, v) -> val old = if (keep) x.items.firstOrNull { it.id == "meal/$d" }?.v.orEmpty() else emptyMap(); Item("meal/$d", "meal", v + old, at = System.currentTimeMillis()) }; val ids = new.map { it.id }.toSet(); x.copy(items = x.items.filter { it.id !in ids && !(it.kind == "meal" && it.id < "meal/${now.minusDays(60)}") && !(!keep && it.kind == "meal" && it.id >= "meal/$now") } + new) }; close(); Store.toast = Store.Toast("Your plan is ready") { more { it.copy(items = o) } } } } }
@Composable private fun PickMeal(d: LocalDate, s: String, close: () -> Unit) { val m = Store.db.more; val diets = m.items.filter { it.kind == "diet" }; val all = Kitchen.all(m).filter { s in it.slots && Kitchen.fits(it, diets) }; var q by remember { mutableStateOf("") }; val cur = Kitchen.of(d, m)?.s(s).orEmpty(); Sheet("${Times3.first { it.first == s }.second}, ${dayIn(d)}", close) { Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp)) { Btn("Change it", Modifier.weight(1f)) { val near = (-6L..6L).flatMap { Kitchen.of(d.plusDays(it), m)?.v?.values.orEmpty() }; Kitchen.pick(all, s, near + cur, emptyList(), diets, java.util.Random())?.let { Kitchen.set(d, s, it.name) } }; if (cur.isNotEmpty()) Btn2("Clear", Modifier.weight(1f)) { Kitchen.set(d, s, ""); close() } }
    if (cur.isNotEmpty()) Txt(cur, 20.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)); Field(q, { q = it }, "Search, or write your own", Modifier.padding(horizontal = 20.dp, vertical = 6.dp)); if (q.isNotBlank() && all.none { it.name.equals(q.trim(), true) }) Lnk("Use \"${q.trim()}\"", Modifier.padding(horizontal = 12.dp)) { Kitchen.set(d, s, q.trim()); close() }
    all.filter { q.isBlank() || (it.name + " " + it.local).contains(q.trim(), true) }.take(40).forEach { x -> Option(x.name, x.name == cur, sub = x.local.takeIf { it.isNotEmpty() && it != x.name }) { Kitchen.set(d, s, x.name); close() } } } }
@Composable private fun DietSheet(close: () -> Unit, edit: (Item) -> Unit) { val m = Store.db.more; Sheet("Diet and dislikes", close) { Txt("One card for the whole house, and one for each person who needs it. The plan fits everybody.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp), lh = 20.sp)
    (listOf("all" to "Everybody") + m.people.map { it.id to it.name }).forEach { (id, n) -> val i = m.items.firstOrNull { it.id == "diet/$id" }; Option(n, false, if (id == "all") "house" else "user", sub = listOfNotNull(i?.l("avoid")?.joinToString(", ")?.ifEmpty { null }, i?.s("never")?.ifEmpty { null }?.let { "never $it" }, i?.s("dislike")?.ifEmpty { null }?.let { "dislikes $it" }, i?.s("like")?.ifEmpty { null }?.let { "likes $it" }).joinToString("; ").ifEmpty { "Nothing set" }) { edit(i ?: Item("diet/$id", "diet", mapOf("for" to n))); close() } }
    Txt("The app goes by the usual recipe. With an allergy, check every ingredient yourself. What to eat for an illness is for the doctor to say.", 13.sp, c = pal.mut, m = Modifier.padding(20.dp), lh = 18.sp) } }

// ---- what was good, and where ----
val Tastes = listOf("Tea" to "☕", "Breakfast" to "🍳", "Karahi" to "🍲", "Biryani" to "🍚", "BBQ" to "🍢", "Burger" to "🍔", "Pizza" to "🍕", "Fish" to "🐟", "Street food" to "🥙", "Sweet" to "🍨", "Drink" to "🥤", "Other" to "🍽️")
@Composable fun TastePage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val c = LocalContext.current; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var q by remember { mutableStateOf("") }; var t by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }; val all = m.items.filter { it.kind == "dish" }; val snap = rememberCamera { f -> edit = Items.new("dish", "date" to now.toString()).copy(files = listOf(f)) }; val new = { edit = Items.new("dish", "date" to now.toString()) }
    val l = all.filter { (t.isEmpty() || it.s("type") == t) && (q.isBlank() || q.trim().lowercase().split(" ").all { w -> w in (it.s("what") + " " + it.s("place") + " " + it.s("type") + " " + it.s("where") + " " + it.s("note")).lowercase() }) }.sortedWith(compareByDescending<Item> { it.n("stars") }.thenByDescending { it.s("date") }); fun face(i: Item) = Tastes.firstOrNull { it.first == i.s("type") }?.second ?: "🍽️"
    Shell("Food diary", if (all.isEmpty()) "Where was that good tea?" else "${plural(all.size, "taste")}, ${plural(all.map { it.s("place").lowercase() }.filter { it.isNotEmpty() }.distinct().size, "place")}", nav, pad, { IcoBtn("camera", "Quick card with a photo", pal.onWall, on = snap); IcoBtn("plus", "Add a taste", pal.onWall, on = new) }) {
        if (all.isEmpty()) first("Good food is easy to forget", "The tea of one hotel, the karahi of another. Keep the place, the dish and your stars, and find it when you are hungry.", "Add the first one", new)
        else { item("q") { Column { Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp).background(pal.card, RoundedCornerShape(14.dp)).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Tea, karahi, or a place", Modifier.weight(1f).padding(vertical = 7.dp), box = false); if (q.isNotEmpty()) IcoBtn("x", "Clear search", pal.mut) { q = "" } }
            val have = Tastes.filter { x -> all.any { it.s("type") == x.first } }; if (have.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp)) { have.forEach { (k, e) -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip("$e $k", t == k) { t = if (t == k) "" else k } } } } } }
            val best = l.firstOrNull()?.takeIf { it.n("stars") >= 4 && (t.isNotEmpty() || q.isNotBlank()) }; if (best != null) item("best") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).clickable { edit = best }.padding(18.dp)) { Txt("The best ${t.ifEmpty { q.trim() }.lowercase()} so far", 15.sp, c = Color.White.copy(alpha = .75f)); Txt(best.s("what"), 23.sp, FontWeight.SemiBold, Color.White); Txt(listOf(best.s("place"), best.s("where")).filter { it.isNotEmpty() }.joinToString(", "), 16.sp, c = Gold) } }
            if (l.isEmpty()) item("no") { Empty("Nothing found", "Try another word.") }
            items(l, { it.id }) { i -> Card(Modifier.animateItem()) { Row(Modifier.fillMaxWidth().clickable { edit = i }.padding(horizontal = 12.dp, vertical = 6.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically) { if (i.files.any(Att::isPicture)) Pic(i.files, "utensils", Modifier.size(66.dp), 260) else Box(Modifier.size(66.dp).background(pal.ac.copy(alpha = .12f), RoundedCornerShape(12.dp)), Alignment.Center) { Txt(face(i), 30.sp, lh = 38.sp) }
                Column(Modifier.weight(1f)) { Txt(i.s("what"), 17.sp, FontWeight.SemiBold, max = 2, lh = 22.sp); Txt(listOf(i.s("place"), i.s("where")).filter { it.isNotEmpty() }.joinToString(", "), 14.sp, c = pal.mut, max = 2, lh = 18.sp); Row(Modifier.padding(top = 3.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { if (i.n("stars") > 0) Stars(i.n("stars").toInt(), 15.dp); if (i.s("again") == "No") Txt("not again", 13.sp, FontWeight.Medium, Prio[0]); if (i.n("price") > 0) Txt(money(i.n("price")), 13.sp, c = pal.mut) } }
                IcoBtn("map-pin", "Open ${i.s("place")} on the map", pal.ac) { Ways.search(c, i.s("geo").ifEmpty { listOf(i.s("place"), i.s("where")).filter { it.isNotEmpty() }.joinToString(", ") }) } } } } } } }
