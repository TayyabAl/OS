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
import androidx.compose.ui.focus.focusRequester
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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.saveable.rememberSaveable
import java.time.YearMonth

/** Something that happened to an item: a rent paid, a loan paid back, a chore done. */
data class Entry(val day: String, val n: Double = 0.0, val t: String = "")
/** A record of any kind. What it holds is written in [Kinds2]. */
data class Item(val id: String, val kind: String, val v: Map<String, String> = emptyMap(), val files: List<String> = emptyList(), val log: List<Entry> = emptyList(), val at: Long = 0) {
    fun s(k: String) = v[k].orEmpty()
        fun n(k: String) = v[k]?.toDoubleOrNull() ?: 0.0
        fun d(k: String): LocalDate? = v[k]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        fun l(k: String) = v[k].orEmpty().split("|").filter { it.isNotEmpty() }
        fun on(k: String) = v[k] == "1"
    fun put(k: String, x: String) = copy(v = if (x.isEmpty()) v - k else v + (k to x)) }
enum class Is { TEXT, LONG, NUM, MONEY, DATE, PICK, MANY, STARS, WHO, YES, PHONE, TIME }
/** [show] leaves a question out when it makes no sense for this record. */
class F(val k: String, val label: String, val type: Is = Is.TEXT, val of: List<String> = emptyList(), val show: (Item) -> Boolean = { true })
/** What a kind of record is called, where it lives, and what is asked. The first field is its title. */
class Kind2(val name: String, val icon: String, val go: String, val f: List<F>, val files: Boolean = false, val secret: Boolean = false, /** Asked only behind "More details". */ val extra: List<String> = emptyList())

