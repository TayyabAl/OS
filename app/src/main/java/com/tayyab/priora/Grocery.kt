@file:OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
package com.tayyab.priora

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

object Shop {
    /** Every aisle with what belongs in it: a picture, then its names in English and Roman Urdu. */
    private val words = listOf(
        "Fruit and vegetables" to "🥔 potato,potatoes,aloo,alu;🧅 onion,onions,pyaz,piyaz;🍅 tomato,tomatoes,tamatar,timatar;🧄 garlic,lehsan,lahsan;🫚 ginger,adrak;🌶️ chilli,chillies,chili,mirch,hari mirch;🥕 carrot,carrots,gajar;🥒 cucumber,cucumbers,kheera,khira;🥬 spinach,palak,lettuce,cabbage,band gobi,saag,salad;🥦 broccoli,cauliflower,gobi,phool gobi;🍆 eggplant,brinjal,baingan;🌽 corn,makai;🫛 peas,matar;🫑 capsicum,shimla mirch;🌿 coriander,dhania,mint,podina,pudina,herbs;🥬 fenugreek,methi,mustard greens,sarson;🥒 okra,bhindi,karela,bitter gourd,tori,ridge gourd,lauki,bottle gourd,kaddu,pumpkin,zucchini,tinday,apple gourd;🥕 radish,mooli,turnip,turnips,shaljam,beetroot,chukandar;🍋 lemon,lemons,lime,nimbu,limu;🍎 apple,apples,saib,seb;🍌 banana,bananas,kela,kelay,kele;🍊 orange,oranges,malta,kinnow,santra;🥭 mango,mangoes,aam;🍇 grapes,grape,angoor;🍓 strawberry,strawberries,berries;🍉 watermelon,tarbooz;🍈 melon,kharbooza,guava,amrood;🍐 pear,pears,nashpati;🍑 peach,peaches,aaroo;🥑 avocado;🍍 pineapple;🌰 dates,khajoor;🍄 mushroom,mushrooms;🥗 fruit,fruits,vegetables,sabzi,phal",
        "Dairy and eggs" to "🥛 milk,doodh,dudh,lassi;🥚 egg,eggs,anda,anday,ande;🧀 cheese,cottage cheese,paneer,cheddar,mozzarella;🧈 butter,makhan;🥣 yogurt,yoghurt,dahi,raita;🍶 cream,malai",
        "Meat and fish" to "🍗 chicken,murghi,murgi;🥩 beef,beef mince,meat,gosht,mutton,qeema,keema,mince,steak;🐟 fish,machli,salmon,tuna;🦐 prawns,shrimp,jheenga;🌭 sausage,sausages,kabab,kebab,nuggets",
        "Bakery" to "🍞 bread,double roti,toast,buns,bun;🫓 roti,naan,chapati,paratha,pita;🍰 cake,pastry;🥐 croissant,croissants,rusk,rusks,papay",
        "Rice, flour and pulses" to "🍚 rice,chawal,basmati;🌾 flour,atta,aata,maida,besan,suji;🥣 porridge;🌾 semolina,gram flour,cornflour;🫘 moong lentils,maash lentils,gram lentils,red lentils,white beans,red beans,lentils,daal,dal,daalein,beans,lobia,chana,channa,chickpeas,rajma;🍝 pasta,spaghetti,macaroni;🍜 noodles;🥣 oats,cereal,cornflakes,daliya",
        "Spices, oil and sauces" to "🫙 oil,tel,ghee,olive oil,cooking oil;🧂 salt,namak;🧂 spice,spices,masala,haldi,turmeric,zeera,cumin,black pepper,kali mirch,garam masala,elaichi,cardamom,laung,clove,cloves,darchini,cinnamon,bay leaf,tez patta;🍬 sugar,cheeni,chini,shakar,gur;🍯 honey,shehad,shahad;🍅 ketchup,sauce,tomato paste,soy sauce;🥫 mayo,mayonnaise,vinegar,sirka,pickle,achar,jam,peanut butter",
        "Drinks" to "🍵 tea,chai,green tea,chai patti,patti;☕ coffee,nescafe;💧 water,pani;🧃 juice,squash,sharbat;🥤 cola,coke,pepsi,sprite,soft drink,cold drink,drink,drinks",
        "Snacks" to "🍪 biscuit,biscuits,cookies,cookie;🥔 chips,crisps,lays,nimko;🍫 chocolate,chocolates;🍬 candy,sweets,mithai,toffee;🍿 popcorn",
        "Dry fruit" to "🥜 nuts,dry fruit,dry fruits,peanuts,almonds,almond,badam,kaju,cashews,pista,pistachios,walnuts,akhrot,moongphali;🌰 dried figs,anjeer,raisins,kishmish,khubani,dried apricots,pine nuts,chilgozay,coconut,nariyal",
        "Frozen" to "🍨 ice cream,icecream;🧊 ice,frozen",
        "House and cleaning" to "🧼 soap,sabun,dish soap;🧴 dishwash,vim,bleach,cleaner,surface cleaner;🧺 detergent,surf,washing powder;🧻 tissue,tissues,toilet paper,kitchen roll;🧽 sponge,scrubber;🗑️ garbage bags,trash bags,shopper;🔋 battery,batteries,cells;💡 bulb,bulbs;🕯️ candles,matchbox,machis",
        "Personal care" to "🧴 shampoo,lotion,conditioner,face wash,sunscreen,cream for skin;🪥 toothpaste,toothbrush;🪒 razor,razors,shaving foam;🧴 perfume,deodorant;💊 medicine,dawai,panadol,vitamins",
        "Bathroom" to "🚿 body wash,shower gel,loofah,bath soap;🪣 bucket,mug,lota,balti;🧻 toilet roll;🧽 toilet brush,toilet cleaner,bathroom cleaner,harpic;🧴 hand wash,handwash,air freshener,phenyl;🧖 towel,towels,tolia,bath mat",
        "For her" to "💄 lipstick,lip gloss,lip balm,makeup,make up,foundation,mascara,eyeliner,kajal,blush,nail polish,makeup remover;🧴 women perfume,ladies perfume,body mist,face cream,hair removing cream,wax;🧷 pads,sanitary pads;👜 bra,bras,underwear,undergarments,nightwear,night suit,handbag;🧣 dupatta,scarf,hijab,abaya,stockings;💍 bangles,choorian,earrings,mehndi,hair pins,hair band",
        "Baby and pets" to "🍼 diapers,diaper,pampers,baby milk,wipes,cerelac;🐱 cat food,dog food,bird food",
    )
    /** What a house buys again and again: the English name and the one used at the shop. */
    val greens = listOf("Potatoes" to "Aloo", "Onions" to "Pyaz", "Tomatoes" to "Tamatar", "Green chillies" to "Hari mirch", "Garlic" to "Lehsan", "Ginger" to "Adrak", "Coriander" to "Dhania", "Mint" to "Podina", "Lemons" to "Limu", "Cucumber" to "Kheera", "Carrots" to "Gajar", "Peas" to "Matar", "Cauliflower" to "Gobi", "Cabbage" to "Band gobi", "Spinach" to "Palak", "Okra" to "Bhindi", "Eggplant" to "Baingan", "Capsicum" to "Shimla mirch", "Bottle gourd" to "Lauki", "Ridge gourd" to "Tori", "Bitter gourd" to "Karela", "Apple gourd" to "Tinday", "Radish" to "Mooli", "Turnips" to "Shaljam", "Fenugreek" to "Methi", "Mustard greens" to "Sarson", "Bananas" to "Kela", "Apples" to "Saib", "Oranges" to "Malta")
    val staples = listOf("Flour" to "Atta", "Rice" to "Chawal", "Ghee" to "Ghee", "Oil" to "Tel", "Sugar" to "Cheeni", "Salt" to "Namak", "Tea" to "Chai patti", "Milk" to "Doodh", "Eggs" to "Anday", "Yogurt" to "Dahi", "Moong lentils" to "Daal moong", "Maash lentils" to "Daal maash", "Gram lentils" to "Daal chana", "Red lentils" to "Daal masoor", "Chickpeas" to "Cholay", "Red beans" to "Rajma", "White beans" to "Lobia", "Gram flour" to "Besan", "Semolina" to "Suji", "Fine flour" to "Maida", "Red chilli" to "Lal mirch", "Turmeric" to "Haldi", "Cumin" to "Zeera", "Black pepper" to "Kali mirch", "Garam masala" to "Garam masala", "Ketchup" to "Ketchup", "Pickle" to "Achar", "Honey" to "Shehad", "Bread" to "Double roti", "Biscuits" to "Biscuit", "Dish soap" to "Bartan ka soap", "Detergent" to "Surf", "Soap" to "Sabun", "Tissues" to "Tissue")
    val meats = listOf("Chicken" to "Murghi", "Boneless chicken" to "Chicken", "Beef" to "Gosht", "Mutton" to "Bakra", "Beef mince" to "Qeema", "Fish" to "Machli", "Nuggets" to "Nuggets", "Kebab" to "Kabab", "Sausages" to "Sausages")
    val spice = listOf("Salt" to "Namak", "Red chilli" to "Lal mirch", "Turmeric" to "Haldi", "Cumin" to "Zeera", "Coriander powder" to "Dhania powder", "Black pepper" to "Kali mirch", "Garam masala" to "Garam masala", "Cardamom" to "Elaichi", "Cloves" to "Laung", "Biryani masala" to "Biryani masala", "Karahi masala" to "Karahi masala", "Ketchup" to "Ketchup", "Pickle" to "Achar")
    val dry = listOf("Almonds" to "Badam", "Cashews" to "Kaju", "Pistachios" to "Pista", "Walnuts" to "Akhrot", "Peanuts" to "Moongphali", "Raisins" to "Kishmish", "Dried figs" to "Anjeer", "Dried apricots" to "Khubani", "Pine nuts" to "Chilgozay", "Dates" to "Khajoor", "Coconut" to "Nariyal")
    val bath = listOf("Bath soap" to "Sabun", "Shampoo" to "Shampoo", "Toothpaste" to "Toothpaste", "Toothbrush" to "Toothbrush", "Hand wash" to "Hand wash", "Body wash" to "Body wash", "Towel" to "Tolia", "Toilet cleaner" to "Harpic", "Toilet paper" to "Tissue", "Toilet brush" to "Brush", "Bucket" to "Balti", "Mug" to "Lota", "Air freshener" to "Khushbu", "Razors" to "Razor")
    val hers = listOf("Women perfume" to "Perfume", "Lipstick" to "Lipstick", "Lip balm" to "Lip balm", "Makeup" to "Makeup", "Kajal" to "Kajal", "Nail polish" to "Nail polish", "Face cream" to "Cream", "Bra" to "Bra", "Undergarments" to "Undergarments", "Nightwear" to "Night suit", "Sanitary pads" to "Pads", "Hair pins" to "Clips", "Bangles" to "Choorian", "Mehndi" to "Mehndi", "Dupatta" to "Dupatta", "Handbag" to "Bag")
    /** The quick lists, each under its own name. */
    val quick = linkedMapOf("Vegetables" to greens, "Staples" to staples, "Meat" to meats, "Masala" to spice, "Dry fruit" to dry, "Bathroom" to bath, "For her" to hers)
    class Price(val name: String, val now: Double, val before: Double, val amount: String, val all: List<Double>)
    /** What things cost the last time and the time before, for the same amount. */
    fun prices(l: List<Task>): List<Price> = l.filter { it.done && it.price > 0 && !it.sample }.groupBy { name(it).lowercase() }.values.map { x -> val s = x.sortedBy { it.doneAt }; val z = s.last(); val same = s.filter { amount(it).equals(amount(z), true) }; Price(name(z), z.price, same.dropLast(1).lastOrNull()?.price ?: 0.0, amount(z), same.map { it.price }.takeLast(10)) }.sortedBy { it.name }
    val aisles = words.map { it.first } + "Other"
    private val tints = listOf(0xFF4CAF6D, 0xFF5AA9E6, 0xFFE5735C, 0xFFD9A05B, 0xFFC9A227, 0xFFE08A2E, 0xFF3FB6B2, 0xFFB57BDC, 0xFFA9713B, 0xFF6CB8E8, 0xFF5C8DF0, 0xFFE77FAE, 0xFF3FA7C9, 0xFFD9406A, 0xFFF0B84B, 0xFF9A9AA0)
    fun tint(aisle: String) = Color(tints[aisles.indexOf(aisle).coerceAtLeast(0)])
    private class Known(val aisle: String, val pic: String)
    private val known = HashMap<String, Known>().apply { words.forEach { (a, l) -> l.split(";").forEach { g -> val (pic, names) = g.split(" ", limit = 2); names.split(",").forEach { n -> put(n, Known(a, pic)) } } } }
    private val longest = known.keys.sortedByDescending { it.length }
    private fun find(name: String): Known? { val n = name.lowercase().trim(); return known[n] ?: longest.firstOrNull { Regex("(?<![\\p{L}])${Regex.escape(it)}(?![\\p{L}])").containsMatchIn(n) }?.let { known[it] } }
    fun aisle(name: String, own: Map<String, String> = emptyMap()) = own[name.lowercase().trim()]?.takeIf { it in aisles } ?: find(name)?.aisle ?: "Other"
    fun picture(name: String) = find(name)?.pic ?: "🛒"

