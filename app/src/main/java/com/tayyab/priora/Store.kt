package com.tayyab.priora

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.os.Handler
import android.os.Looper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class App : Application() {
    override fun onCreate() { super.onCreate(); Guard.watch(this); Store.open(this) }
}

/** All the app's data. Every change goes through [edit], which saves, re-plans the reminders and syncs. */
object Store {
    lateinit var app: Context
    var db by mutableStateOf(Db()); private set
    var token by mutableStateOf<String?>(null); private set
    var syncing by mutableStateOf(false); private set
    var syncError by mutableStateOf<String?>(null)
    var toast by mutableStateOf<Toast?>(null)
    val connected get() = token != null

    class Toast(val text: String, val act: String = "Undo", val undo: (() -> Unit)? = null)

    private val disk = Executors.newSingleThreadExecutor()
    private val net = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val file by lazy { AtomicFile(File(app.filesDir, "priora.json")) }
    private val prefs by lazy { app.getSharedPreferences("priora", Context.MODE_PRIVATE) }

    fun open(c: Context) {
        app = c.applicationContext
        try { if (file.baseFile.exists()) { db = dbOf(JSONObject(file.readFully().decodeToString())); runCatching { Sync.tidyInbox(db) }.onSuccess { db = it } } } catch (e: Exception) {
            // Never overwrite a file that could not be read: keep it beside the new one.
            Log.e("Priora", "Saved tasks could not be read", e); runCatching { file.baseFile.copyTo(File(app.filesDir, "priora-unread.json"), true) }
        }
        if (!prefs.getBoolean("v343", false)) { db = db.copy(more = Twins.tidy(db.more)); prefs.edit().putBoolean("v343", true).apply() }
        Lock.open(); token = runCatching { prefs.getString("token", null)?.let(::unlock) }.getOrNull()
        db.memos.filter { it.trash > 0 && it.trash < System.currentTimeMillis() - 30 * 86_400_000L }.let { old -> if (old.isNotEmpty()) edit { d -> d.copy(memos = d.memos - old.toSet()) } }
        // None of these may keep the app from opening.
        listOf({ daily() }, { disk.execute { runCatching { Att.tidy() } } }, { Alarms.channel(app) }, { Alarms.plan() }, { if (connected) background(true) }).forEach { x -> runCatching { x() }.onFailure { Log.w("Priora", "At the start", it) } }
    }

    /** One copy a day is kept on the phone, the last seven of them, in case something is deleted by mistake. */
    private val copies by lazy { File(app.filesDir, "copies").apply { mkdirs() } }
    private fun daily() { val d = db; if (d.tasks.isNotEmpty() || d.memos.isNotEmpty()) disk.execute { runCatching {
        val f = File(copies, "${LocalDate.now()}.json"); if (!f.exists()) f.writeText(d.json(true).toString()); copies.listFiles()!!.sortedByDescending { it.name }.drop(7).forEach { it.delete() } } } }
    /** One file with the data and every photo, recording and book. */
    fun pack(o: java.io.OutputStream) { java.util.zip.ZipOutputStream(o.buffered()).use { z -> z.putNextEntry(java.util.zip.ZipEntry("data.json")); z.write(db.json(true).toString(1).toByteArray()); z.closeEntry(); z.setLevel(1); Att.all().forEach { f -> z.putNextEntry(java.util.zip.ZipEntry("files/${f.name}")); f.inputStream().use { it.copyTo(z) }; z.closeEntry() } } }
    /** Reads a backup of either kind: the full one, or the single data file of earlier versions. */
    fun unpack(i: java.io.InputStream): Boolean { val b = i.buffered(); b.mark(4); val zip = b.read() == 'P'.code && b.read() == 'K'.code; b.reset(); if (!zip) return restore(b.readBytes().decodeToString()); var data = ""
        java.util.zip.ZipInputStream(b).use { z -> while (true) { val e = z.nextEntry ?: break; if (e.name == "data.json") data = z.readBytes().decodeToString() else { val n = e.name.removePrefix("files/"); if (e.name.startsWith("files/") && Regex("[A-Za-z0-9-]{8,60}\\.[a-z0-9]{1,8}").matches(n)) Att.file(n).let { f -> if (!f.exists()) f.outputStream().use { z.copyTo(it) } } } } }
        return data.isNotEmpty() && restore(data) }
    fun copies(): List<LocalDate> = copies.listFiles().orEmpty().mapNotNull { runCatching { LocalDate.parse(it.nameWithoutExtension) }.getOrNull() }.sortedDescending()
    fun copy(d: LocalDate) = runCatching { restore(File(copies, "$d.json").readText()) }.getOrDefault(false)

