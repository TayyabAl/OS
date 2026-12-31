package com.tayyab.priora

import org.json.JSONArray
import org.json.JSONObject

/** A point routes start from or change at. [kind] is home, change or centre. */
data class Hub(val id: String, val name: String, val kind: String = "change", val city: String = "Rawalpindi")
/** One ride or walk. An empty [mode] has not been chosen yet, 0 stands for not known. */
data class Leg(val mode: String, val from: String, val to: String, val min: Int = 0, val km: Double = 0.0, val fare: Double = 0.0, val line: String = "")
/** Something along the way: an underpass, a tea place, a petrol pump. */
data class Pin(val id: String, val kind: String, val text: String, val stars: Int = 0)
/** A journey that was timed. */
data class Run(val at: Long, val min: Int)
data class Way(val id: String, val name: String, val legs: List<Leg>, val pins: List<Pin> = emptyList(), val runs: List<Run> = emptyList(), val note: String = "") { val from get() = legs.first().from; val to get() = legs.last().to }
data class Going(val way: String, val at: Long)
data class Stop(val id: String, val place: String, val what: String = "", val done: Boolean = false)
/** A shop or restaurant in an [area]. The user's change of a ready-made one has the same id. */
data class Venue(val id: String, val name: String, val kind: String, val area: String, val stars: Int = 0, val note: String = "", val fav: Boolean = false, val gone: Boolean = false)
data class Area(val id: String, val name: String, val sub: String, val kind: String, val city: String)
data class Cloth(val id: String, val name: String, val kind: String, val color: String = "", val use: List<String> = emptyList(), val photo: String = "", val price: Double = 0.0, val worn: List<String> = emptyList(), val wash: Boolean = false, val warm: Boolean = false)
data class Outfit(val id: String, val name: String, val items: List<String>, val use: String = "")
data class Person(val id: String, val name: String, val icon: String = "👤", val blood: String = "", val allergy: String = "", val cond: String = "", val sos: String = "", val born: String = "", val kid: Boolean = false)
/** [took] holds the times it was taken, as "2026-12-28 09:00" of the plan. [stock] is how many are left, -1 when not counted. */
data class Med(val id: String, val who: String, val name: String, val dose: String = "", val times: List<String> = emptyList(), val to: String = "", val stock: Int = -1, val each: Int = 1, val took: List<String> = emptyList(), val on: Boolean = true)
/** A visit to a doctor, or with an empty [doctor] a report on its own. */
data class Visit(val id: String, val who: String, val title: String, val doctor: String = "", val date: String = "", val said: String = "", val fee: Double = 0.0, val next: String = "", val files: List<String> = emptyList())
data class Vital(val id: String, val who: String, val kind: String, val at: Long, val a: Double, val b: Double = 0.0)

data class Extra(val hubs: List<Hub> = emptyList(), val ways: List<Way> = emptyList(), val going: Going? = null, val stops: List<Stop> = emptyList(), val venues: List<Venue> = emptyList(), val areas: List<Area> = emptyList(),
    val clothes: List<Cloth> = emptyList(), val outfits: List<Outfit> = emptyList(), /** What to wear on a day: the ids of the clothes. */ val wear: Map<String, List<String>> = emptyMap(),
    val people: List<Person> = emptyList(), val meds: List<Med> = emptyList(), val visits: List<Visit> = emptyList(), val vitals: List<Vital> = emptyList(), val medLock: Boolean = false, val medHide: Boolean = false,
    val items: List<Item> = emptyList(), /** The four parts on Home, and those that are hidden. */ val favs: List<String> = listOf("grocery", "notes", "ways", "namaz"), val hidden: List<String> = emptyList(), /** Parts that ask for the PIN. */ val locked: List<String> = emptyList(), /** When a backup was last saved. */ val saved: Long = 0,
    val namaz: Namaz = Namaz()) {
    val files get() = clothes.map { it.photo } + visits.flatMap { it.files } + items.flatMap { it.files } }