    private const val UNIT = "kg|kilo|kilos|g|gm|gram|grams|l|litre|litres|liter|liters|ml|dozen|darjan|pack|packs|packet|packets|pcs|pieces|bottle|bottles|box|boxes|tin|tins|can|cans|bag|bags|pao|paao|lb|lbs|oz"
    private const val NUM = "\\d+(?:[./]\\d+)?|half|aadha|adha|ek|do|teen"
    private val before = Regex("^(\\d+(?:[./]\\d+)?\\s*(?:$UNIT)\\b|(?:$NUM)\\s+(?:$UNIT)\\b|\\d+(?:[./]\\d+)?\\s*x(?=\\s)|(?:$NUM)(?=\\s))\\s*(?:of\\s+)?(.*\\p{L}.*)$", RegexOption.IGNORE_CASE)
    private val after = Regex("^(.*?\\p{L}.*?)\\s+(?:x\\s*)?((?:$NUM)\\s*(?:$UNIT)?)$", RegexOption.IGNORE_CASE)
    /** "2 kg aloo" is Aloo, 2 kg. So is "aloo 2 kg". */
    fun split(s: String): Pair<String, String> { val t = s.trim(); val m = before.matchEntire(t); val (q, n) = if (m != null) m.groupValues[1] to m.groupValues[2] else after.matchEntire(t)?.let { it.groupValues[2] to it.groupValues[1] } ?: ("" to t)
        return n.trim().replaceFirstChar(Char::uppercase) to q.trim().replace(Regex("(?<=\\d)\\s*x$", RegexOption.IGNORE_CASE), "") }
    private val cost = Regex("(?i)(?:\\b(?:rs|pkr)\\.?\\s*(\\d[\\d,]*(?:\\.\\d+)?)|\\b(\\d[\\d,]*(?:\\.\\d+)?)\\s*(?:rs|pkr|rupay|rupees|rupee|rupaye)\\b)(?:\\s*(?:ka|ki|ke))?")
    /** "aloo 2 kg rs 200" costs 200, and the rest is the thing. */
    fun price(s: String): Pair<String, Double> { val m = cost.find(s) ?: return s to 0.0; return s.removeRange(m.range).replace(Regex("\\s+"), " ").trim() to ((m.groupValues[1].ifEmpty { m.groupValues[2] }).replace(",", "").toDoubleOrNull() ?: 0.0) }
    fun rs(v: Double) = "Rs " + (if (v == Math.floor(v)) "%,d".format(java.util.Locale.ENGLISH, v.toLong()) else "%,.2f".format(java.util.Locale.ENGLISH, v))
    /** What it cost the last time it was bought. */
    fun last(n: String) = Store.db.shop.filter { it.done && it.price > 0 && name(it).equals(n, true) }.maxByOrNull { it.doneAt }
    fun spent(month: String) = Store.db.shop.filter { it.done && !it.sample && dayOf(it.doneAt).toString().startsWith(month) }.sumOf { it.price }
    /** One line may hold many things. "Rice, flour" is two, and so are two lines. */
    fun many(s: String) = s.replace(Regex("(?<=\\d),(?=\\d{3}\\b)"), "").split(Regex("[,\\n;،]|\\s+(?:and|aur)\\s+")).map { it.trim().trimStart('-', '*', '•', ' ') }.filter { it.isNotEmpty() }.map { val (r, p) = price(it); val (n, q) = split(r); Triple(n, q, p) }.filter { it.first.isNotEmpty() }