    fun id() = UUID.randomUUID().toString()
    private fun save(d: Db) = disk.execute {
        var o: java.io.FileOutputStream? = null
        try { o = file.startWrite(); o.write(d.json().toString().toByteArray()); file.finishWrite(o) } catch (e: Exception) {
            o?.let { file.failWrite(it) }; Log.e("Priora", "Could not save", e)
            main.post { toast = Toast("Could not save. Free some space on the phone, then try again") }
        }
    }

    @Synchronized fun edit(commands: List<String> = emptyList(), f: (Db) -> Db) {
        val d = f(db); db = if (connected && commands.isNotEmpty()) d.copy(queue = d.queue + commands) else d
        save(db); Alarms.plan()
        if (connected && commands.isNotEmpty()) syncSoon()
    }

    // ---- tasks ----
    fun task(id: String?) = db.tasks.firstOrNull { it.id == id }
    fun project(id: String?) = db.projects.firstOrNull { it.id == id }
    fun steps(id: String) = db.tasks.filter { it.parent == id && !it.hist }.sortedBy { it.order }

    fun add(t: Task) = edit(listOf(Sync.addTask(t))) { it.copy(tasks = it.tasks + t) }

    fun change(id: String, f: (Task) -> Task) {
        val a = task(id) ?: return; val b = f(a); if (a == b) return
        // Subtasks follow their task to another project.
        edit(Sync.changes(a, b, db.inbox)) { d -> d.copy(tasks = d.tasks.map { if (it.id == id) b else if (it.parent == id) it.copy(proj = b.proj, sec = b.sec) else it }) }
    }

    fun complete(id: String) {
        val t = task(id) ?: return; val now = System.currentTimeMillis(); val before = db.tasks.filter { it.id == id || it.parent == id }
        val close = Sync.cmd("item_close", JSONObject().put("id", id))
        val due = t.date
        if (t.rep != null && due != null && !Parse.last(t.rep, due, LocalDate.now())) {
            val now0 = LocalDate.now(); val next = Parse.after(t.rep, due, now0)
            if (next == null && !connected) { toast = Toast("This repeat is one only Todoist can work out. Connect it first"); return }
            val h = t.copy(id = "h-" + id(), done = true, doneAt = now, hist = true, rep = null, parent = null)
            // Todoist itself would go on with tomorrow, so it is told that today's is still open.
            val keep = if (due < now0 && next == now0) listOf(Sync.cmd("item_update", JSONObject().put("id", id).put("due", Sync.dueJson(t.copy(due = next.toString()))))) else emptyList()
            edit(listOf(close) + keep) { d -> d.copy(tasks = d.tasks.map {
                if (it.id == id) it.copy(due = (next ?: due).toString(), day = null) else if (it.parent == id) it.copy(done = false) else it } + h) }
            toast = Toast(if (next != null) "Done. Next on ${dayName(next)}" else "Done") {
                edit(listOf(Sync.cmd("item_update", JSONObject().put("id", id).put("due", Sync.dueJson(t))))) { d ->
                    d.copy(tasks = d.tasks.filter { it.id != h.id }.map { x -> before.firstOrNull { it.id == x.id } ?: x }) }
            }
        } else {
            edit(listOf(close)) { d -> d.copy(tasks = d.tasks.map { if ((it.id == id || it.parent == id) && !it.done) it.copy(done = true, doneAt = now) else it }) }
            toast = Toast("Done") { reopen(id, before.filter { !it.done }.map { it.id }.toSet()) }
        }
    }

    fun reopen(id: String, also: Set<String> = setOf(id)) = edit(also.map { Sync.cmd("item_uncomplete", JSONObject().put("id", it)) }) { d ->
        d.copy(tasks = d.tasks.map { if (it.id in also) it.copy(done = false, doneAt = 0) else it }) }

    fun delete(id: String) {
        val gone = db.tasks.filter { it.id == id || it.parent == id }; if (gone.isEmpty()) return
        edit(if (gone[0].hist) emptyList() else listOf(Sync.cmd("item_delete", JSONObject().put("id", id)))) { d -> d.copy(tasks = d.tasks.filter { t -> gone.none { it.id == t.id } }) }
        toast = Toast("Task deleted") {
            // It may already be gone from Todoist, so it comes back as a new one.
            val ids = gone.associate { it.id to id() }
            val back = gone.map { it.copy(id = ids.getValue(it.id), parent = it.parent?.let { p -> ids[p] ?: p }) }.sortedBy { it.parent != null }
            edit(back.filter { !it.done }.map(Sync::addTask)) { d -> d.copy(tasks = d.tasks + back) }
        }
    }