val PropTypes = listOf("House", "Plot", "Flat", "Portion", "Shop", "Office"); val SaleSteps = listOf("Lead", "Meeting", "Quotation", "Order", "Payment", "Delivery"); val DealSteps = listOf("Talk", "Visit", "Token", "Transfer", "Done"); val AutoTypes = listOf("Car", "Bike", "Scooty", "Electric scooty", "Electric bike", "Electric car")
private val ev = { i: Item -> i.s("type").startsWith("Electric") }; private val fuel = { i: Item -> !i.s("type").startsWith("Electric") }
private val Cities = listOf("Islamabad", "Rawalpindi", "Attock", "Wah", "Kamra"); val Marlas = listOf("5 marla", "7 marla", "8 marla", "10 marla", "14 marla", "1 kanal"); val Places = listOf("Facebook", "Instagram", "WhatsApp", "TikTok"); val EventNames = listOf("11.11", "Black Friday", "Ramzan", "Eid ul Fitr", "Eid ul Adha", "14 August", "New Year", "Winter sale", "Summer sale")
val Kinds2: Map<String, Kind2> = mapOf(
    "spot" to Kind2("Place", "map-pin", "spots", listOf(F("name", "Name"), F("type", "Kind", Is.PICK, Spots.Types))),
    "word" to Kind2("Word", "sparkles", "words", listOf(F("w", "The word"), F("date", "Day", Is.DATE))),
    "dua" to Kind2("Dua", "moon", "duas", listOf(F("name", "For whom, or for what"), F("note", "The dua, or what it is about", Is.LONG), F("date", "Since", Is.DATE), F("ok", "Accepted on", Is.DATE) { it.id.isNotEmpty() }), secret = true),
    "joy" to Kind2("Good thing", "smile", "joy", listOf(F("text", "What was good?", Is.LONG), F("date", "Day", Is.DATE)), true),
    "vow" to Kind2("Promise", "handshake", "vows", listOf(F("what", "What did you promise?"), F("who", "To whom"), F("by", "Until", Is.DATE), F("note", "Note", Is.LONG), F("done", "Kept", Is.YES) { it.id.isNotEmpty() })),
    "aim" to Kind2("Goal", "target", "aim", listOf(F("name", "What do you want to achieve?"), F("area", "Area", Is.PICK, Aims.Areas.keys.toList()), F("target", "How much? Leave empty for steps", Is.NUM), F("unit", "Of what? Such as books, kg, Rs"), F("from", "Begins", Is.DATE), F("by", "Until", Is.DATE), F("steps", "Or steps, one a line", Is.LONG), F("why", "Why does it matter to you?", Is.LONG))),
    "weekly" to Kind2("Weekly review", "calendar-check", "week", listOf(F("date", "Week of", Is.DATE), F("good", "Went well", Is.LONG), F("stuck", "Stuck", Is.LONG), F("next", "Next week", Is.LONG))),
    "know" to Kind2("Knowledge", "layers", "hub", listOf(F("title", "What is it?"), F("topic", "Topic, such as Work, Deen, Health"), F("text", "What you want to know again", Is.LONG), F("link", "Link (optional)"))),
    "tune" to Kind2("Playlist link", "play", "playlist", listOf(F("title", "Name"), F("list", "Playlist"), F("by", "By"), F("link", "Link"))),
    "plist" to Kind2("Playlist", "play", "playlist", listOf(F("name", "Name"))),
    "frame" to Kind2("Framework", "layout-grid", "frame", listOf(F("name", "Name"))),
    "scan" to Kind2("Scan", "camera", "scan", listOf(F("title", "Name"), F("text", "Words", Is.LONG)), true),
    "branch" to Kind2("Branch", "store", "reputation", listOf(F("name", "Branch, as it is called on Google"), F("rival", "This is a competitor", Is.YES), F("g", "Google Maps link (optional)"), F("f", "Facebook page link"), F("i", "Instagram link"), F("t", "TikTok link"))),
    "mycalc" to Kind2("My calculator", "calculator", "calc", listOf(F("name", "Name"), F("formula", "Formula"))),
    "kept" to Kind2("Saved result", "bookmark", "calc", listOf(F("name", "Name"), F("res", "Result"))),
    "quote" to Kind2("Quotation", "file-text", "quote", listOf(F("to", "Customer"), F("note", "Terms", Is.LONG))),
    "index" to Kind2("Index entry", "book-open", "index", listOf(F("t", "Name, such as 02. Allah-us-Samad"), F("list", "Which index? Such as Wazaif"), F("note", "Details: dates, how many times, how", Is.LONG))),
    "size" to Kind2("Measurements", "ruler", "member", listOf(F("date", "Measured on", Is.DATE), F("who", "Whose", Is.WHO), F("length", "Kameez length", Is.NUM), F("chest", "Chest", Is.NUM), F("waist", "Waist", Is.NUM), F("hip", "Hip", Is.NUM), F("shoulder", "Shoulder", Is.NUM), F("sleeve", "Sleeve", Is.NUM), F("neck", "Neck", Is.NUM), F("daman", "Daman", Is.NUM), F("sh", "Shalwar or pant length", Is.NUM), F("paincha", "Paincha", Is.NUM), F("thigh", "Thigh", Is.NUM), F("collar", "Collar", Is.PICK, listOf("Collar", "Ban", "Round")), F("cuff", "Sleeve end", Is.PICK, listOf("Cuff", "Open")), F("daman2", "Daman shape", Is.PICK, listOf("Straight", "Round")), F("pocket", "Pockets", Is.MANY, listOf("Front", "Side", "Shalwar")), F("fit", "Fitting", Is.PICK, listOf("Slim", "Normal", "Loose")), F("note", "Note for the tailor", Is.LONG)), true),
    "brand" to Kind2("Ready-made size", "shirt", "member", listOf(F("brand", "Brand"), F("who", "Whose", Is.WHO), F("what", "What", Is.PICK, listOf("Shirt", "T-shirt", "Pant", "Shoes", "Kurta", "Suit")), F("size", "Size that fits"), F("note", "Note", Is.LONG))),
    "order" to Kind2("Tailor's order", "scissors", "member", listOf(F("what", "What is he making?"), F("who", "For", Is.WHO), F("tailor", "Tailor"), F("phone", "Phone", Is.PHONE), F("n", "How many suits", Is.NUM), F("cost", "Stitching", Is.MONEY), F("paid", "Advance", Is.MONEY), F("given", "Given on", Is.DATE), F("ready", "Ready on", Is.DATE), F("done", "Collected", Is.YES), F("note", "Design", Is.LONG)), true),
    "school" to Kind2("School", "graduation-cap", "member", listOf(F("name", "School"), F("who", "Whose", Is.WHO), F("cls", "Class"), F("teacher", "Teacher"), F("phone", "Phone", Is.PHONE), F("fee", "Fee a month", Is.MONEY), F("day", "Fee due on day of the month", Is.NUM), F("exam", "Next exam", Is.DATE), F("note", "Timetable and notes", Is.LONG)), true),
    "vaccine" to Kind2("Vaccine", "syringe", "member", listOf(F("name", "Vaccine, as on the card"), F("who", "Whose", Is.WHO), F("date", "Given on", Is.DATE), F("next", "Next on", Is.DATE), F("note", "Note", Is.LONG)), true),
    "moment" to Kind2("Moment", "sparkles", "member", listOf(F("text", "First step, a funny word, first day at school"), F("who", "Who", Is.WHO), F("date", "Date", Is.DATE), F("note", "The story", Is.LONG)), true),
    "doc" to Kind2("Document", "file-text", "docs", listOf(F("name", "Name of the document"), F("type", "Type", Is.PICK, listOf("CNIC", "Passport", "Licence", "Degree", "Car papers", "B-Form", "Agreement", "Other")), F("who", "Whose", Is.WHO), F("no", "Number (optional)"), F("till", "Valid until", Is.DATE), F("note", "Where the original is", Is.LONG)), true, true),
    "lease" to Kind2("Rent", "key-round", "lease", listOf(F("name", "Which house?"), F("way", "Do you pay or receive it?", Is.PICK, listOf("Pay the rent", "Receive the rent")), F("person", "Name of the other side"), F("phone", "Phone", Is.PHONE), F("rent", "Rent a month", Is.MONEY), F("day", "Due on day of the month", Is.NUM), F("from", "Since", Is.DATE), F("to", "Agreement ends", Is.DATE), F("deposit", "Security deposit", Is.MONEY), F("raise", "Raise a year, percent", Is.NUM), F("note", "Note", Is.LONG)), true),
    "fix" to Kind2("Repair", "wrench", "lease", listOf(F("what", "What was repaired?"), F("cost", "Cost", Is.MONEY), F("date", "Date", Is.DATE), F("by", "Paid by", Is.PICK, listOf("Me", "The other side"))), true),
    "home" to Kind2("House", "house", "house", listOf(F("name", "House, such as Street 5, G-13"), F("for", "To", Is.PICK, listOf("Rent", "Buy")), F("soc", "Society or area"), F("size", "Size", Is.PICK, Marlas), F("rooms", "Rooms", Is.NUM), F("price", "Rent or price", Is.MONEY), F("adv", "Advance", Is.MONEY), F("bills", "Bills a month", Is.MONEY), F("travel", "Travel a month", Is.MONEY), F("person", "Owner or agent"), F("phone", "Phone", Is.PHONE), F("state", "How far", Is.PICK, listOf("To see", "Liked", "Talking", "Taken", "Rejected")), F("has", "Checked and fine", Is.MANY, listOf("Water", "Gas", "No damp", "Phone signal", "Parking", "Masjid near", "School near", "Papers")), F("stars", "Your rating", Is.STARS), F("seen", "Visit on", Is.DATE), F("note", "Note", Is.LONG)), true),
    "society" to Kind2("Society", "map-pinned", "society", listOf(F("name", "Society"), F("where", "Where is it?"), F("city", "City", Is.PICK, Cities), F("by", "Under", Is.PICK, listOf("CDA", "RDA", "DHA", "Bahria", "Other")), F("noc", "NOC, as you checked it", Is.PICK, listOf("Approved", "Not approved", "To check")), F("nocOn", "Checked on", Is.DATE), F("has", "Has", Is.MANY, listOf("Gas", "Electricity", "Water", "Carpeted roads", "Security", "Masjid", "School", "Hospital", "Metro near")), F("plots", "Plot sizes, such as 25x50, 30x60"), F("marla", "One marla here is", Is.PICK, listOf("225 sq ft", "250 sq ft", "272.25 sq ft")), F("stars", "Your rating", Is.STARS), F("note", "Note", Is.LONG)), true),
    "rate" to Kind2("Rate", "trending-up", "society", listOf(F("for", "For", Is.PICK, listOf("Rent", "House sale", "Flat sale", "Plot sale")), F("block", "Block or sector part"), F("size", "Size", Is.PICK, Marlas), F("price", "Rent or price", Is.MONEY), F("date", "Heard on", Is.DATE), F("src", "Who said it?"))),
    "loan" to Kind2("Loan", "hand-coins", "loans", listOf(F("name", "Name"), F("way", "Direction", Is.PICK, listOf("They owe me", "I owe them")), F("sum", "Amount", Is.MONEY), F("date", "Given on", Is.DATE), F("due", "To be returned by", Is.DATE), F("phone", "Phone", Is.PHONE), F("note", "What for", Is.LONG)), true),
    "offer" to Kind2("Offer", "badge-percent", "market", listOf(F("brand", "Brand"), F("what", "Product, such as LED 43 inch"), F("old", "Price before", Is.MONEY), F("new", "Offer price", Is.MONEY), F("off", "Or discount, percent", Is.NUM), F("event", "Event", Is.PICK, EventNames), F("place", "Where did you see it?", Is.PICK, listOf("Billboard", "Shop", "Facebook", "Instagram", "Website", "Newspaper", "TV")), F("shop", "Shop or plaza"), F("from", "From", Is.DATE), F("to", "Until", Is.DATE), F("note", "Note", Is.LONG)), true),
    "board" to Kind2("Billboard", "rectangle-horizontal", "market", listOf(F("place", "Plaza or road"), F("city", "City", Is.PICK, Cities), F("type", "Type", Is.PICK, listOf("Digital SMD", "Printed", "Pole", "Bridge")), F("size", "Size, such as 20x60 ft"), F("face", "Which traffic sees it?"), F("brand", "Brand on it now"), F("free", "It is empty", Is.YES), F("until", "Free from", Is.DATE), F("agency", "Owner or agency"), F("phone", "Phone", Is.PHONE), F("rent", "Rent a month", Is.MONEY), F("stars", "How well is it seen?", Is.STARS), F("want", "I want this one", Is.YES), F("note", "Note", Is.LONG)), true),
    "post" to Kind2("Post", "megaphone", "market", listOf(F("title", "What is it about?"), F("date", "Day", Is.DATE), F("time", "Time", Is.TIME), F("on", "Where", Is.MANY, Places), F("state", "State", Is.PICK, listOf("Idea", "Ready", "Posted")), F("text", "Caption", Is.LONG), F("msgs", "Messages it brought", Is.NUM), F("sales", "Sales it brought", Is.NUM)), true),
    "biz" to Kind2("Business", "store", "market", listOf(F("name", "Name of the business"), F("sells", "What you sell"), F("phone", "WhatsApp number", Is.PHONE))),
    "wash" to Kind2("Laundry", "washing-machine", "laundry", listOf(F("who", "Given to, or At home"), F("n", "How many pieces", Is.NUM), F("what", "What, such as 3 suits, 2 shirts", Is.LONG), F("date", "Given on", Is.DATE), F("back", "Back on", Is.DATE), F("cost", "Cost", Is.MONEY), F("phone", "Phone", Is.PHONE), F("done", "It came back", Is.YES))),
    "car" to Kind2("Vehicle", "car", "garage", listOf(F("name", "Car or bike"), F("type", "Type", Is.PICK, listOf("Car", "Bike")), F("reg", "Registration"), F("oil", "Oil change every km", Is.NUM), F("token", "Token tax due", Is.DATE), F("cover", "Insurance until", Is.DATE), F("note", "Note", Is.LONG)), true),
    "fuel" to Kind2("Fuel", "fuel", "vehicle", listOf(F("odo", "Meter reading, km", Is.NUM), F("litres", "Litres", Is.NUM), F("cost", "Paid", Is.MONEY), F("date", "Date", Is.DATE), F("full", "The tank is full", Is.YES))),
    "service" to Kind2("Service", "wrench", "vehicle", listOf(F("what", "What", Is.PICK, listOf("Oil change", "Wash", "Tyres", "Battery", "Brakes", "Repair", "Token tax", "Insurance")), F("odo", "Meter reading, km", Is.NUM), F("cost", "Paid", Is.MONEY), F("date", "Date", Is.DATE), F("note", "Workshop and note", Is.LONG)), true),
    "thing" to Kind2("Thing", "package", "things", listOf(F("name", "What is it?"), F("room", "Room", Is.PICK, listOf("Kitchen", "Lounge", "Bedroom", "Bathroom", "Store", "Office", "Outside")), F("price", "Price", Is.MONEY), F("date", "Bought on", Is.DATE), F("shop", "Shop"), F("till", "Warranty until", Is.DATE), F("no", "Model or serial number"), F("note", "Note", Is.LONG)), true),
    "clean" to Kind2("Cleaning", "brush-cleaning", "cleaning", listOf(F("name", "What has to be done?"), F("room", "Room", Is.PICK, listOf("Kitchen", "Lounge", "Bedroom", "Bathroom", "Outside", "Whole house")), F("every", "Every how many days", Is.NUM), F("who", "Who does it", Is.WHO))),
    "bill" to Kind2("Bill", "receipt", "bills", listOf(F("type", "Bill", Is.PICK, listOf("Electricity", "Gas", "Water", "Internet", "Phone", "Maintenance", "Other")), F("sum", "Amount", Is.MONEY), F("due", "Pay by", Is.DATE), F("units", "Units used", Is.NUM), F("no", "Reference number"), F("paid", "Paid", Is.YES), F("note", "Note", Is.LONG)), true),
    "doctor" to Kind2("Doctor", "stethoscope", "doctors", listOf(F("name", "Name of the doctor"), F("spec", "For what", Is.PICK, People.Specs), F("place", "Hospital or clinic"), F("city", "City", Is.PICK, Cities), F("phone", "Phone for an appointment", Is.PHONE), F("mine", "This is our own doctor", Is.YES), F("fee", "Fee", Is.MONEY), F("time", "When he sits, such as Mon to Fri, 5 to 9 pm"), F("stars", "Your rating", Is.STARS), F("g", "Rating on Google, such as 4.3", Is.NUM), F("exp", "Your experience: waiting, care, did it help?", Is.LONG)), extra = listOf("fee", "time", "g")),
    "agent" to Kind2("Dealer", "users", "agents", listOf(F("name", "Name of the dealer"), F("firm", "Name of the office"), F("phone", "Phone", Is.PHONE), F("areas", "Areas he knows, such as G-13, New City Wah"), F("city", "City", Is.PICK, Cities), F("good", "Good at", Is.MANY, listOf("Sale", "Rent", "Plots", "Commercial", "Files")), F("fee", "Commission he takes"), F("stars", "Your rating", Is.STARS), F("g", "Rating on Google, such as 4.3", Is.NUM), F("exp", "Your experience: honest, quick, keeps his word?", Is.LONG)), extra = listOf("good", "fee", "g")),
    "helper" to Kind2("Helper", "hard-hat", "helpers", listOf(F("name", "Name"), F("job", "Work", Is.PICK, listOf("Maid", "Driver", "Plumber", "Electrician", "AC", "Painter", "Carpenter", "Gardener", "Milkman", "Dhobi", "Other")), F("phone", "Phone", Is.PHONE), F("pay", "Pay a month, or a visit", Is.MONEY), F("free", "Days off allowed a month", Is.NUM) { Wage.monthly(it) }, F("cut", "Cut the pay for more days off", Is.YES) { Wage.monthly(it) }, F("stars", "Your rating", Is.STARS), F("note", "Note", Is.LONG))),
    "dish" to Kind2("Taste", "utensils", "taste", listOf(F("what", "What did you eat or drink?"), F("place", "Hotel or restaurant"), F("where", "Area or road"), F("type", "Kind", Is.PICK, listOf("Tea", "Breakfast", "Karahi", "Biryani", "BBQ", "Burger", "Pizza", "Fish", "Street food", "Sweet", "Drink", "Other")), F("stars", "Your rating", Is.STARS), F("price", "Price", Is.MONEY), F("again", "Go there again?", Is.PICK, listOf("Yes", "Maybe", "No")), F("date", "Date", Is.DATE), F("note", "What was special?", Is.LONG)), true),
    "recipe" to Kind2("Dish", "chef-hat", "meals", listOf(F("name", "Name of the dish"), F("when", "For", Is.MANY, listOf("Breakfast", "Lunch", "Dinner")), F("needs", "What it needs, with commas between", Is.LONG), F("has", "It has", Is.MANY, listOf("Beef", "Mutton", "Chicken", "Fish", "Egg", "Milk", "Wheat", "Fried", "Spicy", "Sweet", "Salty")), F("note", "How it is made", Is.LONG)), true),
    "diet" to Kind2("Diet", "sliders-horizontal", "meals", listOf(F("for", "For"), F("avoid", "Diet", Is.MANY, listOf("Less salt", "Less sugar", "Less spice", "Less fried food", "No beef", "No mutton", "No chicken", "No fish", "No egg", "No milk", "No wheat")), F("never", "Never, with commas between, such as peanuts", Is.LONG), F("dislike", "Does not like, such as okra, bitter gourd", Is.LONG), F("like", "Likes, such as biryani, fish", Is.LONG)), secret = true),
    "groom" to Kind2("Grooming", "scissors", "men", listOf(F("name", "What?"), F("every", "Every how many days", Is.NUM), F("when", "Daily routine", Is.PICK, listOf("Morning", "Night")), F("note", "Note", Is.LONG))),
    "salon" to Kind2("Salon", "scissors", "men", listOf(F("name", "Salon"), F("barber", "The barber who does it right"), F("phone", "Phone", Is.PHONE), F("price", "Haircut", Is.MONEY), F("stars", "Your rating", Is.STARS), F("note", "What to tell him, such as sides 2, top long", Is.LONG)), true),
    "care" to Kind2("Product", "spray-can", "men", listOf(F("name", "Product, such as shampoo"), F("opened", "Opened on", Is.DATE), F("days", "Lasts how many days", Is.NUM), F("price", "Price", Is.MONEY), F("note", "Note", Is.LONG)), true),
    "ready" to Kind2("Occasion", "badge-check", "men", listOf(F("name", "Occasion", Is.PICK, listOf("Interview", "Wedding", "Eid", "Meeting", "Photo", "Trip")), F("date", "Date", Is.DATE), F("done", "Ready", Is.MANY, listOf("Haircut", "Beard", "Nails", "Suit ironed", "Shoes polished", "Perfume", "Watch", "Documents")), F("note", "Note", Is.LONG))),
    "check" to Kind2("Checkup", "shield-check", "men", listOf(F("name", "Checkup"), F("date", "Last one", Is.DATE), F("months", "Again after how many months", Is.NUM), F("note", "Result or doctor", Is.LONG)), true, true),
    "quit" to Kind2("Stopped", "cigarette-off", "men", listOf(F("name", "What did you stop?"), F("date", "Since", Is.DATE), F("cost", "It cost a day", Is.MONEY)), secret = true),
    "solo" to Kind2("Private log", "lock", "men", listOf(F("date", "Day", Is.DATE), F("time", "Time", Is.TIME), F("type", "Kind", Is.PICK, listOf("Self", "Together")), F("note", "Note", Is.LONG)), secret = true),
    // Property business
    "client" to Kind2("Client", "user", "client", listOf(F("name", "Name"), F("phone", "Phone", Is.PHONE), F("want", "Wants to", Is.PICK, listOf("Buy", "Rent", "Sell", "Let out")), F("type", "What", Is.PICK, PropTypes), F("max", "Budget up to", Is.MONEY), F("sizes", "Size", Is.MANY, Marlas), F("areas", "Areas, with commas between, such as G-13, Faisal Town"), F("stage", "Where it stands", Is.PICK, listOf("New", "Hot", "Thinking", "Closed", "Lost")), F("next", "Call again on", Is.DATE), F("note", "Note", Is.LONG)), extra = listOf("stage", "next", "note")),
    "listing" to Kind2("Property", "building-2", "listing", listOf(F("title", "Title, such as 5 marla house, Block B"), F("for", "For", Is.PICK, listOf("Sale", "Rent")), F("type", "What", Is.PICK, PropTypes), F("soc", "Society or sector"), F("block", "Block or phase"), F("bld", "Building, plaza or street"), F("floor", "Floor"), F("no", "Flat or house number, only for you"), F("size", "Size", Is.PICK, Marlas), F("price", "Demand", Is.MONEY), F("rooms", "Bedrooms", Is.NUM), F("has", "Has", Is.MANY, listOf("Corner", "Park facing", "Main boulevard", "Gas", "Electricity", "Water", "Possession", "Basement", "Furnished")), F("owner", "Owner or dealer"), F("phone", "Phone", Is.PHONE), F("state", "State", Is.PICK, listOf("Available", "Token", "Closed")), F("note", "Note", Is.LONG)), true, extra = listOf("block", "rooms", "has", "owner", "phone", "state", "note")),
    "deal" to Kind2("Deal", "handshake", "house", listOf(F("name", "Deal"), F("stage", "Stage", Is.PICK, DealSteps + "Lost"), F("price", "Agreed price", Is.MONEY), F("pct", "Commission, percent", Is.NUM), F("got", "Commission received", Is.MONEY), F("token", "Token paid", Is.MONEY), F("date", "Next step on", Is.DATE), F("note", "Note", Is.LONG)), true),
    "block" to Kind2("Block", "layout-grid", "society", listOf(F("name", "Block"), F("known", "Known for"), F("sizes", "Plot sizes", Is.MANY, Marlas), F("state", "State", Is.PICK, listOf("Developed", "Under development", "Planned")), F("stars", "Your rating", Is.STARS), F("note", "Note", Is.LONG)), true),
    // Cars, bikes and scooties to buy and sell
    "auto" to Kind2("Vehicle", "car", "autoone", listOf(F("name", "Name, such as Alto VXR 2022"), F("type", "Kind", Is.PICK, AutoTypes), F("make", "Company"), F("model", "Model"), F("year", "Year", Is.NUM), F("km", "Driven, km", Is.NUM), F("reg", "Number and city"), F("colour", "Colour"),
        F("cc", "Engine, cc", Is.NUM, show = fuel), F("eng", "Engine number", show = fuel), F("run", "Engine", Is.MANY, listOf("Smooth", "Smoke", "Oil leak", "Knocking", "Overheats", "Hard start"), show = fuel), F("avg", "Average, km a litre", Is.NUM, show = fuel), F("cng", "Fuel", Is.PICK, listOf("Petrol", "Diesel", "Hybrid", "CNG"), show = fuel),
        F("watt", "Motor, watt", Is.NUM, show = ev), F("bat", "Battery", Is.PICK, listOf("Lithium", "LFP", "Graphene", "Lead acid"), show = ev), F("volt", "Battery, volt", Is.NUM, show = ev), F("ah", "Battery, Ah", Is.NUM, show = ev), F("age", "Battery age, months", Is.NUM, show = ev), F("range", "Real range on one charge, km", Is.NUM, show = ev), F("charge", "Full charge, hours", Is.NUM, show = ev), F("warranty", "Battery warranty until", Is.DATE, show = ev),
        F("chassis", "Chassis number"), F("gear", "Gear", Is.PICK, listOf("Automatic", "Manual"), show = { it.s("type").contains("ar") }), F("paint", "Paint", Is.PICK, listOf("Original", "Some parts", "All repainted")), F("tyres", "Tyres left, percent", Is.NUM), F("papers", "Papers", Is.MANY, listOf("Book or card", "File", "Token paid", "Biometric done", "Excise checked", "CPLC checked", "Original plates")),
        F("state", "State", Is.PICK, listOf("Looking", "Bought", "For sale", "Sold")), F("ask", "Seller asks", Is.MONEY), F("buy", "Bought for", Is.MONEY), F("on", "Bought on", Is.DATE), F("sell", "You ask", Is.MONEY), F("sold", "Sold for", Is.MONEY), F("off", "Sold on", Is.DATE), F("person", "Seller or buyer"), F("phone", "Phone", Is.PHONE), F("note", "Note", Is.LONG)), true),
    "automake" to Kind2("Company", "car", "autolearn", listOf(F("name", "Company"), F("type", "Kind", Is.PICK, AutoTypes), F("models", "Models, with commas between"), F("note", "Note", Is.LONG))),
    "engine" to Kind2("Engine", "wrench", "autolearn", listOf(F("name", "Engine or battery"), F("group", "Kind", Is.PICK, listOf("Petrol", "Diesel", "Hybrid", "Bike", "Battery")), F("cc", "Size, cc", Is.NUM), F("used", "Used in"), F("faults", "Common faults", Is.LONG), F("note", "What to check", Is.LONG)), true),
    // Work in the field
    "dealer" to Kind2("Dealer", "store", "dealer", listOf(F("name", "Name of the shop or company"), F("type", "Kind", Is.PICK, listOf("Dealer", "Distributor", "Solar company", "Shop", "Company", "Home client")), F("person", "Contact person"), F("phone", "Phone", Is.PHONE), F("area", "Area, such as G-9 or Saddar"), F("stage", "Where it stands", Is.PICK, listOf("New", "Met", "Interested", "Active", "Not now")), F("next", "Call again on", Is.DATE), F("stars", "How promising", Is.STARS), F("note", "Note", Is.LONG)), true),
    "order" to Kind2("Deal", "handshake", "sales", listOf(F("name", "Product"), F("qty", "How many", Is.NUM), F("price", "Price for one", Is.MONEY), F("stage", "Stage", Is.PICK, SaleSteps + "Lost"), F("date", "Order date", Is.DATE), F("paid", "Received", Is.MONEY), F("next", "Follow up on", Is.DATE), F("note", "Note", Is.LONG)), true),
    "product" to Kind2("Product", "package", "sales", listOf(F("name", "Product or model"), F("price", "Price", Is.MONEY), F("stock", "In stock", Is.NUM), F("note", "Facts to tell a client", Is.LONG)), true),
    "goals" to Kind2("Targets", "target", "sales", listOf(F("company", "Company"), F("day", "Meetings a day", Is.NUM), F("week", "Meetings a week", Is.NUM), F("deals", "Deals a month", Is.NUM), F("from", "Commission on sales above", Is.MONEY), F("pct", "Commission, percent"))),
    "autocost" to Kind2("Cost", "wrench", "autoone", listOf(F("what", "What for? Such as denting, tyres"), F("cost", "Cost", Is.MONEY), F("date", "Date", Is.DATE)), true),
    // Learning
    "video" to Kind2("Video", "play", "video", listOf(F("title", "Title"), F("link", "Link"), F("skill", "Skill, such as Excel"), F("by", "By"), F("len", "Length, minutes", Is.NUM), F("at", "Watched until, minute", Is.NUM), F("state", "State", Is.PICK, listOf("To watch", "Watching", "Done")), F("stars", "Your rating", Is.STARS), F("sum", "In short", Is.LONG))),
    "creator" to Kind2("Creator", "user", "learn", listOf(F("name", "Name"), F("app", "Where", Is.PICK, listOf("YouTube", "TikTok", "Instagram", "Facebook", "Other")), F("link", "Link or @name"), F("good", "Good for, such as AI, cooking"), F("stars", "Your rating", Is.STARS), F("note", "Note", Is.LONG))),
    // On the road
    "stay" to Kind2("Stay", "bed", "stays", listOf(F("name", "Name"), F("city", "City"), F("type", "Kind", Is.PICK, listOf("Hotel", "Hostel", "Guest house", "Apartment", "Camp")), F("price", "One night", Is.MONEY), F("phone", "Phone", Is.PHONE), F("clean", "Cleanliness", Is.PICK, listOf("Very clean", "All right", "Dirty")), F("has", "Has", Is.MANY, listOf("Good for families", "Wifi", "Parking", "Hot water", "AC", "Heater", "Breakfast", "Lift", "Generator")), F("stars", "Your rating", Is.STARS), F("again", "Stay there again?", Is.PICK, listOf("Yes", "Maybe", "No")), F("date", "When were you there?", Is.DATE), F("where", "Area or road"), F("note", "Note", Is.LONG)), true),
    "park" to Kind2("Park", "trees", "parks", listOf(F("name", "Park"), F("where", "Where"), F("has", "Has", Is.MANY, listOf("Playground", "Walking track", "Parking", "Toilets", "Food", "Lake", "View", "Cricket", "Prayer place")), F("stars", "Your rating", Is.STARS), F("fee", "Entry", Is.MONEY), F("note", "Best time, what to see", Is.LONG)), true),
    "trail" to Kind2("Trail", "mountain", "parks", listOf(F("name", "Trail"), F("where", "Where it starts"), F("km", "Length, km"), F("hard", "How hard", Is.PICK, listOf("Easy", "Medium", "Hard")), F("stars", "Your rating", Is.STARS), F("note", "Note", Is.LONG)), true),
    "hike" to Kind2("Hike", "mountain", "hike", listOf(F("name", "Name of the hike"), F("note", "How was it?", Is.LONG)), true),
    "mood" to Kind2("Mood", "smile", "calm", listOf(F("date", "Day", Is.DATE)), secret = true))

