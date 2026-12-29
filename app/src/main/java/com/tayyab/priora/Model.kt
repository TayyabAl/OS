package com.tayyab.priora

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

data class Task(
    val id: String,
    val t: String,
    val note: String = "",
    /** 1 is the most important, 4 is none. Todoist stores it the other way round. */
    val p: Int = 4,
    val proj: String? = null,
    val sec: String? = null,
    val parent: String? = null,
    val labels: List<String> = emptyList(),
    val due: String? = null,
    val time: String? = null,
    val rep: String? = null,
    val dur: Int = 30,
    /** Minutes before the time that the phone rings. Null means no reminder. */
    val rem: Int? = 0,
    /** The date this was put in "My day" by hand. */
    val day: String? = null,
    val done: Boolean = false,
    val doneAt: Long = 0,
    val at: Long = 0,
    val order: Long = 0,
    /** A record that a repeating task was done once. Never synced. */
    val hist: Boolean = false,
    val sample: Boolean = false,
    /** "task", "event", "appointment" or "grocery". Todoist and Claude see the last three as a tag of that name. */
    val kind: String = "task",
    val place: String = "",
    /** Pictures and files on this phone, each "stored name|shown name". */
    val files: List<String> = emptyList(),
    /** What a grocery costs, all of it together. */
    val price: Double = 0.0,
)

data class Project(
    val id: String, val name: String, val color: String = "blue", val order: Long = 0,
    val board: Boolean = false, val sort: String = "Smart", val sample: Boolean = false,
)

data class Section(val id: String, val name: String, val proj: String, val order: Long = 0)

/** With a [target] it counts repetitions in rounds, without one it is a plain number. */
data class Counter(val id: String, val name: String, val n: Int = 0, val target: Int = 0, val rounds: Int = 0, val step: Int = 1, val color: String = "teal", val days: Map<String, Int> = emptyMap())
/** [phase] is "", "Focus", "Break" or "Long break". It runs until [end], or is paused with [left] milliseconds to go. */
data class FocusState(val phase: String = "", val end: Long = 0, val left: Long = 0, val round: Int = 1, val task: String = "", val work: Int = 25, val rest: Int = 5, val long: Int = 15, val rounds: Int = 4)

/** Something for certain days of the week. [log] holds how often it was done on each day. With a [counter] it follows that counter. */
data class Habit(val id: String, val name: String, val color: String = "green", val on: List<Int> = (1..7).toList(), val target: Int = 1, val time: String = "", val counter: String = "", val log: Map<String, Int> = emptyMap(), val at: Long = 0, /** The times of a day, one for each of [target]. */ val slots: List<String> = emptyList(), /** The first day and the number of days, if it ends. */ val start: String = "", val days: Int = 0)
/** A note, or with a [day] the diary page of that day. The text carries its bold and lists as Markdown. */
data class Memo(val id: String, val title: String = "", val body: String = "", val at: Long = 0, val pin: Boolean = false, val color: String = "", val day: String = "", val mood: Int = 0,
    val book: String = "", /** The page this page lies in. */ val parent: String = "", val icon: String = "", /** A wallpaper's name, or one of [files]. */ val cover: String = "",
    val tags: List<String> = emptyList(), val files: List<String> = emptyList(), val arch: Boolean = false, /** When it was thrown away. It is kept for 30 days. */ val trash: Long = 0, val lock: Boolean = false, /** The meeting this page was written in. */ val task: String = "")