private fun obj(vararg p: Pair<String, Any?>) = JSONObject().apply { p.forEach { put(it.first, it.second) } }
private fun <T> arr(l: List<T>, f: (T) -> Any) = JSONArray(l.map(f))
fun Extra.json() = obj("hubs" to arr(hubs) { obj("id" to it.id, "name" to it.name, "kind" to it.kind, "city" to it.city) },
    "ways" to arr(ways) { w -> obj("id" to w.id, "name" to w.name, "note" to w.note, "legs" to arr(w.legs) { obj("mode" to it.mode, "from" to it.from, "to" to it.to, "min" to it.min, "km" to it.km, "fare" to it.fare, "line" to it.line) }, "pins" to arr(w.pins) { obj("id" to it.id, "kind" to it.kind, "text" to it.text, "stars" to it.stars) }, "runs" to arr(w.runs) { obj("at" to it.at, "min" to it.min) }) },
    "going" to going?.let { obj("way" to it.way, "at" to it.at) }, "stops" to arr(stops) { obj("id" to it.id, "place" to it.place, "what" to it.what, "done" to it.done) },
    "venues" to arr(venues) { obj("id" to it.id, "name" to it.name, "kind" to it.kind, "area" to it.area, "stars" to it.stars, "note" to it.note, "fav" to it.fav, "gone" to it.gone) }, "areas" to arr(areas) { obj("id" to it.id, "name" to it.name, "sub" to it.sub, "kind" to it.kind, "city" to it.city) },
    "clothes" to arr(clothes) { obj("id" to it.id, "name" to it.name, "kind" to it.kind, "color" to it.color, "use" to JSONArray(it.use), "photo" to it.photo, "price" to it.price, "worn" to JSONArray(it.worn), "wash" to it.wash, "warm" to it.warm) }, "outfits" to arr(outfits) { obj("id" to it.id, "name" to it.name, "items" to JSONArray(it.items), "use" to it.use) }, "wear" to JSONObject().apply { wear.forEach { (k, v) -> put(k, JSONArray(v)) } },
    "people" to arr(people) { obj("id" to it.id, "name" to it.name, "icon" to it.icon, "blood" to it.blood, "allergy" to it.allergy, "cond" to it.cond, "sos" to it.sos, "born" to it.born, "kid" to it.kid) }, "meds" to arr(meds) { obj("id" to it.id, "who" to it.who, "name" to it.name, "dose" to it.dose, "times" to JSONArray(it.times), "to" to it.to, "stock" to it.stock, "each" to it.each, "took" to JSONArray(it.took), "on" to it.on) },
    "visits" to arr(visits) { obj("id" to it.id, "who" to it.who, "title" to it.title, "doctor" to it.doctor, "date" to it.date, "said" to it.said, "fee" to it.fee, "next" to it.next, "files" to JSONArray(it.files)) }, "vitals" to arr(vitals) { obj("id" to it.id, "who" to it.who, "kind" to it.kind, "at" to it.at, "a" to it.a, "b" to it.b) }, "medLock" to medLock, "medHide" to medHide, "items" to arr(items) { i -> obj("id" to i.id, "kind" to i.kind, "v" to JSONObject(i.v), "files" to JSONArray(i.files), "at" to i.at, "log" to arr(i.log) { obj("day" to it.day, "n" to it.n, "t" to it.t) }) },
    "favs" to JSONArray(favs), "hidden" to JSONArray(hidden), "locked" to JSONArray(locked), "saved" to saved, "namaz" to obj("on" to namaz.on, "lat" to namaz.lat, "lng" to namaz.lng, "city" to namaz.city, "hanafi" to namaz.hanafi, "done" to JSONArray(namaz.done), "owed" to JSONObject(namaz.owed)))