object Items { fun of(k: String, m: Extra = Store.db.more) = m.items.filter { it.kind == k }
        fun find(id: String) = Store.db.more.items.firstOrNull { it.id == id }
    fun save(i: Item) = more { m -> m.copy(items = if (m.items.any { it.id == i.id }) m.items.map { if (it.id == i.id) i else it } else m.items + i) }
    fun change(id: String, f: (Item) -> Item) = more { m -> m.copy(items = m.items.map { if (it.id == id) f(it) else it }) }
    /** The record goes, and with it all that belongs to it. */
    fun delete(i: Item) { val gone = Store.db.more.items.filter { it.id == i.id || it.s("ref") == i.id }; more { m -> m.copy(items = m.items - gone.toSet()) }; Store.toast = Store.Toast("Deleted") { more { m -> m.copy(items = m.items + gone.filter { g -> m.items.none { it.id == g.id } }) } } }
    fun new(k: String, vararg v: Pair<String, String>) = Item("", k, v.toMap())
    fun title(i: Item): String { val f = Kinds2[i.kind]?.f?.firstOrNull() ?: return ""; return (if (f.type == Is.DATE) i.d(f.k)?.let { fmt(it, "d MMM yyyy") } ?: "" else i.s(f.k)).ifEmpty { if (i.kind == "listing") listOf(listOf(i.s("size"), i.s("type").lowercase()).filter { it.isNotEmpty() }.joinToString(" "), i.s("bld").ifEmpty { i.s("soc") }).filter { it.isNotEmpty() }.joinToString(", ").replaceFirstChar { it.uppercase() } else "" }.ifEmpty { Kinds2[i.kind]?.name ?: "" } }