    // ---- projects ----
    fun addProject(name: String, color: String): String {
        val p = Project(id(), name, color, (db.projects.maxOfOrNull { it.order } ?: 0) + 1)
        edit(listOf(Sync.cmd("project_add", JSONObject().put("name", name).put("color", color), p.id))) { it.copy(projects = it.projects + p) }
        return p.id
    }
    fun changeProject(id: String, f: (Project) -> Project) {
        val a = project(id) ?: return; val b = f(a)
        edit(if (a.name == b.name && a.color == b.color) emptyList() else listOf(Sync.cmd("project_update", JSONObject().put("id", id).put("name", b.name).put("color", b.color)))) { d ->
            d.copy(projects = d.projects.map { if (it.id == id) b else it }) }
    }
    fun deleteProject(id: String) = edit(listOf(Sync.cmd("project_delete", JSONObject().put("id", id)))) { d ->
        d.copy(projects = d.projects.filter { it.id != id }, sections = d.sections.filter { it.proj != id }, tasks = d.tasks.filter { it.proj != id }) }
    /** A fresh copy with the same sections and tasks, for work that comes back. */
    fun copyProject(from: String): String {
        val p = project(from) ?: return from; val to = addProject("${p.name} copy", p.color); val secs = db.sections.filter { it.proj == from }.associate { it.id to it.copy(id = id(), proj = to) }
        val old = db.tasks.filter { it.proj == from && !it.hist }.sortedBy { it.parent != null }; val ids = old.associate { it.id to id() }
        val new = old.map { it.copy(id = ids.getValue(it.id), proj = to, sec = secs[it.sec]?.id, parent = it.parent?.let { x -> ids[x] }, done = false, doneAt = 0, day = null, at = System.currentTimeMillis(), sample = false) }
        edit(secs.values.map { Sync.cmd("section_add", JSONObject().put("name", it.name).put("project_id", to), it.id) } + new.map(Sync::addTask)) { d ->
            d.copy(projects = d.projects.map { if (it.id == to) it.copy(board = p.board, sort = p.sort) else it }, sections = d.sections + secs.values, tasks = d.tasks + new) }
        return to
    }
    fun addSection(proj: String, name: String) {
        val s = Section(id(), name, proj, (db.sections.maxOfOrNull { it.order } ?: 0) + 1)
        edit(listOf(Sync.cmd("section_add", JSONObject().put("name", name).put("project_id", proj), s.id))) { it.copy(sections = it.sections + s) }
    }

    /** Takes the copies away and keeps the first of every group. */
    fun tidyTwice(g: List<List<Task>>) { val gone = g.flatMap { it.drop(1) }; if (gone.isEmpty()) return; val ids = gone.map { it.id }.toSet(); val kids = db.tasks.filter { it.parent in ids }; val to = g.flatMap { x -> x.drop(1).map { it.id to x.first().id } }.toMap(); val old = gone
        // Subtasks of a copy move to the one that stays.
        edit(kids.map { Sync.cmd("item_move", JSONObject().put("id", it.id).put("parent_id", to.getValue(it.parent!!))) } + gone.map { Sync.cmd("item_delete", JSONObject().put("id", it.id)) }) { d -> d.copy(tasks = d.tasks.filter { it.id !in ids }.map { if (it.parent in ids) it.copy(parent = to[it.parent]) else it }) }
        toast = Toast("${plural(old.size, "copy").replace("copys", "copies")} removed") { val back = old.map { it.copy(id = id()) }; edit(back.map(Sync::addTask)) { d -> d.copy(tasks = d.tasks + back) } } }

    fun clearSamples() = edit { d ->
        val sp = d.projects.filter { it.sample }.map { it.id }.toSet()
        // A real task that was put in a sample project moves to the Inbox.
        d.copy(projects = d.projects.filter { !it.sample }, sections = d.sections.filter { it.proj !in sp },
            tasks = d.tasks.filter { !it.sample }.map { if (it.proj in sp) it.copy(proj = null, sec = null) else it }) }