    fun add(l: List<Triple<String, String, Double>>) { var new = 0; val same = ArrayList<String>()
        l.forEach { (n, q, p) -> val old = open().firstOrNull { name(it).equals(n, true) }
            if (old != null) { if (q.isNotEmpty() || p > 0) Store.change(old.id) { it.copy(t = n, note = q.ifEmpty { amount(it) }, price = if (p > 0) p else it.price) }; same += n }
            else { val now = System.currentTimeMillis(); Store.add(Task(Store.id(), n, q, kind = "grocery", rem = null, at = now, order = now + new, price = if (p > 0) p else last(n)?.takeIf { amount(it).equals(q, true) }?.price ?: 0.0)); new++ } }
        if (same.isNotEmpty() && new == 0) Store.toast = Store.Toast("${same.joinToString(", ")} ${if (same.size == 1) "is" else "are"} already on the list") }
    /** Claude may write the amount into the name, so both places are looked at. */
    fun name(t: Task) = split(t.t).first
        fun amount(t: Task) = t.note.ifEmpty { split(t.t).second }
    fun open() = Store.db.shop.filter { !it.done }
        fun cart() = Store.db.shop.filter { it.done && it.doneAt > Store.db.cartAt }.sortedByDescending { it.doneAt }
    fun take(id: String) { val now = System.currentTimeMillis(); Store.edit(listOf(Sync.cmd("item_close", JSONObject().put("id", id)))) { d -> d.copy(tasks = d.tasks.map { if (it.id == id) it.copy(done = true, doneAt = now) else it }) } }
    fun empty() { val was = Store.db.cartAt; Store.edit { it.copy(cartAt = System.currentTimeMillis()) }; Store.toast = Store.Toast("Cart emptied") { Store.edit { it.copy(cartAt = was) } } }
    private val start = listOf("Milk", "Eggs", "Bread", "Tea", "Sugar", "Rice", "Atta", "Potatoes", "Onions", "Tomatoes", "Chicken", "Yogurt", "Oil", "Bananas")
    /** What is bought most, then the usual things, without what is on the list now. */
    fun often(): List<String> { val on = (open() + cart()).map { name(it).lowercase() }.toSet(); val c = Store.db.shop.filter { it.done && !it.sample }.groupingBy { name(it) }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
        return (c + start).distinctBy { it.lowercase() }.filter { it.lowercase() !in on }.take(12) }
    fun text(): String = "Shopping list\n" + open().groupBy { aisle(name(it), Store.db.aisles) }.toSortedMap(compareBy { aisles.indexOf(it) }).map { (a, l) -> "\n$a\n" + l.joinToString("\n") { "- ${name(it)}" + amount(it).let { q -> if (q.isEmpty()) "" else ", $q" } + if (it.price > 0) ", ${rs(it.price)}" else "" } }.joinToString("\n") + open().sumOf { it.price }.let { if (it > 0) "\n\nTotal about ${rs(it)}" else "" }
}