    // ---- rent ----
    fun dueDay(i: Item, m: YearMonth): LocalDate = m.atDay((i.n("day").toInt().takeIf { it > 0 } ?: 1).coerceIn(1, m.lengthOfMonth()))
    /** Months from the start until now, the newest first. */
    fun months(i: Item, now: LocalDate): List<YearMonth> { val a = i.d("from")?.let { YearMonth.from(it) } ?: YearMonth.from(now); val o = ArrayList<YearMonth>(); var m = YearMonth.from(now); while (m >= a && o.size < 60) { o += m; m = m.minusMonths(1) }; return o }
    fun paid(i: Item, m: YearMonth) = i.log.filter { it.day.startsWith(m.toString()) }.sumOf { it.n }
    /** Months whose rent is due and not fully paid. */
    fun owed(i: Item, now: LocalDate) = months(i, now).filter { dueDay(i, it) <= now && paid(i, it) < rentIn(i, it) }
    /** The rent of a month, raised once for every full year since the start. */
    fun rentIn(i: Item, m: YearMonth): Double { val a = i.d("from")?.let { YearMonth.from(it) } ?: return i.n("rent"); val y = ChronoUnit.YEARS.between(a, m).toInt().coerceAtLeast(0); return Math.round(i.n("rent") * Math.pow(1 + i.n("raise") / 100, y.toDouble())).toDouble() }

