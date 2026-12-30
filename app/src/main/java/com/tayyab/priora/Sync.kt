package com.tayyab.priora

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/** Keeps the phone and the user's own Todoist account the same, through Todoist's public Sync API. */
object Sync {
    var url = "https://api.todoist.com/api/v1/sync"
    const val BATCH = 90

    class Refused(val code: Int, message: String) : Exception(message)

    fun cmd(type: String, args: JSONObject, tempId: String? = null): String =
        JSONObject().put("type", type).put("uuid", UUID.randomUUID().toString()).put("args", args)
            .apply { if (tempId != null) put("temp_id", tempId) }.toString()

    fun dueJson(t: Task): Any {
        val d = t.due ?: return JSONObject.NULL
        val o = JSONObject().put("date", if (t.time != null) "${d}T${t.time}:00" else d)
        if (t.rep != null) o.put("string", Parse.base(t.rep) + (t.time?.let { " at $it" } ?: "") + Parse.tail(t.rep)).put("lang", "en").put("is_recurring", true)
        return o
    }

    private val KINDS = listOf("event", "appointment", "grocery")
    fun tags(t: Task) = JSONArray(t.labels + if (t.kind != "task") listOf(t.kind) else emptyList())
    fun words(t: Task) = listOf(t.note, if (t.place.isEmpty()) "" else "Place: ${t.place}", if (t.price <= 0) "" else "Price: ${money(t.price)}").filter { it.isNotEmpty() }.joinToString("\n")
    private val priceLine = Regex("(?im)^price:[ \\t]*(?:rs\\.?[ \\t]*)?([\\d,]+(?:\\.\\d+)?)[ \\t]*$\\n?")
    fun money(v: Double): String = if (v == Math.floor(v)) v.toLong().toString() else "%.2f".format(java.util.Locale.ROOT, v)
    private val placeLine = Regex("(?im)^place:[ \\t]*(.+)$\\n?")

    fun addTask(t: Task) = cmd("item_add", JSONObject().apply {
        put("content", t.t); put("description", words(t)); put("priority", 5 - t.p); put("labels", tags(t))
        if (t.due != null) put("due", dueJson(t))
        if (t.parent != null) put("parent_id", t.parent) else {
            if (t.proj != null) put("project_id", t.proj)
            if (t.sec != null) put("section_id", t.sec)
        }
    }, t.id)

    /** The commands that turn [a] into [b]. */
    fun changes(a: Task, b: Task, inbox: String?): List<String> {
        val o = JSONObject()
        if (a.t != b.t) o.put("content", b.t)
        if (words(a) != words(b)) o.put("description", words(b))
        if (a.p != b.p) o.put("priority", 5 - b.p)
        if (a.labels != b.labels || a.kind != b.kind) o.put("labels", tags(b))
        if (a.due != b.due || a.time != b.time || a.rep != b.rep) o.put("due", dueJson(b))
        val out = ArrayList<String>()
        if (o.length() > 0) out += cmd("item_update", o.put("id", b.id))
        if (b.parent == null && (a.proj != b.proj || a.sec != b.sec || a.parent != null)) {
            val m = JSONObject().put("id", b.id)
            if (b.sec != null) m.put("section_id", b.sec) else (b.proj ?: inbox)?.let { m.put("project_id", it) }
            if (m.length() > 1) out += cmd("item_move", m)
        }
        return out
    }