/** Something that was done, and when. A [secret] one is only seen behind the PIN. */
data class Since(val id: String, val title: String, val icon: String = "📍", val color: String = "teal", /** Moments in milliseconds, the newest first. */ val log: List<Long> = emptyList(), /** Remind after so many days, 0 for never. */ val every: Int = 0, val secret: Boolean = false)
/** A birthday, an anniversary, or any day to count down to. */
data class Big(val id: String, val title: String, val date: String, val kind: String = "until", val time: String = "", val icon: String = "🎂", /** Days before to remind. */ val rem: List<Int> = listOf(0, 1, 7))
data class Meal(val day: String, val name: String, val kcal: Int, val slot: String, val id: String = "")
data class Bit(val text: String, val done: Boolean = false, val day: Int = 0, val time: String = "", val cost: Double = 0.0, val id: String = "")
data class Trip(val id: String, val name: String, val from: String, val to: String, val budget: Double = 0.0, val plan: List<Bit> = emptyList(), val pack: List<Bit> = emptyList(), val book: List<Bit> = emptyList(), val spent: List<Bit> = emptyList())
/** First and last day of a period. */
data class Flow(val from: String, val to: String = "")
/** A script with its recording. [kind] is audio, video or screen, and empty until something is recorded. */
data class Rec(val id: String, val title: String, val script: String = "", val file: String = "", val kind: String = "", val secs: Int = 0, val at: Long = 0, /** Where it can be heard online. */ val link: String = "", /** An answer to an interview question. */ val ask: Boolean = false)
/** What stands at the top of a PDF with a recording. */
data class Contact(val name: String = "", val phone: String = "", val email: String = "", val web: String = "")
/** A place in a book. A [lit] one is a paragraph marked with colour, the others are bookmarks. */
data class Mark(val pos: Int, val text: String = "", val lit: Boolean = false, val at: Long = 0)
/** A book on the shelf. [pos] counts pages in a PDF and paragraphs in other books. */
data class Read(val id: String, val title: String, val author: String = "", val file: String = "", val kind: String = "epub", val cover: String = "", val pos: Int = 0, val total: Int = 0, val at: Long = 0, val added: Long = 0, val done: Boolean = false, val marks: List<Mark> = emptyList(), /** The note its lines are kept in. */ val note: String = "")
data class Book(val id: String, val name: String, val icon: String = "📓", val color: String = "blue")

/** A search the user keeps. */
data class Filter(val name: String, val q: String = "", val p: Int = 0, val w: String = "", val proj: String = "")

data class Db(
    val tasks: List<Task> = emptyList(),
    val projects: List<Project> = emptyList(),
    val sections: List<Section> = emptyList(),
    val name: String = "",
    val goal: Int = 5,
    val welcomed: Boolean = false,
    val reminders: Boolean = true,
    val morning: Boolean = true,
    val phoneCal: Boolean = false,
    val theme: String = "Emerald",
    /** "Auto" follows the phone, or "Light" or "Dark". */
    val mode: String = "Auto",
    val filters: List<Filter> = emptyList(),
    val inbox: String? = null,
    val syncToken: String = "*",
    val lastSync: Long = 0,
    /** Changes not sent to Todoist yet, each a Todoist sync command. */
    val queue: List<String> = emptyList(),
    /** Things ticked before this moment have left the cart. */
    val cartAt: Long = 0,
    /** Aisles the user chose, by the name of the thing. */
    val aisles: Map<String, String> = emptyMap(),
    val counters: List<Counter> = emptyList(),
    val focus: FocusState = FocusState(),
    /** Minutes of focus on each day. */
    val focused: Map<String, Int> = emptyMap(),
    /** Keep the next task, with its countdown, among the notifications. */
    val pinNext: Boolean = true,
    /** Reminders go on ringing until they are answered. */
    val insist: Boolean = false,
    /** The user's own picture behind the app: its file, whether it is light, and a colour from it. */
    val evening: Boolean = true,
    /** The phone calendars to show, by id. Null means all of them. */
    val cals: List<String>? = null,
    val voice: String = "en-PK",
    val habits: List<Habit> = emptyList(),
    val memos: List<Memo> = emptyList(),
    val books: List<Book> = emptyList(),
    /** Notes one below the other instead of side by side. */
    val rows: Boolean = false,
    val reads: List<Read> = emptyList(),
    /** Minutes read on each day. */
    val readDays: Map<String, Int> = emptyMap(),
    val readGoal: Int = 15,
    val readSize: Int = 18,
    val paper: String = "Paper",
    val serif: Boolean = true,
    val recs: List<Rec> = emptyList(),
    val contact: Contact = Contact(),
    /** How fast a script moves while recording, 0 to 5. */
    val pace: Int = 2,
    val since: List<Since> = emptyList(),
    val bigs: List<Big> = emptyList(),
    val meals: List<Meal> = emptyList(),
    val kcal: Int = 2000,
    val trips: List<Trip> = emptyList(),
    val flows: List<Flow> = emptyList(),
    /** The expected birth day of a baby, or empty. */
    val baby: String = "",
    /** The user's own affirmations, those they keep, and when one is sent. */
    val lines: List<String> = emptyList(),
    val loved: List<String> = emptyList(),
    val lineAt: String = "07:30",
    val lineHome: Boolean = true,
    /** Routes, markets, clothes and health. */
    val more: Extra = Extra(),
    /** What the groceries may cost. */
    val shopMax: Double = 0.0,
    val photo: String = "", val photoPale: Boolean = false, val photoAc: Long = 0x2C3E96,
) {
    /** Everything but the shopping, which has a page of its own. */
    val todo: List<Task> by lazy { tasks.filter { it.kind != "grocery" && (it.proj == null || it.proj !in apart) } }
    /** Projects that keep to themselves: an index, a list to look things up in. */
    val apart: Set<String> by lazy { projects.filter { p -> more.items.firstOrNull { it.id == "apart/${p.id}" }?.let { it.s("on") == "1" } ?: p.name.contains(Regex("\\bindex\\b", RegexOption.IGNORE_CASE)) }.map { it.id }.toSet() }
    val shop: List<Task> by lazy { tasks.filter { it.kind == "grocery" } }
}