    // ---- loans, cars, cleaning, offers ----
    fun left(i: Item) = maxOf(0.0, i.n("sum") - i.log.sumOf { it.n })
    /** Kilometres a litre between full tanks, from all fills but the first. */
    fun average(l: List<Item>): Double? { val s = l.filter { it.n("odo") > 0 }.sortedBy { it.n("odo") }; val a = s.indexOfFirst { it.on("full") }; val b = s.indexOfLast { it.on("full") }; if (a < 0 || b <= a) return null; val litres = s.subList(a + 1, b + 1).sumOf { it.n("litres") }; return if (litres <= 0) null else (s[b].n("odo") - s[a].n("odo")) / litres }
    fun nextClean(i: Item, now: LocalDate): LocalDate { val l = i.log.maxOfOrNull { it.day } ?: return now; return LocalDate.parse(l).plusDays((i.n("every").toLong()).coerceAtLeast(1)) }
    fun off(i: Item): Int? = if (i.n("old") > 0 && i.n("new") > 0 && i.n("new") < i.n("old")) Math.round((1 - i.n("new") / i.n("old")) * 100).toInt() else i.n("off").toInt().takeIf { it in 1..99 }
    fun seen(i: Item): LocalDate = i.d("from") ?: dayOf(i.at)
    /** The next time an event comes, about. Eid and Ramzan come eleven days earlier each year. */
    fun event(n: String, last: LocalDate, now: LocalDate): LocalDate? { fun yearly(f: (Int) -> LocalDate) = f(now.year).let { if (it < now) f(now.year + 1) else it }
        return when (n) { "11.11" -> yearly { LocalDate.of(it, 11, 11) }; "Black Friday" -> yearly { y -> LocalDate.of(y, 11, 1).let { it.plusDays(((5 - it.dayOfWeek.value + 7) % 7).toLong() + 21) } }; "14 August" -> yearly { LocalDate.of(it, 8, 14) }; "New Year" -> yearly { LocalDate.of(it, 1, 1) }; "Ramzan", "Eid ul Fitr", "Eid ul Adha" -> { var d = last.plusDays(354); while (d < now) d = d.plusDays(354); d }; else -> { var d = last.plusYears(1); while (d < now) d = d.plusYears(1); d } } }
    fun digits(p: String): String { val d = p.filter(Char::isDigit); return if (d.startsWith("00")) d.drop(2) else if (d.startsWith("0")) "92" + d.drop(1) else d }