@Composable fun Groceries(nav: Nav, pad: PaddingValues) {
    val c = LocalContext.current; val db = Store.db; val open = Shop.open(); val cart = Shop.cart(); var s by remember { mutableStateOf("") }; var edit by remember { mutableStateOf<String?>(null) }
    fun add() { if (s.isNotBlank()) { Shop.add(Shop.many(s)); s = "" } }
    val by = open.groupBy { Shop.aisle(Shop.name(it), db.aisles) }.toSortedMap(compareBy { Shop.aisles.indexOf(it) }); val all = open.size + cart.size
    Column(Modifier.fillMaxSize().imePadding()) {
        Hero("Groceries", if (all == 0) "Your list is empty" else if (open.isEmpty()) "Everything is in the cart" else "${plural(open.size, "thing")} to buy" + if (cart.isEmpty()) "" else ", ${cart.size} in the cart", pad.calculateTopPadding(), { nav.back() }) {
            if (open.isNotEmpty()) IcoBtn("send", "Share the list", pal.onWall) { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Shop.text()), "Share the list")) } }
        Row(Modifier.padding(start = 12.dp, end = 12.dp).background(pal.card, RoundedCornerShape(18.dp)).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Field(s, { v -> if (v.endsWith("\n")) add() else s = v }, "Milk, 2 kg potatoes rs 200", Modifier.weight(1f).padding(vertical = 8.dp), box = false, one = false, opt = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), act = KeyboardActions(onDone = { add() }))
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(if (s.isBlank()) Color.Transparent else pal.ac).clickable { add() }, Alignment.Center) { Ico("plus", 22.dp, if (s.isBlank()) pal.mut else pal.onAc, label = "Add to the list") } }
        val inCart = cart.sumOf { it.price }; val total = inCart + open.sumOf { it.price }; var budget by remember { mutableStateOf(false) }
        if (budget) AskName("Budget", "Rs for this shopping", { budget = false }, if (db.shopMax > 0) Sync.money(db.shopMax) else "") { v -> Store.edit { it.copy(shopMax = v.replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) } }
        if (all > 0) Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { budget = true }.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) { val over = db.shopMax > 0 && total > db.shopMax
            Column(Modifier.weight(1f)) { Txt("In the cart", 13.sp, c = pal.mut); Txt(Shop.rs(inCart), 19.sp, FontWeight.SemiBold) }
            Column(Modifier.weight(1f)) { Txt("All together", 13.sp, c = pal.mut); Txt(Shop.rs(total), 19.sp, FontWeight.SemiBold, if (over) (if (pal.dark) Color(0xFFFF7A70) else Prio[0]) else pal.ink) }
            Column(horizontalAlignment = Alignment.End) { Txt("Budget", 13.sp, c = pal.mut); Txt(if (db.shopMax > 0) Shop.rs(db.shopMax) else "Set", 15.sp, FontWeight.SemiBold, pal.ac) } }
        var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("List") }; Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 8.dp), Arrangement.spacedBy(8.dp)) { (listOf("List") + Shop.quick.keys + "Prices").forEach { n -> Chip(n, n == tab) { tab = n } } }
        if (tab in Shop.quick) { key(tab) { QuickGrid(Shop.quick.getValue(tab), Modifier.weight(1f), pad) }; return@Column }; if (tab == "Prices") { PriceList(Modifier.weight(1f), pad); return@Column }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
            if (all > 0) item("bar") { Box(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp).fillMaxWidth().height(6.dp).background(pal.card, RoundedCornerShape(3.dp))) { Box(Modifier.fillMaxWidth(cart.size / all.toFloat()).fillMaxHeight().background(Gold, RoundedCornerShape(3.dp))) } }
            item("often") { val l = Shop.often(); if (l.isNotEmpty()) Column { Txt("Often bought", 14.sp, c = pal.onWall.copy(alpha = .8f), m = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp))
                androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(l, { it }) { n -> Row(Modifier.animateItem().height(42.dp).clip(RoundedCornerShape(21.dp)).background(pal.card).clickable { Shop.add(listOf(Triple(n, Shop.last(n)?.let(Shop::amount) ?: "", 0.0))) }.semantics(true) { contentDescription = "Add $n" }.padding(start = 10.dp, end = 14.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { Txt(Shop.picture(n), 18.sp); Txt(n, 14.sp, FontWeight.Medium) } } } } }
            by.forEach { (a, l) -> item("h$a") { Row(Modifier.animateItem().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card).heightIn(min = 50.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Box(Modifier.size(9.dp).background(Shop.tint(a), CircleShape)); Txt(a, 17.sp, FontWeight.SemiBold); Txt("${l.size}", 15.sp, c = pal.mut) } }
                items(l.sortedBy { it.order }, { it.id }) { Good(it, Modifier.animateItem(), { edit = it.id }) { Shop.take(it.id) } } }
            Shop.spent(java.time.LocalDate.now().toString().take(7)).let { v -> if (v > 0) item("month") { Txt("Bought this month: ${Shop.rs(v)}", 14.sp, c = pal.onWall.copy(alpha = .85f), m = Modifier.padding(start = 20.dp, top = 14.dp)) } }
            if (cart.isNotEmpty()) { item("cart") { Head("In the cart", cart.size, Modifier.animateItem()) { Lnk("Empty cart") { Shop.empty() } } }; items(cart, { it.id }) { Good(it, Modifier.animateItem(), { edit = it.id }) { Store.reopen(it.id) } } }
        }
    }
    edit?.let { id -> Store.task(id)?.let { t -> EditGood(t) { edit = null } } ?: run { edit = null } }
}

