package com.tayyab.priora

import java.time.LocalDate
import java.time.LocalTime

/** Every card as facts, so that one question looks in all of them. What lies behind a PIN is left out. */
object AskAll {
    class Now(val title: String, val text: String, val go: String)
    private fun label(s: String) = s.substringBefore(',').substringBefore('?').substringBefore(" (").trim()
    private fun day(s: String) = runCatching { fmt(LocalDate.parse(s), "EEEE d MMMM yyyy") }.getOrDefault(s)
    private fun clock(s: String) = runCatching { clockText(LocalTime.parse(s)) }.getOrDefault(s)
    private fun home(i: Item) = when (i.kind) { "lease", "fix", "home", "society", "rate", "client", "listing", "deal", "block", "agent" -> "house"; "doctor" -> "medical"; "dealer", "product", "goals", "meet" -> "sales"; "doc" -> "docs"; "loan" -> "loans"; else -> Kinds2[i.kind]?.go ?: "" }
    /** A record in words: each answer behind its question. */
    fun words(i: Item, who: Map<String, String>): String { val k = Kinds2[i.kind] ?: return ""; return (listOf(i.s("code")) + k.f.map { f -> val v = i.s(f.k); if (v.isEmpty()) "" else label(f.label) + ": " + when (f.type) { Is.DATE -> day(v); Is.TIME -> clock(v); Is.MONEY -> money(i.n(f.k)); Is.PICK, Is.MANY -> i.l(f.k).joinToString(", "); Is.WHO -> who[v].orEmpty(); Is.YES -> "yes"; Is.STARS -> "$v stars"; else -> v } }).filter { it.isNotEmpty() }.joinToString("\n") }
    fun cards(db: Db, lockOn: Boolean): List<Know.Fact> { val m = db.more; val o = ArrayList<Know.Fact>(); fun shut(p: String) = lockOn && p.isNotEmpty() && p != "docs" && Cards.locked(p, m)
        val med = !(lockOn && m.medLock); val who = m.people.associate { it.id to it.name }; val seen = setOf("know", "index", "clip", "video", "product")
        fun add(icon: String, title: String, text: List<String?>, from: String, go: String, id: String = "") { if (title.isNotBlank()) o += Know.Fact(icon, title, text.filterNotNull().filter { it.isNotBlank() }.joinToString("\n"), from, from, go, id) }
        val pr = db.projects.associate { it.id to it.name }
        db.tasks.filter { !it.hist && !it.done && it.kind != "grocery" }.forEach { t -> add("list-checks", t.t, listOf(t.due?.let { "When: " + day(it) + (t.time?.let { x -> ", " + clock(x) } ?: "") }, t.place.ifEmpty { null }?.let { "Place: $it" }, t.note, pr[t.proj]?.let { "Project: $it" }), "Tasks", "task", t.id) }
        if (!shut("notes")) db.memos.filter { !it.lock && it.trash == 0L && it.day.isNotEmpty() }.forEach { n -> add("notebook-pen", n.title.ifBlank { "Diary, " + day(n.day) }, listOf(day(n.day), Rich.plain(n.body)), "Diary", "note", n.id) }
        db.habits.forEach { h -> add("flame", h.name, listOf(h.time.ifEmpty { null }?.let { "Time: " + clock(it) }, h.slots.ifEmpty { null }?.joinToString(", ") { clock(it) }, if (h.target > 1) "${h.target} times a day" else null), "Habits", "habits") }
        if (db.shop.any { !it.done }) add("basket", "Groceries to buy", listOf(db.shop.filter { !it.done }.joinToString(", ") { it.t }), "Groceries", "grocery")
        m.items.filter { it.kind !in seen }.forEach { i -> val k = Kinds2[i.kind]; if (k != null && !k.secret && !shut(home(i))) { val part = partOf(Twins.up(home(i)))?.name ?: k.name; add(k.icon, Items.title(i), listOf(words(i, who)), part, k.go, if (k.go == "member") i.s("who") else i.s("ref").ifEmpty { i.id }) } }
        if (med) { m.meds.forEach { x -> add("pill", x.name, listOf("Medicine" + who[x.who]?.let { " for $it" }.orEmpty(), if (x.times.isEmpty()) "When needed" else "Time: " + x.times.joinToString(", ") { clock(it) }, x.dose.ifEmpty { null }?.let { "Dose: $it" }, x.to.ifEmpty { null }?.let { "Until: " + day(it) }, if (x.stock >= 0) "Left: ${x.stock}" else null), "Medication", "meds") }
            m.visits.forEach { x -> add("stethoscope", x.title, listOf(x.doctor.ifEmpty { null }?.let { "Doctor: $it" }, "Date: " + day(x.date), who[x.who], x.said, x.next.ifEmpty { null }?.let { "Next visit: " + day(it) }, if (x.fee > 0) "Fee: ${money(x.fee)}" else null), "Medical", "medical") }
            m.vitals.groupBy { it.who to it.kind }.forEach { (k, l) -> val v = l.maxByOrNull { it.at }!!; add("heart-pulse", k.second, listOf(who[k.first], "Last: " + Health.show(v) + ", " + day(dayOf(v.at).toString())), "Medical", "medical") }
            m.people.forEach { p -> add("users", p.name, listOf(p.born.ifEmpty { null }?.let { "Born: " + day(it) }, p.blood.ifEmpty { null }?.let { "Blood group: $it" }, p.allergy.ifEmpty { null }?.let { "Allergy: $it" }, p.sos.ifEmpty { null }?.let { "Emergency call: $it" }), "Family", "member", p.id) } }
        m.clothes.forEach { x -> add("shirt", x.name, listOf(x.kind, x.color, x.use.joinToString(", "), if (x.wash) "Needs a wash" else null), "Wardrobe", "wardrobe") }
        m.ways.forEach { w -> add("route", "${w.from} to ${w.to}", listOf(w.name, w.note), "Waypoint", "way", w.id) }
        Markaz.all(m).forEach { v -> add("store", v.name, listOf(Markaz.areas(m).firstOrNull { it.id == v.area }?.name, v.kind, v.note, if (v.stars > 0) "${v.stars} stars" else null), "Markaz", "area", v.area) }
        Buses.all(m).forEach { b -> add("bus", b.title, listOf(b.name, "Bus stops: " + b.stops.joinToString(", ")), "Waypoint", "line", b.code) }
        db.trips.forEach { t -> add("plane", t.name, listOf("Trip from " + day(t.from) + " to " + day(t.to), t.plan.joinToString(", ") { it.text }, t.book.ifEmpty { null }?.joinToString(", ") { it.text }?.let { "Booked: $it" }), "Trips", "trip", t.id) }
        db.bigs.forEach { b -> add("calendar-heart", b.title, listOf("Date: " + day(b.date)), "Life", "dates") }; db.since.filter { !it.secret }.forEach { s -> add("history", s.title, listOf(s.log.maxOrNull()?.let { "Last time: " + day(dayOf(it).toString()) }), "Life", "sinceone", s.id) }
        db.recs.forEach { r -> add("mic", r.title, listOf(r.script), "Studio", "rec", r.id) }; db.meals.filter { it.day == LocalDate.now().toString() }.ifEmpty { null }?.let { l -> add("utensils", "Calories today", listOf("${l.sumOf { it.kcal }} of what you ate: " + l.joinToString(", ") { it.name }), "Calories", "food") }
        Calc.Forms.forEach { add(it.icon, it.name, listOf(it.group), "Calculator", "calcone", it.id) }
        return o.filter { Cards.free(it.go, m, lockOn) } }
    /** A question about today is counted, not searched. */
    fun now(db: Db, q: String, lockOn: Boolean, d: LocalDate = LocalDate.now()): Now? { val w = q.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }.toSet(); val m = db.more; fun any(vararg s: String) = s.any { it in w }
        val today = any("aaj", "aj", "today"); val kal = any("kal", "tomorrow"); val x = if (kal) d.plusDays(1) else d; val say = if (kal) "tomorrow" else "today"
        if (any("dawai", "dawa", "medicine", "medicines", "medication", "tablet") && !(lockOn && m.medLock)) { val l = Health.doses(m.meds, x); return if (m.meds.isEmpty()) null else Now(if (l.isEmpty()) "No medicine $say" else "Medicines $say", l.joinToString("\n") { (t, k) -> clock(t) + "  " + k.name + if (Health.key(x, t) in k.took) ", taken" else "" }, "meds") }
        if (any("grocery", "groceries", "sauda", "soda", "kharidna", "khareedna", "buy") && Cards.free("grocery", m, lockOn)) { val l = db.shop.filter { !it.done }; return if (l.isEmpty()) null else Now("${plural(l.size, "thing")} to buy", l.take(15).joinToString(", ") { it.t }, "grocery") }
        if (any("bill", "bills") && Cards.free("bills", m, lockOn)) { val l = m.items.filter { it.kind == "bill" && !it.on("paid") }; return if (l.isEmpty()) null else Now("${plural(l.size, "bill")} not paid", l.joinToString("\n") { Items.title(it) + if (it.n("sum") > 0) ", " + money(it.n("sum")) else "" }, "bills") }
        if ((today || kal) && w.size <= 7 && (any("kaam", "kam", "karna", "task", "tasks", "do", "plan", "kya", "kia", "meeting") || w.size == 1)) { val l = db.tasks.filter { !it.hist && !it.done && it.kind != "grocery" && (it.due == x.toString() || !kal && it.day == x.toString()) }.sortedBy { it.time ?: "99" }; return Now(if (l.isEmpty()) "Nothing planned $say" else "${plural(l.size, "task")} $say", l.take(12).joinToString("\n") { (it.time?.let { t -> clock(t) + "  " } ?: "") + it.t }, if (kal) "calendar" else "home") }
        return null }
}