val Task.date: LocalDate? get() = due?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
val Task.meets get() = kind == "event" || kind == "appointment"
/** The day it counts for now. An event that repeats is not ticked off, so it moves on by itself. */
fun Task.on(now: LocalDate = LocalDate.now()): LocalDate? { val d = date ?: return null; return if (!meets || rep == null || done || d >= now) d else Parse.next(rep, d, now.minusDays(1)) ?: d }
/** Late is for things to do. An event that is over is simply over. */
fun Task.late(now: LocalDate = LocalDate.now()) = !meets && !done && date.let { it != null && it < now }
fun Task.over(now: LocalDate = LocalDate.now()) = meets && on(now).let { it != null && it < now }
val Task.clock: LocalTime? get() = time?.let { runCatching { LocalTime.parse(it) }.getOrNull() }

private fun JSONObject.s(k: String): String? = if (isNull(k)) null else optString(k).ifEmpty { null }

fun Task.json() = JSONObject().apply {
    put("id", id); put("t", t); put("note", note); put("p", p); put("proj", proj); put("sec", sec); put("parent", parent)
    put("labels", JSONArray(labels)); put("due", due); put("time", time); put("rep", rep); put("dur", dur)
    put("rem", rem ?: -1); put("day", day); put("done", done); put("doneAt", doneAt); put("at", at); put("order", order)
    if (hist) put("hist", true); if (sample) put("sample", true)
    if (kind != "task") put("kind", kind); if (place.isNotEmpty()) put("place", place)
    if (files.isNotEmpty()) put("files", JSONArray(files)); if (price > 0) put("price", price)
}

fun taskOf(o: JSONObject) = Task(
    o.getString("id"), o.getString("t"), o.optString("note"), o.optInt("p", 4), o.s("proj"), o.s("sec"), o.s("parent"),
    o.optJSONArray("labels").strings(), o.s("due"), o.s("time"), o.s("rep"), o.optInt("dur", 30),
    o.optInt("rem", 0).takeIf { it >= 0 }, o.s("day"), o.optBoolean("done"), o.optLong("doneAt"), o.optLong("at"),
    o.optLong("order"), o.optBoolean("hist"), o.optBoolean("sample"),
    o.optString("kind", "task"), o.optString("place"), o.optJSONArray("files").strings(), o.optDouble("price", 0.0)
)

fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }
fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