/** One tap puts it on the list, one more takes it off. */
@Composable private fun QuickGrid(l: List<Pair<String, String>>, m: Modifier, pad: PaddingValues) { val open = Shop.open()
    LazyColumn(m, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = pad.calculateBottomPadding())) { items(l.chunked(3), { it.first().first }) { r -> Row(Modifier.padding(vertical = 5.dp).height(140.dp), Arrangement.spacedBy(10.dp)) { r.forEach { (n, u) -> val on = open.firstOrNull { Shop.name(it).equals(n, true) }; val last = Shop.last(n)
        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { if (on == null) Shop.add(listOf(Triple(n, last?.let(Shop::amount) ?: "", 0.0))) else Store.delete(on.id) }.semantics(true) { contentDescription = if (on == null) "Add $n" else "$n is on the list" }.padding(vertical = 8.dp, horizontal = 6.dp), Arrangement.Center, Alignment.CenterHorizontally) { Box { Txt(Shop.picture(n), 30.sp, lh = 38.sp); if (on != null) Box(Modifier.align(Alignment.TopEnd).offset(x = 14.dp).size(22.dp).background(pal.ac, CircleShape), Alignment.Center) { Ico("check", 14.dp, pal.onAc) } }; Txt(n, 14.sp, FontWeight.SemiBold, max = 2, lh = 18.sp, center = true); if (u != n) Txt(u, 13.sp, c = pal.mut, max = 1); if (last != null) Txt(Shop.rs(last.price), 12.sp, c = pal.mut) } }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } } } }
@Composable private fun PriceList(m: Modifier, pad: PaddingValues) { val db = Store.db; val l = remember(db.tasks) { Shop.prices(db.shop) }; val now = java.time.YearMonth.now(); val months = (5L downTo 0L).map { now.minusMonths(it) }.map { it to Shop.spent(it.toString()) }
    LazyColumn(m, contentPadding = PaddingValues(top = 6.dp, bottom = pad.calculateBottomPadding())) { if (l.isEmpty()) item { Empty("No prices yet", "Write the price of a thing on the list and tick it when you buy it. Next time you see whether it went up.") } else { item("months") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Txt("Groceries by month", 16.sp, FontWeight.SemiBold); val top = months.maxOf { it.second }.coerceAtLeast(1.0); Row(Modifier.padding(top = 10.dp).fillMaxWidth().height(116.dp), Arrangement.spacedBy(10.dp), Alignment.Bottom) { months.forEach { (k, v) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (v > 0) (if (v >= 1000) "%.1fk".format(java.util.Locale.ROOT, v / 1000) else "%.0f".format(v)) else "", 12.sp, c = pal.mut); Box(Modifier.padding(top = 3.dp).fillMaxWidth().height((70 * v / top).dp.coerceAtLeast(3.dp)).background(if (k == now) pal.ac else pal.ac.copy(alpha = .35f), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))); Txt(fmt(k.atDay(1), "MMM"), 12.sp, c = pal.mut, m = Modifier.padding(top = 3.dp)) } } } } } }
        items(l, { it.name.lowercase() }) { p -> val up = p.before > 0 && p.now > p.before; val down = p.before > 0 && p.now < p.before; Card { Row(Modifier.height(60.dp).padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(Shop.picture(p.name), 26.sp, lh = 33.sp); Column(Modifier.weight(1f)) { Txt(p.name, 16.sp, FontWeight.Medium); Txt(listOfNotNull(p.amount.ifEmpty { null }, if (up) "was ${Shop.rs(p.before)}" else if (down) "was ${Shop.rs(p.before)}" else if (p.before > 0) "same as before" else null).joinToString(", "), 14.sp, c = pal.mut) }; if (p.all.size > 2) Trend(p.all, Modifier.size(56.dp, 26.dp)); Txt(Shop.rs(p.now) + if (up) " ↑" else if (down) " ↓" else "", 16.sp, FontWeight.SemiBold, if (up) Prio[0] else if (down) Color(0xFF22A565) else pal.ink) } } } } } }