    // ---- backup ----
    fun restore(text: String): Boolean {
        val b = runCatching { JSONObject(text).takeIf { it.has("priora") }?.let(::dbOf) }.getOrNull() ?: return false
        val have = db.tasks.map { it.id }.toSet(); val hp = db.projects.map { it.id }.toSet(); val hs = db.sections.map { it.id }.toSet()
        val say = db.tasks.filter { !it.done }.map(Sync::same).toSet(); val part = Db(b.tasks.filter { it.id !in have && (it.done || it.hist || it.parent != null || Sync.same(it) !in say) }, b.projects.filter { it.id !in hp }, b.sections.filter { it.id !in hs })
        edit(Sync.everything(part)) { d -> d.copy(tasks = d.tasks + part.tasks, projects = d.projects + part.projects, sections = d.sections + part.sections).join(b).let { it.copy(more = Twins.tidy(it.more)) } }
        return true
    }

    // ---- Todoist ----
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey("priora", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("priora", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    private fun lock(s: String): String { val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, key())
        return Base64.encodeToString(c.iv + c.doFinal(s.toByteArray()), Base64.NO_WRAP) }
    private fun unlock(s: String): String { val b = Base64.decode(s, Base64.NO_WRAP); val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b, 0, 12)); return c.doFinal(b, 12, b.size - 12).decodeToString() }

    /** Try [t]; only keep it when Todoist accepts it. Runs [done] with an error, or null when connected. */
    fun connect(t: String, done: (String?) -> Unit) {
        syncing = true; syncError = null
        net.execute {
            val err = try {
                val first = Sync.call(t, "*", emptyList())
                prefs.edit().putString("token", lock(t)).commit()
                synchronized(this) {
                    clearSamples()
                    val mine = Sync.meet(db, first); val there = listOf("items", "projects", "sections").flatMap { k -> first.optJSONArray(k).objects().filter { !it.optBoolean("is_deleted") && !it.optBoolean("checked") }.map { it.getString("id") } }.toSet(); val push = Sync.everything(mine, there)
                    db = Sync.apply(mine.copy(queue = push, syncToken = "*"), first, emptyList()).db
                    save(db)
                }
                main.post { token = t; Alarms.plan(); background(true); sync() }; null
            } catch (e: Sync.Refused) { if (e.code == 401 || e.code == 403) "Todoist did not accept this token. Copy it again" else e.message }
            catch (e: Exception) { Log.w("Priora", "connect: ${e.javaClass.simpleName}"); "Could not reach Todoist. Check the internet" }
            main.post { syncing = false; done(err) }
        }
    }

    fun disconnect() { prefs.edit().remove("token").apply(); token = null; syncError = null; background(false)
        edit { it.copy(queue = emptyList(), syncToken = "*", inbox = null, lastSync = 0) } }

    private val soon = Runnable { sync() }
    private fun syncSoon() { main.removeCallbacks(soon); main.postDelayed(soon, 1200) }
    fun sync() { if (connected) net.execute { syncNow() } }

    fun online() = (app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).activeNetwork != null

    /** One full round: send what is waiting, take what is new. False when it should be tried again later. */
    fun syncNow(): Boolean {
        val t = token ?: return true
        if (!online()) return false
        main.post { syncing = true }
        var err: String? = null; var ok = true
        try {
            do {
                val sent = db.queue.take(Sync.BATCH)
                val r = Sync.call(t, db.syncToken, sent)
                synchronized(this) {
                    if (token == null) return true
                    val a = Sync.apply(db, r, sent); db = a.db; save(db)
                    a.problems.firstOrNull()?.let { err = "Todoist refused a change: $it" }
                }
            } while (db.queue.isNotEmpty())
            main.post { Alarms.plan() }
        } catch (e: Sync.Refused) {
            ok = false; err = if (e.code == 401 || e.code == 403) "Todoist signed this phone out. Connect again" else "Todoist is busy (${e.code}). Your changes are safe here"
        } catch (e: Exception) { ok = false; Log.w("Priora", "sync: ${e.javaClass.simpleName}"); err = "No connection to Todoist. Your changes are safe here" }
        finally { val x = err; main.post { syncing = false; syncError = x } }
        return ok
    }

    private fun background(on: Boolean) {
        val w = WorkManager.getInstance(app)
        if (!on) { w.cancelUniqueWork("sync"); return }
        w.enqueueUniquePeriodicWork("sync", ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
    }
}

class SyncWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result = if (Store.syncNow()) Result.success() else Result.retry()
}