fun Db.json(forBackup: Boolean = false) = JSONObject().apply {
    put("priora", 1)
    put("tasks", JSONArray(tasks.map { it.json() }))
    put("projects", JSONArray(projects.map {
        JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("order", it.order)
            .put("board", it.board).put("sort", it.sort).put("sample", it.sample)
    }))
    put("sections", JSONArray(sections.map {
        JSONObject().put("id", it.id).put("name", it.name).put("proj", it.proj).put("order", it.order)
    }))
    put("name", name); put("goal", goal); put("welcomed", welcomed); put("reminders", reminders)
    put("morning", morning); put("phoneCal", phoneCal)
    put("theme", theme); put("mode", mode)
    put("counters", JSONArray(counters.map { JSONObject().put("id", it.id).put("name", it.name).put("n", it.n).put("target", it.target).put("rounds", it.rounds).put("step", it.step).put("color", it.color).put("days", JSONObject(it.days)) }))
    put("focused", JSONObject(focused)); put("pinNext", pinNext); put("insist", insist)
    put("focus", focus.let { JSONObject().put("phase", if (forBackup) "" else it.phase).put("end", it.end).put("left", it.left).put("round", it.round).put("task", it.task).put("work", it.work).put("rest", it.rest).put("long", it.long).put("rounds", it.rounds) })
    if (!forBackup) { put("photo", photo); put("photoPale", photoPale); put("photoAc", photoAc) }
    put("evening", evening); put("voice", voice); put("shopMax", shopMax); if (cals != null && !forBackup) put("cals", JSONArray(cals))
    put("habits", JSONArray(habits.map { JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("on", JSONArray(it.on)).put("target", it.target).put("time", it.time).put("counter", it.counter).put("log", JSONObject(it.log)).put("at", it.at).put("slots", JSONArray(it.slots)).put("start", it.start).put("days", it.days) }))
    put("memos", JSONArray(memos.map { JSONObject().put("id", it.id).put("title", it.title).put("body", it.body).put("at", it.at).put("pin", it.pin).put("color", it.color).put("day", it.day).put("mood", it.mood).put("book", it.book).put("parent", it.parent).put("icon", it.icon).put("cover", it.cover).put("tags", JSONArray(it.tags)).put("files", JSONArray(it.files)).put("arch", it.arch).put("trash", it.trash).put("lock", it.lock).put("task", it.task) }))
    put("books", JSONArray(books.map { JSONObject().put("id", it.id).put("name", it.name).put("icon", it.icon).put("color", it.color) })); put("rows", rows)
    put("reads", JSONArray(reads.map { JSONObject().put("id", it.id).put("title", it.title).put("author", it.author).put("file", it.file).put("kind", it.kind).put("cover", it.cover).put("pos", it.pos).put("total", it.total).put("at", it.at).put("added", it.added).put("done", it.done).put("note", it.note).put("marks", JSONArray(it.marks.map { k -> JSONObject().put("pos", k.pos).put("text", k.text).put("lit", k.lit).put("at", k.at) })) }))
    put("readDays", JSONObject(readDays)); put("readGoal", readGoal); put("readSize", readSize); put("paper", paper); put("serif", serif); put("pace", pace)
    put("since", JSONArray(since.map { JSONObject().put("id", it.id).put("title", it.title).put("icon", it.icon).put("color", it.color).put("log", JSONArray(it.log)).put("every", it.every).put("secret", it.secret) }))
    put("bigs", JSONArray(bigs.map { JSONObject().put("id", it.id).put("title", it.title).put("date", it.date).put("kind", it.kind).put("time", it.time).put("icon", it.icon).put("rem", JSONArray(it.rem)) }))
    put("meals", JSONArray(meals.map { JSONObject().put("day", it.day).put("name", it.name).put("kcal", it.kcal).put("slot", it.slot).put("id", it.id) })); put("kcal", kcal)
    fun bits(l: List<Bit>) = JSONArray(l.map { JSONObject().put("text", it.text).put("done", it.done).put("day", it.day).put("time", it.time).put("cost", it.cost).put("id", it.id) })
    put("trips", JSONArray(trips.map { JSONObject().put("id", it.id).put("name", it.name).put("from", it.from).put("to", it.to).put("budget", it.budget).put("plan", bits(it.plan)).put("pack", bits(it.pack)).put("book", bits(it.book)).put("spent", bits(it.spent)) }))
    put("flows", JSONArray(flows.map { JSONObject().put("from", it.from).put("to", it.to) })); put("baby", baby); put("lines", JSONArray(lines)); put("loved", JSONArray(loved)); put("lineAt", lineAt); put("lineHome", lineHome); put("more", more.json())
    put("recs", JSONArray(recs.map { JSONObject().put("id", it.id).put("title", it.title).put("script", it.script).put("file", it.file).put("kind", it.kind).put("secs", it.secs).put("at", it.at).put("link", it.link).put("ask", it.ask) }))
    put("contact", JSONObject().put("name", contact.name).put("phone", contact.phone).put("email", contact.email).put("web", contact.web))
    put("cartAt", cartAt); put("aisles", JSONObject(aisles))
    put("filters", JSONArray(filters.map { JSONObject().put("name", it.name).put("q", it.q).put("p", it.p).put("w", it.w).put("proj", it.proj) }))
    if (!forBackup) {
        put("inbox", inbox); put("syncToken", syncToken); put("lastSync", lastSync); put("queue", JSONArray(queue))
    }
}

