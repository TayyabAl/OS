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
)

data class Project(
    val id: String, val name: String, val color: String = "blue", val order: Long = 0,
    val board: Boolean = false, val sort: String = "Smart", val sample: Boolean = false,
)

data class Section(val id: String, val name: String, val proj: String, val order: Long = 0)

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
    val theme: String = "Midnight",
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
}

fun taskOf(o: JSONObject) = Task(
    o.getString("id"), o.getString("t"), o.optString("note"), o.optInt("p", 4), o.s("proj"), o.s("sec"), o.s("parent"),
    o.optJSONArray("labels").strings(), o.s("due"), o.s("time"), o.s("rep"), o.optInt("dur", 30),
    o.optInt("rem", 0).takeIf { it >= 0 }, o.s("day"), o.optBoolean("done"), o.optLong("doneAt"), o.optLong("at"),
    o.optLong("order"), o.optBoolean("hist"), o.optBoolean("sample"),
    o.optString("kind", "task"), o.optString("place")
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
    o.optBoolean("morning", true), o.optBoolean("phoneCal"), o.optString("theme", "Midnight"), o.optString("mode", "Auto"),
    o.optJSONArray("filters").objects().map { Filter(it.getString("name"), it.optString("q"), it.optInt("p"), it.optString("w"), it.optString("proj")) }, o.s("inbox"), o.optString("syncToken", "*").ifEmpty { "*" },
    o.optLong("lastSync"), o.optJSONArray("queue").strings(), o.optLong("cartAt"),
    o.optJSONObject("aisles")?.let { a -> a.keys().asSequence().associateWith { a.getString(it) } } ?: emptyMap()
)