    fun call(token: String, syncToken: String, commands: List<String>): JSONObject {
        fun e(s: String) = URLEncoder.encode(s, "UTF-8")
        val body = "sync_token=${e(syncToken)}&resource_types=${e("[\"items\",\"projects\",\"sections\"]")}" +
            if (commands.isEmpty()) "" else "&commands=${e(commands.joinToString(",", "[", "]"))}"
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"; c.connectTimeout = 15000; c.readTimeout = 40000; c.doOutput = true
            c.setRequestProperty("Authorization", "Bearer $token")
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            c.outputStream.use { it.write(body.toByteArray()) }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw Refused(code, "Todoist answered $code")
            return JSONObject(text)
        } finally { c.disconnect() }
    }

    private fun JSONObject.s(k: String): String? = if (isNull(k)) null else optString(k).ifEmpty { null }

    /** A Todoist task as ours. What only this phone knows (my day, length, reminder) is kept from [old]. */
    fun task(o: JSONObject, old: Task?, inbox: String?, zone: ZoneId = ZoneId.systemDefault()): Task {
        val due = o.optJSONObject("due")
        val raw = due?.s("date")
        var date = raw?.take(10)
        var time: String? = null
        if (raw != null && raw.length > 10) {
            val at = if (raw.endsWith("Z")) Instant.parse(raw).atZone(zone).toLocalDateTime() else LocalDateTime.parse(raw.take(19))
            date = at.toLocalDate().toString(); time = at.format(DateTimeFormatter.ofPattern("HH:mm"))
        }
        val base = old ?: Task(o.getString("id"), "")
        val proj = o.s("project_id")
        val text = o.optString("description"); val labels = o.optJSONArray("labels").strings()
        return base.copy(
            id = o.getString("id"), t = o.optString("content"), note = text.replace(placeLine, "").replace(priceLine, "").trim(), price = priceLine.find(text)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0, place = placeLine.find(text)?.groupValues?.get(1)?.trim().orEmpty(),
            kind = KINDS.firstOrNull { k -> labels.any { it.equals(k, true) } } ?: "task", p = (5 - o.optInt("priority", 1)).coerceIn(1, 4),
            proj = if (proj == inbox) null else proj, sec = o.s("section_id"), parent = o.s("parent_id"), labels = labels.filter { l -> KINDS.none { it.equals(l, true) } },
            due = date, time = time, rep = if (due?.optBoolean("is_recurring") == true) due.s("string") else null,
            done = o.optBoolean("checked"),
            doneAt = if (!o.optBoolean("checked")) 0 else runCatching { Instant.parse(o.getString("completed_at")).toEpochMilli() }.getOrDefault(System.currentTimeMillis()),
            at = runCatching { Instant.parse(o.getString("added_at")).toEpochMilli() }.getOrDefault(base.at),
            order = o.optLong("child_order"), sample = false
        )
    }

    class Applied(val db: Db, val problems: List<String>)

    /** Put Todoist's answer into [db]. [sent] are the commands that went with the request. */
    fun apply(db: Db, r: JSONObject, sent: List<String>): Applied {
        val problems = ArrayList<String>()
        val status = r.optJSONObject("sync_status")
        val refusedAdds = HashSet<String>()
        for (c in sent) {
            val o = JSONObject(c); val s = status?.opt(o.getString("uuid"))
            if (s is JSONObject) {
                problems += s.optString("error", "Todoist did not accept a change")
                if (o.getString("type").endsWith("_add")) refusedAdds += o.optString("temp_id")
            }
        }
        // New things get Todoist's own ids, here and in the changes still waiting.
        val map = r.optJSONObject("temp_id_mapping") ?: JSONObject()
        fun id(x: String?) = if (x != null && map.has(x)) map.getString(x) else x
        val sentSet = sent.toSet()
        var queue = db.queue.filter { it !in sentSet }
        for (k in map.keys()) queue = queue.map { it.replace("\"$k\"", "\"${map.getString(k)}\"") }
        val waiting = queue.mapNotNull { q -> JSONObject(q).let { it.getJSONObject("args").optString("id").ifEmpty { it.optString("temp_id") } }.ifEmpty { null } }.toSet()

        val rp = r.optJSONArray("projects").objects(); val ri = r.optJSONArray("items").objects(); val rs = r.optJSONArray("sections").objects()
        val inbox = rp.firstOrNull { it.optBoolean("inbox_project") || it.optBoolean("is_inbox_project") }?.getString("id") ?: db.inbox
        val full = r.optBoolean("full_sync")
        fun gone(o: JSONObject) = o.optBoolean("is_deleted") || o.optBoolean("is_archived")

        val projects = LinkedHashMap<String, Project>()
        db.projects.forEach { p -> id(p.id)!!.let { projects[it] = p.copy(id = it) } }
        rp.filter { it.getString("id") != inbox && it.getString("id") !in waiting }.forEach { o ->
            val i = o.getString("id"); val old = projects[i]
            if (gone(o)) projects.remove(i) else projects[i] = (old ?: Project(i, "")).copy(
                name = o.optString("name"), color = o.optString("color", "charcoal"), order = o.optLong("child_order"),
                board = old?.board ?: (o.optString("view_style") == "board"), sample = false)
        }
        val put = rp.filter { it.optBoolean("is_archived") }.associate { it.getString("id") to it.optString("name") }
        val sections = LinkedHashMap<String, Section>()
        db.sections.forEach { s -> id(s.id)!!.let { sections[it] = s.copy(id = it, proj = id(s.proj)!!) } }
        rs.filter { it.getString("id") !in waiting }.forEach { o ->
            val i = o.getString("id")
            if (gone(o)) sections.remove(i) else sections[i] = Section(i, o.optString("name"), o.optString("project_id"), o.optLong("section_order", sections[i]?.order ?: 0))
        }
        val tasks = LinkedHashMap<String, Task>()
        db.tasks.forEach { t -> id(t.id)!!.let { tasks[it] = t.copy(id = it, proj = id(t.proj), sec = id(t.sec), parent = id(t.parent)) } }
        ri.filter { it.getString("id") !in waiting }.forEach { o ->
            val i = o.getString("id")
            val home = o.s("project_id")
            // A task of a project that is archived, or that Todoist does not name, has no place here.
            if (o.optBoolean("is_deleted") || home != null && home != inbox && inbox != null && home !in projects && home !in put) tasks.remove(i) else tasks[i] = task(o, tasks[i], inbox)
        }
        if (full) {
            // A full answer lists every open task, so an open one missing from it was removed elsewhere.
            val there = ri.map { it.getString("id") }.toSet(); val new = map.keys().asSequence().map { map.getString(it) }.toSet()
            tasks.values.removeAll { !it.done && !it.hist && it.id !in there && it.id !in new && it.id !in waiting && it.id !in refusedAdds }
            val pj = rp.map { it.getString("id") }.toSet()
            projects.keys.removeAll { it !in pj && it !in new && it !in waiting && it !in refusedAdds }
        }
        val shelf = tasks.values.filter { it.proj in put && !it.done && !it.hist && it.parent == null && isIndex(put[it.proj].orEmpty()) }.map { entry(it, put[it.proj].orEmpty()) }
        tasks.values.removeAll { it.proj in put && !it.done }
        val known = projects.keys
        return Applied(db.copy(more = if (shelf.isEmpty()) db.more else db.more.copy(items = db.more.items + shelf.filter { x -> db.more.items.none { it.id == x.id } }), memos = if (map.length() == 0) db.memos else db.memos.map { if (it.task.isEmpty()) it else it.copy(task = id(it.task)!!) }, 
            tasks = tasks.values.map { if (it.proj != null && it.proj !in known) it.copy(proj = null, sec = null) else it },
            projects = projects.values.sortedBy { it.order }, sections = sections.values.filter { it.proj in known }.sortedBy { it.order },
            inbox = inbox, syncToken = r.optString("sync_token", db.syncToken).ifEmpty { db.syncToken }, queue = queue, lastSync = System.currentTimeMillis()
        ), problems)
    }

    fun isIndex(s: String) = s.contains(Regex("\\bindex\\b", RegexOption.IGNORE_CASE))
    /** A task of an index as an entry of the Index. */
    fun entry(t: Task, list: String) = Item("ix" + t.id, "index", mapOf("t" to t.t.trimStart('*', ' '), "list" to list.replace(Regex("\\s*\\bindex\\b\\s*", RegexOption.IGNORE_CASE), " ").trim(), "note" to t.note).filterValues { it.isNotEmpty() }, at = t.at)
    /** Once: entries of an archived index that an older version left in the Inbox go to the Index. Todoist writes them "* 01. Name". */
    fun tidyInbox(db: Db): Db { if (db.more.items.any { it.id == "index/moved" }) return db; val l = db.tasks.filter { it.proj == null && it.parent == null && !it.done && !it.hist && it.due == null && it.kind == "task" && it.t.matches(Regex("\\*\\s+\\d+[.)].*", RegexOption.DOT_MATCHES_ALL)) }; val ids = l.map { it.id }.toSet()
        return db.copy(tasks = db.tasks.filter { it.id !in ids }, more = db.more.copy(items = db.more.items + l.map { entry(it, "Wazaif") }.filter { x -> db.more.items.none { it.id == x.id } } + Item("index/moved", "mark"))) }
    private fun plain(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")
    /** Two entries that say the same: same words, day, time, project and kind. */
    fun same(t: Task) = listOf(plain(t.t), t.due, t.time, t.parent, t.proj, t.kind)
    /** Before a first connection: what is on the phone and in Todoist under the same name gets Todoist's id, so nothing is sent twice. */
    fun meet(db: Db, r: JSONObject): Db { val rp = r.optJSONArray("projects").objects().filter { !it.optBoolean("is_deleted") && !it.optBoolean("is_archived") }; val inbox = rp.firstOrNull { it.optBoolean("inbox_project") || it.optBoolean("is_inbox_project") }?.getString("id"); val ids = HashMap<String, String>()
        fun id(x: String?) = if (x == null) null else ids[x] ?: x
        val there = rp.map { it.getString("id") }.toSet(); val freeP = rp.filter { it.getString("id") != inbox && db.projects.none { p -> p.id == it.getString("id") } }.toMutableList()
        db.projects.filter { !it.sample && it.id !in there }.forEach { p -> freeP.firstOrNull { plain(it.optString("name")) == plain(p.name) }?.let { ids[p.id] = it.getString("id"); freeP -= it } }
        val rs = r.optJSONArray("sections").objects().filter { !it.optBoolean("is_deleted") }; val sIds = rs.map { it.getString("id") }.toSet()
        db.sections.filter { it.id !in sIds }.forEach { s -> rs.firstOrNull { it.optString("project_id") == id(s.proj) && plain(it.optString("name")) == plain(s.name) && it.getString("id") !in ids.values }?.let { ids[s.id] = it.getString("id") } }
        val ri = r.optJSONArray("items").objects().filter { !it.optBoolean("is_deleted") && !it.optBoolean("checked") }.map { task(it, null, inbox) }; val tIds = ri.map { it.id }.toSet(); val free = ri.filter { x -> db.tasks.none { it.id == x.id } }.toMutableList()
        // Parents first, so that subtasks can be found under them. The project may differ, as long as the words and the day agree.
        val open = db.tasks.filter { !it.sample && !it.done && !it.hist && it.id !in tIds }.sortedBy { it.parent != null }
        for (t in open) { val hit = free.filter { plain(it.t) == plain(t.t) && it.due == t.due && it.parent == id(t.parent) && (it.time == t.time || it.time == null || t.time == null) }.let { l -> l.firstOrNull { it.proj == id(t.proj) } ?: l.firstOrNull() } ?: continue; ids[t.id] = hit.id; free -= hit }
        return if (ids.isEmpty()) db else db.copy(projects = db.projects.map { it.copy(id = id(it.id)!!) }, sections = db.sections.map { it.copy(id = id(it.id)!!, proj = id(it.proj)!!) }, tasks = db.tasks.map { it.copy(id = id(it.id)!!, proj = id(it.proj), sec = id(it.sec), parent = id(it.parent)) }, memos = db.memos.map { if (it.task.isEmpty()) it else it.copy(task = id(it.task)!!) }) }
    /** Copies of the same open entry. The first of each group, with the most in it, is the one to keep. */
    fun twice(l: List<Task>): List<List<Task>> { val kids = l.groupingBy { it.parent }.eachCount(); return l.filter { !it.done && !it.hist && !it.sample && it.parent == null }.groupBy(::same).values.filter { it.size > 1 }.map { g -> g.sortedWith(compareByDescending<Task> { (kids[it.id] ?: 0) * 10 + (if (it.note.isEmpty()) 0 else 3) + it.labels.size + (if (it.rep != null) 2 else 0) + (if (it.price > 0) 1 else 0) }.thenBy { it.at }) } }

    /** The name before the numbers and dates: "* 02. Allah-us-Samad 10,000 (15 din)" and "02. Allah-us-Samad, 10,000 baar" are one. */
    fun stem(s: String) = s.lowercase().replace(Regex("^[*\\s]*(?:\\d+[.)]\\s*)?"), "").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().split(" ").takeWhile { w -> w.none(Char::isDigit) }.take(3).joinToString(" ")
    /** Entries of different projects with the same name but other words. Only the user can say whether one is too much. */
    fun alike(l: List<Task>, names: Map<String, String>): List<List<Task>> { val same = twice(l).flatten().map { it.id }.toSet(); return l.filter { !it.done && !it.hist && !it.sample && it.parent == null && it.kind == "task" && it.id !in same && stem(it.t).length > 5 }.groupBy { stem(it.t) }.values.filter { g -> g.map { it.proj }.distinct().size > 1 }.map { g -> g.sortedWith(compareBy({ names[it.proj.orEmpty()].orEmpty().contains("index", true) }, { it.due ?: "9" })) } }

    /** What is only on the phone, as commands for a first connection. [there] holds the ids Todoist already has. */
    fun everything(db: Db, there: Set<String> = emptySet()): List<String> {
        val out = ArrayList<String>()
        db.projects.filter { !it.sample && it.id !in there }.forEach { out += cmd("project_add", JSONObject().put("name", it.name).put("color", it.color), it.id) }
        val live = db.projects.filter { !it.sample }.map { it.id }.toSet()
        db.sections.filter { it.proj in live && it.id !in there }.forEach { out += cmd("section_add", JSONObject().put("name", it.name).put("project_id", it.proj), it.id) }
        val open = db.tasks.filter { !it.sample && !it.done && !it.hist }; val ids = open.map { it.id }.toSet()
        (open.filter { it.parent == null } + open.filter { it.parent != null && it.parent in ids }).filter { it.id !in there }.forEach { out += addTask(it) }
        // Ticked here while the two were apart.
        db.tasks.filter { it.done && !it.hist && it.id in there }.forEach { out += cmd("item_close", JSONObject().put("id", it.id)) }
        return out
    }
}