fun dbOf(o: JSONObject) = Db(
    o.optJSONArray("tasks").objects().map(::taskOf),
    o.optJSONArray("projects").objects().map {
        Project(it.getString("id"), it.getString("name"), it.optString("color", "blue"), it.optLong("order"),
            it.optBoolean("board"), it.optString("sort", "Smart"), it.optBoolean("sample"))
    },
    o.optJSONArray("sections").objects().map { Section(it.getString("id"), it.getString("name"), it.getString("proj"), it.optLong("order")) },
    o.optString("name"), o.optInt("goal", 5), o.optBoolean("welcomed"), o.optBoolean("reminders", true),
    o.optBoolean("morning", true), o.optBoolean("phoneCal"), o.optString("theme", "Emerald"), o.optString("mode", "Auto"),
    o.optJSONArray("filters").objects().map { Filter(it.getString("name"), it.optString("q"), it.optInt("p"), it.optString("w"), it.optString("proj")) }, o.s("inbox"), o.optString("syncToken", "*").ifEmpty { "*" },
    o.optLong("lastSync"), o.optJSONArray("queue").strings(), o.optLong("cartAt"),
    o.optJSONObject("aisles")?.let { a -> a.keys().asSequence().associateWith { a.getString(it) } } ?: emptyMap(),
    o.optJSONArray("counters").objects().map { Counter(it.getString("id"), it.getString("name"), it.optInt("n"), it.optInt("target"), it.optInt("rounds"), it.optInt("step", 1), it.optString("color", "teal"), it.optJSONObject("days").ints()) },
    (o.optJSONObject("focus") ?: JSONObject()).let { FocusState(it.optString("phase"), it.optLong("end"), it.optLong("left"), it.optInt("round", 1), it.optString("task"), it.optInt("work", 25), it.optInt("rest", 5), it.optInt("long", 15), it.optInt("rounds", 4)) },
    o.optJSONObject("focused").ints(), o.optBoolean("pinNext", true), o.optBoolean("insist"), o.optBoolean("evening", true), if (o.has("cals")) o.optJSONArray("cals").strings() else null, o.optString("voice", "en-PK"),
    o.optJSONArray("habits").objects().map { h -> Habit(h.getString("id"), h.getString("name"), h.optString("color", "green"), h.optJSONArray("on").let { a -> if (a == null) (1..7).toList() else (0 until a.length()).map { a.getInt(it) } }, h.optInt("target", 1), h.optString("time"), h.optString("counter"), h.optJSONObject("log").ints(), h.optLong("at"), h.optJSONArray("slots").strings(), h.optString("start"), h.optInt("days")) },
    o.optJSONArray("memos").objects().map { Memo(it.getString("id"), it.optString("title"), it.optString("body"), it.optLong("at"), it.optBoolean("pin"), it.optString("color"), it.optString("day"), it.optInt("mood"), it.optString("book"), it.optString("parent"), it.optString("icon"), it.optString("cover"), it.optJSONArray("tags").strings(), it.optJSONArray("files").strings(), it.optBoolean("arch"), it.optLong("trash"), it.optBoolean("lock"), it.optString("task")) },
    o.optJSONArray("books").objects().map { Book(it.getString("id"), it.getString("name"), it.optString("icon", "📓"), it.optString("color", "blue")) }, o.optBoolean("rows"),
    o.optJSONArray("reads").objects().map { Read(it.getString("id"), it.getString("title"), it.optString("author"), it.optString("file"), it.optString("kind", "epub"), it.optString("cover"), it.optInt("pos"), it.optInt("total"), it.optLong("at"), it.optLong("added"), it.optBoolean("done"), it.optJSONArray("marks").objects().map { k -> Mark(k.optInt("pos"), k.optString("text"), k.optBoolean("lit"), k.optLong("at")) }, it.optString("note")) },
    o.optJSONObject("readDays").ints(), o.optInt("readGoal", 15), o.optInt("readSize", 18), o.optString("paper", "Paper"), o.optBoolean("serif", true),
    o.optJSONArray("recs").objects().map { Rec(it.getString("id"), it.optString("title"), it.optString("script"), it.optString("file"), it.optString("kind"), it.optInt("secs"), it.optLong("at"), it.optString("link"), it.optBoolean("ask")) },
    o.optJSONObject("contact").let { if (it == null) Contact() else Contact(it.optString("name"), it.optString("phone"), it.optString("email"), it.optString("web")) }, o.optInt("pace", 2),
    o.optJSONArray("since").objects().map { x -> Since(x.getString("id"), x.optString("title"), x.optString("icon", "📍"), x.optString("color", "teal"), x.optJSONArray("log").let { a -> if (a == null) emptyList() else List(a.length()) { a.getLong(it) } }, x.optInt("every"), x.optBoolean("secret")) },
    o.optJSONArray("bigs").objects().map { x -> Big(x.getString("id"), x.optString("title"), x.getString("date"), x.optString("kind", "until"), x.optString("time"), x.optString("icon", "🎂"), x.optJSONArray("rem").let { a -> if (a == null) emptyList() else List(a.length()) { a.getInt(it) } }) },
    o.optJSONArray("meals").objects().map { Meal(it.optString("day"), it.optString("name"), it.optInt("kcal"), it.optString("slot"), it.optString("id")) }, o.optInt("kcal", 2000),
    o.optJSONArray("trips").objects().map { Trip(it.getString("id"), it.optString("name"), it.getString("from"), it.getString("to"), it.optDouble("budget", 0.0), bits(it, "plan"), bits(it, "pack"), bits(it, "book"), bits(it, "spent")) },
    o.optJSONArray("flows").objects().map { Flow(it.getString("from"), it.optString("to")) }, o.optString("baby"), o.optJSONArray("lines").strings(), o.optJSONArray("loved").strings(), o.optString("lineAt", "07:30"), o.optBoolean("lineHome", true), extraOf(o.optJSONObject("more")),
    o.optDouble("shopMax", 0.0), o.optString("photo"), o.optBoolean("photoPale"), o.optLong("photoAc", 0x2C3E96)
)