private fun <T> JSONObject.all(k: String, f: (JSONObject) -> T): List<T> = optJSONArray(k).objects().map(f)
private fun JSONObject.l(k: String) = optJSONArray(k).strings()
fun extraOf(o: JSONObject?): Extra = if (o == null) Extra() else Extra(o.all("hubs") { Hub(it.getString("id"), it.optString("name"), it.optString("kind", "change"), it.optString("city")) },
    o.all("ways") { w -> Way(w.getString("id"), w.optString("name"), w.all("legs") { Leg(it.optString("mode"), it.optString("from"), it.optString("to"), it.optInt("min"), it.optDouble("km", 0.0), it.optDouble("fare", 0.0), it.optString("line")) }, w.all("pins") { Pin(it.optString("id"), it.optString("kind"), it.optString("text"), it.optInt("stars")) }, w.all("runs") { Run(it.optLong("at"), it.optInt("min")) }, w.optString("note")) }.filter { it.legs.isNotEmpty() },
    o.optJSONObject("going")?.let { Going(it.optString("way"), it.optLong("at")) }, o.all("stops") { Stop(it.getString("id"), it.optString("place"), it.optString("what"), it.optBoolean("done")) },
    o.all("venues") { Venue(it.getString("id"), it.optString("name"), it.optString("kind"), it.optString("area"), it.optInt("stars"), it.optString("note"), it.optBoolean("fav"), it.optBoolean("gone")) }, o.all("areas") { Area(it.getString("id"), it.optString("name"), it.optString("sub"), it.optString("kind"), it.optString("city")) },
    o.all("clothes") { Cloth(it.getString("id"), it.optString("name"), it.optString("kind"), it.optString("color"), it.l("use"), it.optString("photo"), it.optDouble("price", 0.0), it.l("worn"), it.optBoolean("wash"), it.optBoolean("warm")) }, o.all("outfits") { Outfit(it.getString("id"), it.optString("name"), it.l("items"), it.optString("use")) },
    o.optJSONObject("wear")?.let { w -> w.keys().asSequence().associateWith { w.optJSONArray(it).strings() } } ?: emptyMap(),
    o.all("people") { Person(it.getString("id"), it.optString("name"), it.optString("icon", "👤"), it.optString("blood"), it.optString("allergy"), it.optString("cond"), it.optString("sos"), it.optString("born"), it.optBoolean("kid")) }, o.all("meds") { Med(it.getString("id"), it.optString("who"), it.optString("name"), it.optString("dose"), it.l("times"), it.optString("to"), it.optInt("stock", -1), it.optInt("each", 1), it.l("took"), it.optBoolean("on", true)) },
    o.all("visits") { Visit(it.getString("id"), it.optString("who"), it.optString("title"), it.optString("doctor"), it.optString("date"), it.optString("said"), it.optDouble("fee", 0.0), it.optString("next"), it.l("files")) }, o.all("vitals") { Vital(it.getString("id"), it.optString("who"), it.optString("kind"), it.optLong("at"), it.optDouble("a", 0.0), it.optDouble("b", 0.0)) }, o.optBoolean("medLock"), o.optBoolean("medHide"),
    o.all("items") { i -> Item(i.getString("id"), i.optString("kind"), i.optJSONObject("v")?.let { v -> v.keys().asSequence().associateWith { v.optString(it) } } ?: emptyMap(), i.l("files"), i.all("log") { Entry(it.optString("day"), it.optDouble("n", 0.0), it.optString("t")) }, i.optLong("at")) },
    if (o.has("favs")) o.l("favs") else Extra().favs, o.l("hidden"), o.l("locked"), o.optLong("saved"),
    o.optJSONObject("namaz")?.let { Namaz(it.optBoolean("on"), it.optDouble("lat", 33.6), it.optDouble("lng", 73.06), it.optString("city", "Rawalpindi"), it.optBoolean("hanafi", true), it.l("done"), it.optJSONObject("owed").ints()) } ?: Namaz())

/** Change the parts that came with version 2.2. */
fun more(f: (Extra) -> Extra) = Store.edit { it.copy(more = f(it.more)) }
fun money(d: Double) = "Rs %,.0f".format(java.util.Locale.ENGLISH, d)
