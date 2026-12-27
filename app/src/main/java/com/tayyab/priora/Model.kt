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
data class Habit(val id: String, val name: String, val color: String = "green", val on: List<Int> = (1..7).toList(), val target: Int = 1, val time: String = "", val counter: String = "", val log: Map<String, Int> = emptyMap(), val at: Long = 0)
/** A note, or with a [day] the diary page of that day. The text carries its bold and lists as Markdown. */
data class Memo(val id: String, val title: String = "", val body: String = "", val at: Long = 0, val pin: Boolean = false, val color: String = "", val day: String = "", val mood: Int = 0,
    val book: String = "", /** The page this page lies in. */ val parent: String = "", val icon: String = "", /** A wallpaper's name, or one of [files]. */ val cover: String = "",
    val tags: List<String> = emptyList(), val files: List<String> = emptyList(), val arch: Boolean = false, /** When it was thrown away. It is kept for 30 days. */ val trash: Long = 0, val lock: Boolean = false)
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
    /** What the groceries may cost. */
    val shopMax: Double = 0.0,
    val photo: String = "", val photoPale: Boolean = false, val photoAc: Long = 0x2C3E96,
) {
    /** Everything but the shopping, which has a page of its own. */
    val todo: List<Task> by lazy { tasks.filter { it.kind != "grocery" } }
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
    put("habits", JSONArray(habits.map { JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("on", JSONArray(it.on)).put("target", it.target).put("time", it.time).put("counter", it.counter).put("log", JSONObject(it.log)).put("at", it.at) }))
    put("memos", JSONArray(memos.map { JSONObject().put("id", it.id).put("title", it.title).put("body", it.body).put("at", it.at).put("pin", it.pin).put("color", it.color).put("day", it.day).put("mood", it.mood).put("book", it.book).put("parent", it.parent).put("icon", it.icon).put("cover", it.cover).put("tags", JSONArray(it.tags)).put("files", JSONArray(it.files)).put("arch", it.arch).put("trash", it.trash).put("lock", it.lock) }))
    put("books", JSONArray(books.map { JSONObject().put("id", it.id).put("name", it.name).put("icon", it.icon).put("color", it.color) })); put("rows", rows)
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
    o.optJSONArray("habits").objects().map { h -> Habit(h.getString("id"), h.getString("name"), h.optString("color", "green"), h.optJSONArray("on").let { a -> if (a == null) (1..7).toList() else (0 until a.length()).map { a.getInt(it) } }, h.optInt("target", 1), h.optString("time"), h.optString("counter"), h.optJSONObject("log").ints(), h.optLong("at")) },
    o.optJSONArray("memos").objects().map { Memo(it.getString("id"), it.optString("title"), it.optString("body"), it.optLong("at"), it.optBoolean("pin"), it.optString("color"), it.optString("day"), it.optInt("mood"), it.optString("book"), it.optString("parent"), it.optString("icon"), it.optString("cover"), it.optJSONArray("tags").strings(), it.optJSONArray("files").strings(), it.optBoolean("arch"), it.optLong("trash"), it.optBoolean("lock")) },
    o.optJSONArray("books").objects().map { Book(it.getString("id"), it.getString("name"), it.optString("icon", "📓"), it.optString("color", "blue")) }, o.optBoolean("rows"),
    o.optDouble("shopMax", 0.0), o.optString("photo"), o.optBoolean("photoPale"), o.optLong("photoAc", 0x2C3E96)
)

private fun JSONObject?.ints(): Map<String, Int> = this?.let { o -> o.keys().asSequence().associateWith { o.getInt(it) } } ?: emptyMap()