internal fun JSONObject?.ints(): Map<String, Int> = this?.let { o -> o.keys().asSequence().associateWith { o.getInt(it) } } ?: emptyMap()
private fun bits(o: JSONObject, k: String) = o.optJSONArray(k).objects().map { Bit(it.optString("text"), it.optBoolean("done"), it.optInt("day"), it.optString("time"), it.optDouble("cost", 0.0), it.optString("id")) }

/** These data with everything from [b] that is missing here. What is here is never changed or removed. */
fun Db.join(b: Db): Db { fun <T> plus(a: List<T>, c: List<T>, id: (T) -> Any): List<T> { val h = a.map(id).toSet(); return a + c.filter { id(it) !in h } }
    return copy(name = name.ifEmpty { b.name }, filters = plus(filters, b.filters) { it.name }, aisles = b.aisles + aisles, counters = plus(counters, b.counters) { it.id }, focused = b.focused + focused, habits = plus(habits, b.habits) { it.id }, memos = plus(memos, b.memos.filter { x -> x.day.isEmpty() || memos.none { it.day == x.day } }) { it.id }, books = plus(books, b.books) { it.id }, reads = plus(reads, b.reads) { it.id }, readDays = b.readDays + readDays,
        recs = plus(recs, b.recs) { it.id }, contact = if (contact == Contact()) b.contact else contact, since = plus(since, b.since) { it.id }, bigs = plus(bigs, b.bigs) { it.id }, meals = plus(meals, b.meals) { it.id }, trips = plus(trips, b.trips) { it.id }, flows = plus(flows, b.flows) { it.from }, baby = baby.ifEmpty { b.baby }, lines = (lines + b.lines).distinct(), loved = (loved + b.loved).distinct(), shopMax = if (shopMax > 0) shopMax else b.shopMax,
        more = more.let { m -> val o = b.more; m.copy(hubs = plus(m.hubs, o.hubs) { it.id }, ways = plus(m.ways, o.ways) { it.id }, stops = plus(m.stops, o.stops) { it.id }, venues = plus(m.venues, o.venues) { it.id }, areas = plus(m.areas, o.areas) { it.id }, clothes = plus(m.clothes, o.clothes) { it.id }, outfits = plus(m.outfits, o.outfits) { it.id }, wear = o.wear + m.wear, people = plus(m.people, o.people) { it.id }, meds = plus(m.meds, o.meds) { it.id }, visits = plus(m.visits, o.visits) { it.id }, vitals = plus(m.vitals, o.vitals) { it.id }, items = plus(m.items, o.items) { it.id }, medLock = m.medLock || o.medLock, locked = (m.locked + o.locked).distinct(), namaz = m.namaz.copy(done = (o.namaz.done + m.namaz.done).distinct(), owed = o.namaz.owed + m.namaz.owed)) }) }