@Composable private fun Good(t: Task, m: Modifier, edit: () -> Unit, tap: () -> Unit) { val n = Shop.name(t); val q = Shop.amount(t); val a = Shop.aisle(n, Store.db.aisles); val h = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(m.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { h.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); tap() }.semantics(true) { contentDescription = if (t.done) "$n, in the cart" else n }.height(72.dp).padding(start = 12.dp, end = 4.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).alpha(if (t.done) .5f else 1f).background(Shop.tint(a).copy(alpha = if (pal.dark) .24f else .17f), RoundedCornerShape(14.dp)), Alignment.Center) { Txt(Shop.picture(n), 24.sp, lh = 28.sp) }
        Column(Modifier.weight(1f)) { Txt(n, 17.sp, FontWeight.Medium, if (t.done) pal.mut else pal.ink, max = 1, strike = t.done); if (q.isNotEmpty()) Txt(q, 14.sp, c = pal.mut) }
        if (t.price > 0) Txt(Shop.rs(t.price), 15.sp, FontWeight.Medium, if (t.done) pal.mut else pal.ink)
        IcoBtn("ellipsis", "Change $n", pal.mut) { edit() } } }

@Composable private fun EditGood(t: Task, close: () -> Unit) { val first = Shop.name(t); var n by remember { mutableStateOf(first) }; var q by remember { mutableStateOf(Shop.amount(t)) }; var a by remember { mutableStateOf(Shop.aisle(first, Store.db.aisles)) }; var cost by remember { mutableStateOf(if (t.price > 0) Sync.money(t.price) else "") }
    fun step(d: Int) { val m = Regex("^(\\d+)(.*)$").matchEntire(q.trim()); val v = (m?.groupValues?.get(1)?.toIntOrNull() ?: if (q.isBlank()) 1 else return) + d; if (v >= 1) q = "$v${m?.groupValues?.get(2).orEmpty()}" }
    Sheet("${Shop.picture(n)}  $first", close) {
        Field(n, { n = it }, "Name", Modifier.padding(horizontal = 20.dp))
        Row(Modifier.padding(start = 20.dp, end = 12.dp, top = 10.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Field(q, { q = it }, "Amount, such as 2 kg", Modifier.weight(1f)); Lnk("−") { step(-1) }; Lnk("+") { step(1) } }
        Field(cost, { v -> cost = v.filter { it.isDigit() || it == '.' }.take(9) }, "Price in Rs, for all of it", Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp), opt = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
        Txt("Aisle", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp))
        FlowRow(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Shop.aisles.forEach { x -> Chip(x, x == a) { a = x } } }
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { Btn2("Delete", c = if (pal.dark) Color(0xFFFF7A70) else Prio[0]) { close(); Store.delete(t.id) }
            Btn("Save", Modifier.weight(1f), n.isNotBlank()) { val x = n.trim(); Store.change(t.id) { it.copy(t = x, note = q.trim(), price = cost.toDoubleOrNull() ?: 0.0) }; if (Shop.aisle(x, Store.db.aisles) != a) Store.edit { it.copy(aisles = it.aisles + (x.lowercase() to a)) }; close() } } }
}