    class Call(val at: LocalDateTime, val title: String, val text: String, val go: String)
    /** Reminders of the coming month. Names of documents never show. */
    fun calls(x: Extra, now: LocalDateTime): List<Call> { val o = ArrayList<Call>(); val d0 = now.toLocalDate(); val who = x.people.associate { it.id to it.name }
        fun say(d: LocalDate?, t: String, s: String, go: String, h: Int = 10) { val at = d?.atTime(h, 0) ?: return; if (at > now && at < now.plusDays(32)) o += Call(at, t, s, go) }
        x.items.forEach { i -> val t = title(i); when (i.kind) {
            "doc" -> i.d("till")?.let { d -> listOf(30L, 7L).forEach { n -> say(d.minusDays(n), "A document runs out soon", "In $n days. Open Documents to see which one.", "docs") } }
            "lease" -> { val pay = i.s("way") != "Receive the rent"; (0L..1L).map { YearMonth.from(d0).plusMonths(it) }.forEach { m -> if (paid(i, m) < rentIn(i, m) && (i.d("to") == null || i.d("to")!! >= m.atDay(1))) say(dueDay(i, m), if (pay) "Pay the rent" else "Rent is due", "$t, ${money(rentIn(i, m))}", "house") }; i.d("to")?.let { say(it.minusDays(30), "The rent agreement ends in 30 days", t, "house") } }
            "loan" -> if (left(i) > 0) i.d("due")?.let { say(it, if (i.s("way") == "I owe them") "Pay back ${i.s("name")}" else "${i.s("name")} was to pay today", money(left(i)), "loans"); say(it.minusDays(2), if (i.s("way") == "I owe them") "Pay back ${i.s("name")} in 2 days" else "${i.s("name")} pays in 2 days", money(left(i)), "loans") }
            "vow" -> if (!i.on("done")) { say(i.d("by")?.minusDays(1), "You promised: $t", "Until tomorrow" + i.s("who").let { if (it.isEmpty()) "" else ", to $it" }, "vows", 18); say(i.d("by"), "You promised: $t", "Today" + i.s("who").let { if (it.isEmpty()) "" else ", to $it" }, "vows") }
            "appt" -> Clinic.call(x, i)?.let { at -> if (at > now && at < now.plusDays(32)) o += Call(at, "The doctor in two hours", if (x.medHide || x.medLock) "Open Medical" else (x.visits.firstOrNull { it.id == i.s("visit") }?.doctor.orEmpty() + (i.s("token").ifEmpty { null }?.let { ", token $it" } ?: "")).ifEmpty { "Take your reports along" }, "medical") }
            "quiet" -> if (Quiet.end(i) > 0) o += Call(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(Quiet.end(i)), java.time.ZoneId.systemDefault()), "The quiet time is over", "Well done. These minutes were yours.", "quiet")
            "order" -> if (!i.on("done")) say(i.d("ready"), "Collect from the tailor", listOf(t, i.s("tailor")).filter { it.isNotEmpty() }.joinToString(", "), "family")
            "school" -> { val f = i.n("day").toInt(); if (f > 0) (0L..1L).map { dueDay(i, YearMonth.from(d0).plusMonths(it)) }.forEach { say(it.minusDays(2), "School fee in 2 days", listOf(who[i.s("who")].orEmpty(), if (i.n("fee") > 0) money(i.n("fee")) else "").filter { x -> x.isNotEmpty() }.joinToString(", "), "family") }; i.d("exam")?.let { say(it.minusDays(1), "Exam tomorrow", who[i.s("who")].orEmpty(), "family", 17) } }
            "vaccine" -> i.d("next")?.let { say(it.minusDays(1), "A vaccine is due tomorrow", who[i.s("who")].orEmpty(), "family") }
            "wash" -> if (!i.on("done")) say(i.d("back"), "The laundry should be back", t, "laundry", 17)
            "car" -> { i.d("token")?.let { say(it.minusDays(7), "Token tax is due in a week", t, "garage") }; i.d("cover")?.let { say(it.minusDays(14), "Insurance ends in two weeks", t, "garage") } }
            "thing" -> i.d("till")?.let { say(it.minusDays(30), "A warranty ends in 30 days", t, "things") }
            "clean" -> if (i.n("every") > 0) say(nextClean(i, d0), t, who[i.s("who")]?.let { "It is $it's turn" } ?: "Home cleaning", "cleaning")
            "bill" -> if (!i.on("paid")) i.d("due")?.let { say(it.minusDays(2), "${i.s("type")} bill in 2 days", money(i.n("sum")), "bills"); say(it, "${i.s("type")} bill is due today", money(i.n("sum")), "bills") }
            "groom" -> if (i.s("when").isEmpty() && i.n("every") > 0) say(nextClean(i, d0), "$t is due", "Your own care", "men")
            "care" -> Men.empty(i)?.let { say(it.minusDays(5), "$t is nearly empty", "Put it on the grocery list", "men") }
            "check" -> Men.check(i)?.let { say(it, "A checkup is due", "Open Men's care to see which one", "men") }
            "ready" -> if (i.l("done").size < Men.ready.size) i.d("date")?.let { say(it.minusDays(1), "$t is tomorrow", "${Men.ready.size - i.l("done").size} things are not ready", "men", 18) }
            "client" -> if (i.s("stage") !in listOf("Closed", "Lost")) say(i.d("next"), "Call $t", listOf(i.s("want").lowercase(), i.s("type").lowercase()).filter { x -> x.isNotEmpty() }.joinToString(" "), "house")
            "deal" -> if (i.s("stage") !in listOf("Done", "Lost")) say(i.d("date"), "Next step: $t", i.s("stage"), "house")
            "dealer" -> say(i.d("next"), "Call $t", listOf(i.s("person"), i.s("area")).filter { x -> x.isNotEmpty() }.joinToString(", "), "sales")
            "order" -> if (i.s("stage") !in listOf("Delivery", "Lost")) say(i.d("next"), "Follow up: $t", i.s("stage"), "sales")
            "home" -> say(i.d("seen"), "House visit today", t, "house", 9)
            "post" -> if (i.s("state") != "Posted") i.d("date")?.let { d -> val at = d.atTime(i.s("time").ifEmpty { "18:00" }.let(LocalTime::parse)); if (at > now && at < now.plusDays(32)) o += Call(at, "Time to post", t, "market") } } }
        if (x.items.any { it.kind == "aim" }) { val s = d0.plusDays((7 - d0.dayOfWeek.value).toLong()); listOf(s, s.plusDays(7)).forEach { d -> say(d, "Weekly review", "Five minutes: what moved, what is stuck, the next three", "week", 19) } }
        val b = x.items.filter { it.kind == "branch" && it.log.isNotEmpty() }.mapNotNull(Fame::last).minOrNull(); if (b != null) say(maxOf(b.plusDays(7), d0), "Reputation", "A week is over. Write the new numbers of your branches", "reputation", 11)
        // Children grow: measure again after three months.
        x.people.filter { it.kid }.forEach { p -> x.items.filter { it.kind == "size" && it.s("who") == p.id }.mapNotNull { it.d("date") }.maxOrNull()?.let { say(it.plusDays(90), "Measure ${p.name} again", "Three months have passed", "family") } }
        (0L..7L).map { d0.plusDays(it) }.forEach { d -> x.items.firstOrNull { it.id == "meal/$d" }?.s("D")?.ifEmpty { null }?.let { say(d, "Dinner: $it", "Check that everything is at home", "meals", 16) } }
        x.items.filter { it.kind == "offer" && it.s("event").isNotEmpty() }.groupBy { it.s("event") }.forEach { (e, l) -> val last = l.maxOf { seen(it) }; event(e, last, d0)?.let { d -> val b = l.mapNotNull { i -> off(i)?.let { i to it } }.maxByOrNull { it.second }; say(d.minusDays(21), "$e in three weeks", b?.let { "${it.first.s("brand")} gave ${it.second}% off last time" } ?: "See what others did last time", "market") } }
        return o } }

/** Opens WhatsApp with a message ready to send. The user presses send. */
fun whatsapp(c: Context, phone: String, text: String) { val n = Items.digits(phone); runCatching { if (n.length < 9) c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Send")) else c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$n?text=${Uri.encode(text)}"))) }.onFailure { Store.toast = Store.Toast("WhatsApp could not be opened") } }
fun phone(c: Context, n: String) { runCatching { c.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n)))) }.onFailure { Store.toast = Store.Toast("There is no phone app") } }

/** The camera at once, for a quick note. Gives the stored picture. */
@Composable fun rememberCamera(on: (String) -> Unit): () -> Unit { val c = LocalContext.current; val go by rememberUpdatedState(on); var shot by rememberSaveable { mutableStateOf("") }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> val s = shot; shot = ""; if (ok && s.isNotEmpty()) go("$s|Photo") else if (s.isNotEmpty()) Att.file(s).delete() }
    val shoot = { val n = Att.fresh("jpg"); shot = n; runCatching { val f = Att.file(n); f.createNewFile(); cam.launch(Att.uri(c, f)) }.onFailure { shot = ""; Store.toast = Store.Toast("There is no camera app") }; Unit }
    val may = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) shoot() else Store.toast = Store.Toast("The camera is not allowed. You can change that in the phone's settings") }
    return { if (c.checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) shoot() else may.launch(android.Manifest.permission.CAMERA) } }

@Composable private fun Label(s: String) = Txt(s, 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, end = 20.dp, top = 9.dp, bottom = 3.dp))
/** One form for every kind of record. Fields in [hide] are filled in by the page it was opened from. */
@Composable fun EditItem(i: Item, close: () -> Unit, hide: List<String> = emptyList(), saved: (Item) -> Unit = {}) { val k = Kinds2[i.kind] ?: return; val old = i.id.isNotEmpty(); var all by remember { mutableStateOf(k.extra.isEmpty()) }; var x by remember { mutableStateOf(i) }; var pick by remember { mutableStateOf("") }; val c = LocalContext.current; val sc = rememberCoroutineScope()
    val where = if (i.kind in listOf("board", "dish", "stay", "park", "listing", "trail", "dealer", "client")) rememberPlace { a, b -> x = x.put("geo", "$a,$b") } else null
    Sheet(if (i.kind == "diet") "Diet, ${i.s("for").lowercase().replaceFirstChar(Char::uppercase)}" else if (old) Items.title(i) else "New ${k.name.lowercase()}", { close(); val need = k.f.first().k; if (x != i && (need in hide || x.s(need).isNotBlank())) { val n = x.copy(id = i.id.ifEmpty { Store.id() }, at = if (old) i.at else System.currentTimeMillis()); Store.toast = Store.Toast("Closed without saving", "Save it") { Items.save(n) } } }) { k.f.filter { it.k !in hide && it.show(x) && (all || it.k !in k.extra || i.s(it.k).isNotEmpty()) }.forEach { f -> val v = x.s(f.k); val put = { s: String -> x = x.put(f.k, s) }; val side = Modifier.padding(horizontal = 20.dp)
        when (f.type) {
            Is.TEXT, Is.LONG -> { if (v.isNotEmpty()) Label(f.label) else Spacer(Modifier.height(8.dp)); Field(v, put, f.label, side, one = f.type == Is.TEXT) }
            Is.PHONE -> { if (v.isNotEmpty()) Label(f.label) else Spacer(Modifier.height(8.dp)); Field(v, put, f.label, side, opt = KeyboardOptions(keyboardType = KeyboardType.Phone)) }
            Is.NUM, Is.MONEY -> { val focus = remember { androidx.compose.ui.focus.FocusRequester() }; Row(side.fillMaxWidth().clickable(null, null) { focus.requestFocus() }.padding(top = 7.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(f.label + if (f.type == Is.MONEY) ", Rs" else "", 16.sp, m = Modifier.weight(1f)); Field(v, { s -> put(s.filter { it.isDigit() || it == '.' }.take(11)) }, "", Modifier.focusRequester(focus).width(if (f.type == Is.MONEY) 150.dp else 104.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Decimal), say = f.label) } }
            Is.DATE -> Option(f.label, false, "calendar", sub = x.d(f.k)?.let { fmt(it, "EEE d MMM yyyy") } ?: "Not set") { pick = f.k }
            Is.TIME -> Option(f.label, false, "clock", sub = if (v.isEmpty()) "Not set" else clockText(LocalTime.parse(v))) { pick = f.k }
            Is.PICK, Is.MANY -> { Label(f.label); FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { val l = x.l(f.k); (f.of + l.filter { it !in f.of }).forEach { o -> Chip(o, o in l) { put(if (f.type == Is.PICK) (if (o in l) "" else o) else (if (o in l) l - o else l + o).joinToString("|")) } } } }
            Is.STARS -> { Label(f.label); Row(Modifier.padding(horizontal = 12.dp)) { Stars(x.n(f.k).toInt(), 28.dp) { put(if (it == 0) "" else "$it") } } }
            Is.WHO -> { val p = Store.db.more.people; if (p.isNotEmpty()) { Label(f.label); FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { p.forEach { o -> Chip("${o.icon} ${o.name}", v == o.id) { put(if (v == o.id) "" else o.id) } } } } }
            Is.YES -> Row(side.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { Txt(f.label, 16.sp, m = Modifier.weight(1f)); Onoff(v == "1") { put(if (it) "1" else "") } } } }
        if (!all) Lnk("More details", Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { all = true }
        if (where != null && all) Option(if (x.s("geo").isEmpty()) "Use the place I am at now" else "Place saved", false, "map-pin", sub = if (x.s("geo").isEmpty()) "Your location is read once" else "Tap to read it again") { where() }
        if (k.files) Files(x.files, { x = x.copy(files = it) }, Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (old) Btn2("Delete", c = Prio[0]) { close(); Items.delete(i) }; val need = k.f.first(); Btn("Save", Modifier.weight(1f), need.k in hide || x.s(need.k).isNotBlank()) { val n = x.copy(id = i.id.ifEmpty { Store.id() }, v = x.v.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }, at = if (old) i.at else System.currentTimeMillis()); Items.save(n); close(); saved(n) } } }
    k.f.firstOrNull { it.k == pick }?.let { f -> if (f.type == Is.DATE) PickDate(x.d(f.k), { pick = "" }) { x = x.put(f.k, it?.toString() ?: "") } else PickTime(x.s(f.k).ifEmpty { null }?.let(LocalTime::parse), { pick = "" }) { x = x.put(f.k, it?.toString()?.take(5) ?: "") } } }

/** Reads the location once, after asking. */
@android.annotation.SuppressLint("MissingPermission") @Composable fun rememberPlace(on: (String, String) -> Unit): () -> Unit { val c = LocalContext.current; val go by rememberUpdatedState(on)
    fun read() { val m = c.getSystemService(android.location.LocationManager::class.java); val p = listOf("gps", "network", "fused").filter { runCatching { m.isProviderEnabled(it) }.getOrDefault(false) }; if (p.isEmpty()) { Store.toast = Store.Toast("Turn on location on the phone first"); return }; Store.toast = Store.Toast("Reading your place"); var done = false
        p.forEach { q -> runCatching { androidx.core.location.LocationManagerCompat.getCurrentLocation(m, q, null as android.os.CancellationSignal?, androidx.core.content.ContextCompat.getMainExecutor(c)) { l -> if (l != null && !done) { done = true; go("%.6f".format(java.util.Locale.ROOT, l.latitude), "%.6f".format(java.util.Locale.ROOT, l.longitude)); Store.toast = Store.Toast("Place saved") } } } } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> if (r.values.any { it }) read() else Store.toast = Store.Toast("The location is not allowed. You can change that in the phone's settings") }
    return { if (c.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) read() else ask.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)) } }

/** A small picture of a file, or an icon where there is none. */
@Composable fun Pic(files: List<String>, icon: String, m: Modifier = Modifier.size(54.dp), side: Int = 220) { val s = files.firstOrNull(Att::isPicture); var i by remember(s) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(s) { i = if (s == null) null else withContext(Dispatchers.IO) { Att.picture(s, side) } }
    Box(m.clip(RoundedCornerShape(12.dp)).background(pal.ac.copy(alpha = .13f)), Alignment.Center) { val b = i; if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Ico(icon, 23.dp, pal.ac) } }
/** A row that every list of records uses. */
@Composable fun Line2(title: String, sub: String, files: List<String> = emptyList(), icon: String = "file", end: String = "", hot: Boolean = false, right: @Composable RowScope.() -> Unit = {}, go: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = go).heightIn(min = 64.dp).padding(start = 12.dp, end = 12.dp, top = 5.dp, bottom = 5.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically) { Pic(files, icon); Column(Modifier.weight(1f)) { Txt(title, 16.sp, FontWeight.Medium, max = 2, lh = 21.sp); if (sub.isNotEmpty()) Txt(sub, 14.sp, c = if (hot) Prio[0] else pal.mut, max = 2, lh = 18.sp) }; if (end.isNotEmpty()) Txt(end, 16.sp, FontWeight.SemiBold); right() }
/** A page with a title on the wallpaper and a list below it. */
@Composable fun Shell(title: String, sub: String, nav: Nav, pad: PaddingValues, right: @Composable RowScope.() -> Unit = {}, top: @Composable () -> Unit = {}, body: LazyListScope.() -> Unit) = Column(Modifier.fillMaxSize()) { Hero(title, sub, pad.calculateTopPadding(), { nav.back() }, right); top(); LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding()), content = body) }
/** What an empty page says, with the button that fills it. */
fun LazyListScope.first(title: String, text: String, button: String, go: () -> Unit) = item("first") { Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt(title, 18.sp, FontWeight.SemiBold); Txt(text, 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp)); Btn(button, Modifier.fillMaxWidth(), on = go) } } }
@Composable fun Fact(n: String, v: String, m: Modifier = Modifier, hot: Boolean = false) = Column(m) { Txt(n, 13.sp, c = pal.mut, max = 1); Txt(v, 18.sp, FontWeight.SemiBold, if (hot) Prio[0] else pal.ink, max = 1) }

/** Asks for the PIN before a part that keeps private things. [must] means it can't be opened without one. */
@Composable fun Gate(part: String, title: String, nav: Nav, pad: PaddingValues, must: Boolean = false, body: @Composable () -> Unit) { val need = must || Lock.cards && Cards.locked(part, Store.db.more); var open by remember { mutableStateOf(!need || Lock.card == part) }; val from = remember { Lock.stamp }; LaunchedEffect(Lock.stamp) { if (Lock.stamp != from && need) open = false }
    if (need && !Lock.on) { val w = (LocalContext.current as? android.app.Activity)?.window; DisposableEffect(w) { w?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE); onDispose { w?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) } } }
    if (open) body() else Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) { Top(title, nav); if (!Lock.cards) Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt("Set a PIN first", 18.sp, FontWeight.SemiBold); Txt("This part keeps private papers, so it opens only with your PIN. The card PIN does not lock the whole app.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp)); Btn("Set a PIN", Modifier.fillMaxWidth()) { nav.go("security") } } }
        else Card { Spacer(Modifier.height(14.dp)); PinPad(Lock.cardTitle, false, { if (Lock.checkCard(it)) { Lock.card = part; open = true; true } else false }); Spacer(Modifier.height(14.dp)) } } }
@Composable fun PinMenu(part: String, nav: Nav) = Menu("ellipsis", "Options", listOf((if (Cards.locked(part, Store.db.more)) "Open without PIN" else "Ask for the PIN here") to { if (Lock.cards) Cards.flip(part) else nav.go("security") }), pal.onWall)
