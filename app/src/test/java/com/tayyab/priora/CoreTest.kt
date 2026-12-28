package com.tayyab.priora

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class CoreTest {
    private val sun = LocalDate.of(2026, 12, 27) // a Sunday
    private fun p(s: String) = Parse.line(s, sun, LocalTime.of(14, 0), listOf("Work", "House move"))

    @Test fun english() {
        val a = p("Call Ali tomorrow 5pm p1 #Work @phone")
        assertEquals("Call Ali", a.title); assertEquals(sun.plusDays(1), a.due); assertEquals(LocalTime.of(17, 0), a.time)
        assertEquals(1, a.p); assertEquals("Work", a.project); assertEquals(listOf("phone"), a.labels)
        assertEquals("House move", p("Boxes #house move friday").project)
        assertEquals(LocalDate.of(2027, 1, 1), p("Boxes friday").due)
        assertEquals(LocalDate.of(2027, 1, 5), p("Pay rent 5 jan").due); assertEquals(LocalDate.of(2027, 1, 5), p("Pay rent Jan 5").due)
        assertEquals(LocalTime.of(9, 30), p("Standup 9:30 am").time); assertEquals(sun.plusDays(1), p("Standup 9:30 am").due); assertEquals(sun, p("Standup 21:15").due)
        assertEquals(sun.plusDays(3), p("Report in 3 days").due)
    }
    @Test fun romanUrdu() {
        val a = p("Ali ko call kal 5 baje p2"); assertEquals("Ali ko call", a.title); assertEquals(sun.plusDays(1), a.due); assertEquals(LocalTime.of(17, 0), a.time); assertEquals(2, a.p)
        assertEquals(LocalTime.of(9, 0), p("Meeting subah 9 baje").time); assertEquals(LocalTime.of(21, 0), p("Dawai raat 9 baje").time)
        assertEquals(sun.plusDays(2), p("Bill parso").due); assertEquals("every day", p("Walk har roz").rep)
    }
    @Test fun wordsThatAreNotDates() {
        for (s in listOf("May need new tyres", "Sun cream", "Second draft", "Read chapter 5", "Kalimat list", "Order 12 chairs", "p5 pencils", "Sat in traffic"))
            p(s).let { assertEquals(s, it.title); assertNull(s, it.due) }
    }
    @Test fun repeats() {
        assertEquals("every monday, thursday", p("Gym every mon and thu 7am").rep); assertEquals(sun.plusDays(1), p("Gym every mon and thu 7am").due)
        assertEquals("every 2 weeks", p("Water plants every 2 weeks").rep); assertEquals(sun, p("Water plants every 2 weeks").due)
        fun n(r: String, d: String, today: LocalDate = LocalDate.parse(d)) = Parse.next(r, LocalDate.parse(d), today).toString()
        assertEquals("2027-02-28", n("every month", "2027-01-31")); assertEquals("2027-01-04", n("every weekday", "2027-01-01"))
        assertEquals("2026-12-28", n("every day at 17:00", "2026-12-20", sun)); assertEquals("2027-01-15", n("every 15th", "2026-12-15", sun))
        assertNull(Parse.next("every 3rd friday", sun, sun)); assertTrue(Parse.knows("every monday, thursday"))
        val m = Parse.dates(Task("a", "x", due = "2027-01-31", rep = "every month"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 4, 30))
        assertEquals("[2027-01-31, 2027-02-28, 2027-03-31, 2027-04-30]", m.toString())
    }
    @Test fun savedAndReadBack() {
        val d = Db(listOf(Task("1", "A \"quoted\" اردو", "n", 1, "p", "s", null, listOf("x"), "2027-01-01", "09:00", "every day", 45, null, "2026-12-27", true, 5, 6, 7)), listOf(Project("p", "Work", "red", 1, true)), listOf(Section("s", "S", "p", 2)), "T", 7, true, theme = "Ocean", mode = "Dark", filters = listOf(Filter("F", "q", 1, "Done", "p")), queue = listOf("{}"), cartAt = 9, aisles = mapOf("a" to "Snacks"), counters = listOf(Counter("c", "Reps", 5, 33, 2, 1, "red", mapOf("2026-12-27" to 71))), focus = FocusState("Break", 5, 6, 2, "t", 50, 10, 20, 3), focused = mapOf("2026-12-27" to 50), insist = true, evening = false, cals = listOf("3"), voice = "ur-PK", habits = listOf(Habit("h", "Walk", "red", listOf(1, 3), 2, "07:00", "c", mapOf("2026-12-27" to 1), 5)), memos = listOf(Memo("m", "T", "**b**", 6, true, "red", "2026-12-27", 4, "bk", "pa", "📓", "Maple", listOf("t"), listOf("f|n"), true, 8, true, "tk")), reads = listOf(Read("r", "Book", "Me", "f|n", "pdf", "c", 3, 9, 1, 2, true, listOf(Mark(3, "x", true, 5)), "n")), readDays = mapOf("2026-12-27" to 12), readGoal = 20, readSize = 21, paper = "Sepia", serif = false, recs = listOf(Rec("q", "Intro", "Hi", "f|n", "audio", 71, 5, "https://x", true)), contact = Contact("a", "b", "c", "d"), pace = 4, since = listOf(Since("s", "Went", "x", "red", listOf(9L, 5L), 7, true)), bigs = listOf(Big("b", "Ali", "1999-02-03", "birthday", "10:00", "y", listOf(1))), meals = listOf(Meal("2026-12-27", "Roti", 120, "Lunch", "m")), kcal = 2200, trips = listOf(Trip("t", "Hunza", "2026-12-28", "2026-12-30", 5.0, listOf(Bit("a", true, 1, "09:00", 2.0, "q")))), flows = listOf(Flow("2026-12-01", "2026-12-05")), baby = "2027-05-01", lines = listOf("I am"), loved = listOf("I do"), lineAt = "", lineHome = false, more = Extra(listOf(Hub("h", "Rehmanabad", "home", "Rawalpindi")), listOf(Way("w", "By metro", listOf(Leg("Metro", "a", "b", 5, 1.5, 30.0)), listOf(Pin("p", "Tea", "Dhaba", 4)), listOf(Run(9, 40)), "n")), Going("w", 7), listOf(Stop("s", "G-9", "cheque", true)), listOf(Venue("v", "Khaadi", "Clothes", "f7", 5, "n", true, true)), listOf(Area("a", "X", "y", "Mall", "Islamabad")), listOf(Cloth("c", "Shirt", "Shirt", "blue", listOf("Office"), "f|n", 9.0, listOf("2026-12-01"), true, true)), listOf(Outfit("o", "Set", listOf("c"), "Office")), mapOf("2026-12-02" to listOf("c")), listOf(Person("p", "A", "👨", "B+", "dust", "c", "1", "2020-01-02", true)), listOf(Med("m", "p", "Med", "1", listOf("09:00"), "2027-01-01", 5, 2, listOf("2026-12-01 09:00"), false)), listOf(Visit("i", "p", "t", "d", "2026-12-03", "s", 5.0, "2027-01-02", listOf("f|n"))), listOf(Vital("q", "p", "Sugar", 3, 99.5, 1.0)), true, true, listOf(Item("i", "loan", mapOf("name" to "Ali", "sum" to "500"), listOf("f|n"), listOf(Entry("2026-12-01", 5.0, "t")), 7)), listOf("notes"), listOf("food"), listOf("house"), 9, Namaz(true, 31.5, 74.3, "Lahore", false, listOf("2026-12-28 Fajr"), mapOf("Asr" to 3))), books = listOf(Book("bk", "Work", "💼", "red")), rows = true, shopMax = 5000.5, photo = "p.jpg", photoPale = true, photoAc = 7)
        assertEquals(d, dbOf(JSONObject(d.json().toString())))
    }
    @Test fun events() {
        val e = Task("a", "Visit", "Bring keys", kind = "event", place = "Blue Area", labels = listOf("work"), due = "2026-12-20", time = "11:00", rep = "every monday")
        val a = JSONObject(Sync.addTask(e)).getJSONObject("args"); assertEquals("[\"work\",\"event\"]", a.getJSONArray("labels").toString()); assertEquals("Bring keys\nPlace: Blue Area", a.getString("description"))
        val b = Sync.task(a.put("id", "a").put("project_id", "IN"), null, "IN"); assertEquals("event", b.kind); assertEquals("Blue Area", b.place); assertEquals("Bring keys", b.note); assertEquals(listOf("work"), b.labels)
        assertEquals(sun.plusDays(1), e.on(sun)); assertFalse(e.late(sun)); assertTrue(e.copy(rep = null).over(sun)); assertTrue(e.copy(kind = "task", rep = null).late(sun))
        assertEquals(e, taskOf(JSONObject(e.json().toString())))
    }
    @Test fun everyIconExists() {
        val src = java.io.File("src/main/java/com/tayyab/priora").listFiles()!!.filter { it.name != "Icons.kt" }.joinToString("\n") { it.readText() }
        val used = Regex("\"([a-z]+(?:-[a-z0-9]+)+)\"").findAll(src).map { it.groupValues[1] }.filter { !it.startsWith("s-") && it !in listOf("priora-unread", "widget-next", "full-path", "cover-image", "windows-1252", "widget-here", "open-here", "no-op") }.toSet() +
            Regex("(?<![A-Za-z])(?:Ico|IcoBtn|line|Menu)\\(\"([a-z0-9-]+)\"").findAll(src).map { it.groupValues[1] }
        assertEquals(emptySet<String>(), used - Ic.names)
    }
    @Test fun groceries() {
        fun s(x: String) = Shop.split(x)
        assertEquals("Aloo" to "2 kg", s("2 kg aloo")); assertEquals("Doodh" to "2", s("doodh 2")); assertEquals("Eggs" to "1 dozen", s("1 dozen eggs")); assertEquals("Olive oil" to "", s("olive oil")); assertEquals("Milk" to "500ml", s("500ml milk")); assertEquals("Eggs" to "12", s("eggs x12"))
        assertEquals("Doughnuts" to "", s("doughnuts")); assertEquals("Lemons" to "3", s("3 lemons")); assertEquals("7up" to "", s("7up")); assertEquals("Bread" to "2", s("2x bread")); assertEquals("Tea" to "1 box", s("1 box tea")); assertEquals("Dove soap" to "", s("dove soap"))
        assertEquals(listOf("Aloo", "Doodh", "Anday", "Rice"), Shop.many("2 kg aloo, doodh aur anday\n- rice").map { it.first })
        for ((n, a) in listOf("aloo" to "Fruit and vegetables", "Doodh" to "Dairy and eggs", "Boneless chicken" to "Meat and fish", "ice cream" to "Frozen", "basmati rice" to "Rice, flour and pulses", "Peanut butter" to "Spices, oil and sauces", "Butter" to "Dairy and eggs", "chai patti" to "Drinks", "surf" to "House and cleaning", "Toothpaste" to "Personal care", "Screws" to "Other", "steam iron" to "Other")) assertEquals(n, a, Shop.aisle(n))
        assertEquals("Snacks", Shop.aisle("Screws", mapOf("screws" to "Snacks")))
        val g = Task("a", "Milk", "2 l", kind = "grocery"); assertFalse(g.meets); assertTrue(Sync.addTask(g).contains("[\"grocery\"]")); assertTrue(Db(listOf(g)).todo.isEmpty())
    }
    @Test fun countersAndFocus() {
        var c = Counter("c", "Reps", target = 3); fun up(d: Int) { c = Count.step(c, d, "d") }
        repeat(3) { up(1) }; assertEquals(3, c.n); assertEquals(0, c.rounds); up(1); assertEquals(1, c.n); assertEquals(1, c.rounds); assertEquals(4, c.days["d"])
        up(-1); up(-1); assertEquals(2, c.n); assertEquals(0, c.rounds); repeat(9) { up(-1) }; assertEquals(0, c.n); assertEquals(0, c.days["d"])
        assertEquals(-5, Count.step(Counter("n", "N", step = 5), -5, "d").n)
        var f = FocusState("Focus", rounds = 2); f = Focus.after(f); assertEquals("Break", f.phase); f = Focus.after(f); assertEquals("Focus" to 2, f.phase to f.round); f = Focus.after(f); assertEquals("Long break", f.phase); f = Focus.after(f); assertEquals(1, f.round)
        assertEquals("1:02:03", span(3723000)); assertEquals("0:59", span(59000)); val u = Upcoming(Task("a", "x"), 3_600_000L * 2); assertTrue(u.part(0) < .16f); assertTrue(u.part(3_600_000L * 2 - 1000) > .99f)
    }
    @Test fun richText() {
        val r = Rich.of("**Bold** and *italic* <u>line</u>\n- one\n- [ ] two\n- [x] three"); assertEquals("Bold and italic line\n• one\n☐ two\n☑ three", r.text); assertTrue(r.has(0, 4, Rich.B)); assertEquals(0, r.st[5]); assertTrue(r.has(9, 15, Rich.I)); assertTrue(r.has(16, 20, Rich.U)); assertEquals("**Bold** and *italic* <u>line</u>\n- one\n- [ ] two\n- [x] three", r.md())
        val h = Rich.of("# Big\n## Small\n> said\n---\n==hi== ~~no~~ a = b"); assertEquals("# Big\n## Small\n> said\n---\n==hi== ~~no~~ a \\= b", h.md()); assertEquals(h, Rich.of(h.md())); assertEquals("Big Small ▎ said  hi no a = b", Rich.line("# Big\n## Small\n> said\n---\n==hi== ~~no~~ a = b")); assertEquals("x = 5 ~ 6", Rich("x = 5 ~ 6").md())
        for (t in PageTemplates) assertEquals(t.name, t.body, Rich.of(t.body).md())
        assertEquals(3, Memos.streak(sun, setOf("2026-12-26", "2026-12-25", "2026-12-24", "2026-12-22"))); assertEquals(1, Memos.streak(sun, setOf("2026-12-27")))
        for (s in listOf("2 * 3 * 4", "a == b", "5 = 5", "a ** b", "5* hotel", "plain")) { assertEquals(s, Rich.of(s).text); assertTrue(Rich.of(s).st.all { it == 0 }) }
        val rnd = java.util.Random(7); val abc = "ab *\\c \n<u>=~"; repeat(9000) { val t = (0 until rnd.nextInt(14)).map { abc[rnd.nextInt(abc.length)] }.joinToString(""); val x = Rich(t, t.map { rnd.nextInt(32) }); val y = Rich.of(x.md()); if ("<u>" !in t && "- " !in t && "> " !in t) { assertEquals(t, y.text); t.indices.forEach { i -> if (!t[i].isWhitespace()) assertEquals("$t / ${x.md()} at $i", x.st[i], y.st[i]) } } }
        assertEquals(listOf(1, 1, 1, 1, 0), Rich("abcd", listOf(1, 1, 1, 0)).edit("abXcd", 1).st); val (q, n) = Rich("a\nb").marks(0, 3, Rich.BOX); assertEquals("☐ a\n☐ b", q.text); assertEquals(4, n); assertEquals("a\nb", q.marks(0, 7, "").first.text); assertEquals("Hi there", Rich.line("**Hi**\nthere"))
    }
    @Test fun booksAreRead() {
        val f = java.io.File.createTempFile("book", ".epub"); java.util.zip.ZipOutputStream(f.outputStream()).use { z -> fun put(n: String, x: String) { z.putNextEntry(java.util.zip.ZipEntry(n)); z.write(x.toByteArray()); z.closeEntry() }
            put("META-INF/container.xml", "<container><rootfiles><rootfile full-path=\"OPS/a.opf\" media-type=\"x\"/></rootfiles></container>")
            put("OPS/a.opf", "<package xmlns:dc='x'><metadata><dc:title>Good &amp; Kind</dc:title><dc:creator id='c'>A. Writer</dc:creator><meta name='cover' content='pic'/></metadata><manifest><item id=\"pic\" href=\"img/c%20v.jpg\"/><item href='t/2.xhtml' id='two'/><item id='one' href='t/1.xhtml'/></manifest><spine><itemref idref='one'/><itemref idref=\"two\"/></spine></package>")
            put("OPS/t/1.xhtml", "<?xml version='1.0'?><html><head><title>No</title><style>p{}</style></head><body><h1>Chapter\n One</h1><p>He said <i>hello</i>, <b>twice</b>.<br/>Then&nbsp;left&#8230;</p><ul><li>first</li></ul><img src='../img/c%20v.jpg' alt=''/><!-- <p>no</p> --></body></html>"); put("OPS/t/2.xhtml", "<body><p>یہ اردو ہے</p></body>") }
        val b = Epub.read(f); assertEquals("Good & Kind", b.title); assertEquals("A. Writer", b.author); assertEquals("OPS/img/c v.jpg", b.cover); assertEquals(listOf("Chapter One", "He said hello, twice.", "Then left…", "• first", "OPS/img/c v.jpg", "", "یہ اردو ہے"), b.blocks.map { it.text }); assertEquals(listOf(1, 0, 0, 0, 3, 4, 0), b.blocks.map { it.kind })
        val p = b.blocks[1]; assertEquals(listOf("hello" to 2, "twice" to 1), p.spans.map { p.text.substring(it.first, it.second) to it.third })
        assertEquals(listOf("Chapter 1", "One line that goes on.", "Two."), Epub.plainText("Chapter 1\r\n\r\nOne line\r\nthat goes on.\r\n\r\nTwo.\r\n").map { it.text }); assertEquals("é", Epub.text(byteArrayOf(0xE9.toByte()))); assertEquals("اب", Epub.text("اب".toByteArray(Charsets.UTF_16)))
        assertEquals(.5f, Books.part(Read("a", "b", pos = 5, total = 11)), .001f)
        assertEquals("https://meet.google.com/abc-defg-hij", linkIn("Office", "Join: meet.google.com/abc-defg-hij.")); assertEquals("https://us02web.zoom.us/j/1?pwd=x", linkIn("https://us02web.zoom.us/j/1?pwd=x")); assertNull(linkIn("Blue Area, office 3"))
    }
    @Test fun linksInAPdf() {
        val head = "%PDF-1.4\n"; val o = listOf("1 0 obj\n<</Type /Catalog\n/Pages 2 0 R>>\nendobj\n", "2 0 obj\n<</Type /Pages\n/Count 1\n/Kids [3 0 R]>>\nendobj\n", "3 0 obj\n<</Type /Page\n/MediaBox [0 0 595 842]\n/Parent 2 0 R>>\nendobj\n"); val body = head + o.joinToString(""); val raw = (body + "xref\n0 4\n0000000000 65535 f \ntrailer\n<</Size 4\n/Root 1 0 R>>\nstartxref\n${body.length}\n%%EOF\n").toByteArray()
        val s = String(pdfLinks(raw, 842f, listOf(Spot(10f, 20f, 30f, 40f, "https://a.b/(x)?y=1"))), Charsets.ISO_8859_1); assertTrue(s.startsWith(String(raw))); assertTrue("/Rect[10.0 802.0 30.0 822.0]/A<</S/URI/URI(https://a.b/\\(x\\)?y=1)>>" in s); assertTrue("/Prev ${body.length}>>" in s)
        val x = s.substringAfterLast("startxref\n").substringBefore('\n').toInt(); assertTrue(s.startsWith("xref\n3 1\n", x)); val at = s.substring(x + 9, x + 19).toInt(); assertTrue(s.startsWith("3 0 obj\n<</Annots[", at)); assertTrue(s.indexOf("/MediaBox [0 0 595 842]", at) > 0); assertEquals("1 min 11 sec", Studio.long(71))
    }
    @Test fun lifeCounts() {
        val t = java.time.LocalDateTime.of(2026, 12, 27, 10, 0); assertEquals("7 days 2 hours", Life.short(t.minusDays(7).minusHours(2), t)); assertEquals("Just now", Life.short(t.minusSeconds(20), t)); assertEquals(listOf(1, 1, 0, 0, 0, 5), Life.apart(java.time.LocalDateTime.of(2025, 11, 27, 9, 59, 55), t).map { it.first })
        val b = Big("b", "Ali", "1996-12-30", "birthday"); assertEquals(LocalDate.of(2026, 12, 30), Life.next(b, sun)); assertEquals("Turns 30", Life.tell(b, sun)); assertEquals(LocalDate.of(2027, 12, 30), Life.next(b, LocalDate.of(2026, 12, 31))); assertEquals(LocalDate.of(2027, 2, 28), Life.next(b.copy(date = "2000-02-29"), sun)); assertEquals("in 3 days", Life.left(3)); assertEquals("2 days ago", Life.left(-2))
        val ms = Life.ms(sun.minusDays(5).atTime(12, 0)); val db = Db(bigs = listOf(b), since = listOf(Since("s", "Oil change", log = listOf(ms), every = 7), Since("p", "Secret", log = listOf(ms), every = 7, secret = true)), trips = listOf(Trip("t", "Hunza", "2026-12-29", "2026-12-31")))
        assertEquals(listOf("Ali" to sun.plusDays(3), "Ali" to sun.plusDays(2), "Oil change" to sun.plusDays(2), "Hunza" to sun.plusDays(1)), Life.calls(db, sun).map { it.second.first to it.first })
        val f = listOf(Flow("2026-10-01"), Flow("2026-10-31"), Flow("2026-11-30")); assertEquals(30, Life.cycle(f)); assertEquals(LocalDate.of(2026, 12, 30), Life.nextFlow(f)); assertEquals(28, Life.cycle(f.take(1))); assertNull(Life.nextFlow(emptyList())); assertEquals(10 to 3, Life.weeks(sun.plusDays(280 - 73), sun)); assertTrue(Life.line(Db(), sun).isNotEmpty())
    }
    @Test fun waysAreCompared() {
        val m = Metro.leg("rehmanabad", "Faiz Ahmed Faiz")!!; assertEquals(21, m.min); assertEquals(30.0, m.fare, .01); assertEquals(24, Metro.red.size); assertNull(Metro.leg("Rehmanabad", "26 Number")); assertEquals(50.0, Metro.leg("26 Number", "Faiz Ahmed Faiz")!!.fare, .01)
        val a = Way("a", "Metro", listOf(m, Metro.leg("Faiz Ahmed Faiz", "26 Number")!!)); val b = Way("b", "Walk", listOf(Leg("Walk", "x", "y", 15), Leg("Wagon", "y", "z", 20, 0.0, 60.0))); val c = Way("c", "Open", listOf(Leg("", "x", "z")))
        assertEquals(42, Ways.min(a)); assertNull(Ways.min(c)); assertNull(Ways.fare(c)); assertEquals(60.0, Ways.fare(b)!!, .01); assertEquals(1, Ways.changes(a)); assertEquals(0, Ways.changes(b)); assertEquals(mapOf("a" to listOf("Least walking"), "b" to listOf("Fastest", "Cheapest"), "c" to listOf("Least walking")), Ways.best(listOf(a, b, c)).mapValues { it.value.toList() })
        assertEquals(50, Ways.min(b.copy(runs = listOf(Run(1, 90), Run(2, 50), Run(3, 40))))); assertEquals("26 Number", Ways.back(a, "r").from); assertNull(Metro.warn(java.time.LocalTime.NOON)); assertTrue("closed" in Metro.warn(java.time.LocalTime.of(23, 0))!!); assertTrue("last" in Metro.warn(java.time.LocalTime.of(21, 30))!!)
        assertEquals(listOf(1, 2, 0), Ways.order(33.60 to 73.0, listOf(33.70 to 73.0, 33.61 to 73.0, 33.65 to 73.0)))
    }
    @Test fun shopsClothesMedicines() {
        val n = Markaz.all(Extra()).size; assertTrue(n > 50); val v = Markaz.all(Extra()).first { it.area == "f7" }; val x = Extra(venues = listOf(v.copy(stars = 5), Venue("mine", "Ali Tailor", "Tailor", "f7", 3))); assertEquals(n + 1, Markaz.all(x).size); assertEquals(4.0, Markaz.mean(Markaz.all(x))!!, .01); assertEquals(n - 1, Markaz.all(Extra(venues = listOf(v.copy(gone = true)))).size); assertTrue(Markaz.all(Extra()).all { s -> Markaz.areas(Extra()).any { it.id == s.area } }); assertEquals(n, Markaz.all(Extra()).map { it.id }.distinct().size)
        val s = Cloth("1", "Blue", "Shirt", worn = listOf("2026-12-26")); val t = Cloth("2", "White", "Shirt"); val l = Cloth("3", "Black", "Trousers"); val k = Cloth("4", "Kameez", "Shalwar kameez", use = listOf("Juma")); val h = Cloth("5", "Boots", "Shoes")
        assertEquals(listOf("2", "3", "5"), Wardrobe.idea(listOf(s, t, l, k, h), "Office", sun, false).map { it.id }); assertEquals(listOf("1", "3", "5"), Wardrobe.idea(listOf(s, t.copy(wash = true), l, k, h), "Office", sun, false).map { it.id }); assertTrue(Wardrobe.idea(listOf(s), "Office", sun, true).isEmpty()); assertTrue((0..2).any { i -> Wardrobe.idea(listOf(s, t, l, k), "Juma", sun, false, i).map { it.id } == listOf("4") })
        val d = Med("m", "p", "X", times = listOf("21:00", "09:00"), stock = 10, each = 1, to = "2026-12-28"); assertEquals(5, Health.days(d)); assertEquals(listOf("09:00", "21:00"), Health.doses(listOf(d), sun).map { it.first }); assertTrue(Health.doses(listOf(d), sun.plusDays(2)).isEmpty()); val y = Health.tick(d, "2026-12-27 21:00"); assertEquals(9, y.stock); assertEquals(d, Health.tick(y, "2026-12-27 21:00")); assertEquals(listOf("2026-12-28 09:00", "2026-12-28 21:00"), Health.calls(listOf(y), sun.atTime(10, 0)).map { it.third })
        assertEquals("120/80 mmHg", Health.show(Vital("", "", "Blood pressure", 0, 120.0, 80.0))); assertEquals("98.6 °F", Health.show(Vital("", "", "Temperature", 0, 98.6)))
        val e = Health.summary(Extra(meds = listOf(d.copy(to = "")), visits = listOf(Visit("v", "p", "Fever", "Dr A", "2026-12-01", "Rest"))), Person("p", "Ali", blood = "B+")); assertTrue("**Blood group:** B+" in e.body && "- X, at " in e.body && "1 Dec 2026: Fever, Dr A, Rest" in e.body)
    }
    @Test fun homeBusinessFamily() {
        val now = LocalDate.of(2026, 12, 28); val rent = Item("r", "lease", mapOf("name" to "G-11", "way" to "Receive the rent", "rent" to "50000", "day" to "5", "from" to "2025-10-01", "raise" to "10"), log = listOf(Entry("2026-12", 20000.0)))
        val ym = java.time.YearMonth.of(2026, 12); assertEquals(55000.0, Items.rentIn(rent, ym), .1); assertEquals(50000.0, Items.rentIn(rent, ym.minusMonths(3)), .1); assertEquals(15, Items.months(rent, now).size); assertTrue(ym in Items.owed(rent, now)); val all = rent.copy(log = Items.months(rent, now).map { Entry(it.toString(), Items.rentIn(rent, it)) }); assertTrue(Items.owed(all, now).isEmpty()); assertEquals(LocalDate.of(2026, 2, 28), Items.dueDay(rent.put("day", "31"), java.time.YearMonth.of(2026, 2)))
        fun fill(o: Int, l: Int, f: Boolean) = Item("", "fuel", mapOf("odo" to "$o", "litres" to "$l") + if (f) mapOf("full" to "1") else emptyMap())
        assertEquals(15.0, Items.average(listOf(fill(1000, 30, true), fill(1200, 10, false), fill(1600, 30, true)))!!, .01); assertNull(Items.average(listOf(fill(1000, 30, true))))
        assertEquals(25, Items.off(Item("", "offer", mapOf("old" to "80000", "new" to "60000")))); assertEquals(LocalDate.of(2027, 11, 11), Items.event("11.11", now, now)); assertEquals(LocalDate.of(2027, 11, 26), Items.event("Black Friday", now, now)); assertEquals("923329004272", Items.digits("0332-9004272")); assertEquals(300.0, Items.left(Item("", "loan", mapOf("sum" to "500"), log = listOf(Entry("", 200.0)))), .01)
        assertEquals(20.0, House.area(1.0, "Kanal", 225.0)["Marla"]!!, .001); assertEquals(1125.0, House.area(5.0, "Marla", 225.0)["Sq ft"]!!, .001); assertEquals("Rs 1.25 crore", House.short(12_500_000.0)); assertEquals("5 years 3 months", Family.age(Person("", "", born = "2021-09-10"), now)); assertTrue(Family.words(Item("", "size", mapOf("chest" to "40", "pocket" to "Front|Side")), "Ali").contains("Chest: 40\nPockets: Front, Side"))
        val x = Extra(people = listOf(Person("k", "Hamza", kid = true)), items = listOf(Item("d", "doc", mapOf("name" to "CNIC", "till" to "2027-01-20")), Item("b", "bill", mapOf("type" to "Gas", "sum" to "900", "due" to "2027-01-02")), Item("s", "size", mapOf("who" to "k", "date" to "2026-10-10")), rent, Item("o", "offer", mapOf("event" to "11.11", "brand" to "Haier", "from" to "2026-11-06", "off" to "25")))); val c = Items.calls(x, now.atTime(8, 0)); assertEquals(listOf("Gas bill in 2 days", "Gas bill is due today", "Rent is due", "Measure Hamza again", "A document runs out soon"), c.sortedBy { it.at }.map { it.title }); assertTrue(c.none { "CNIC" in it.title + it.text })
        assertTrue(Items.calls(x, LocalDate.of(2027, 10, 1).atTime(8, 0)).any { it.title == "11.11 in three weeks" && "Haier" in it.text })
        val db = Db(more = Extra(items = listOf(Item("d", "doc", mapOf("name" to "Passport")), Item("w", "helper", mapOf("name" to "Aslam", "job" to "Plumber"))), ways = listOf(Way("w", "By metro", listOf(Leg("Metro", "Rehmanabad", "26 Number")))))); assertEquals(listOf("Aslam"), Find.all(db, "plumb", true).map { it.title }); assertTrue(Find.all(db, "passport", true).isEmpty()); assertEquals("way", Find.all(db, "rehman 26", true).first().go)
        for (i in Kinds2.values.map { it.icon } + Parts.map { it.icon }) assertTrue(i, i in Ic.names)
        assertTrue(Kinds2.values.all { it.go in Walls }); assertEquals(Parts.size, Parts.map { it.id }.distinct().size)
    }
    @Test fun helpAndArea() { assertEquals(emptyList<String>(), Parts.map { it.id }.filter { p -> Guides.none { it.id == p } }); assertEquals(Guides.size, Guides.map { it.id }.distinct().size); Guides.forEach { assertEquals(it.id, it.how.size, it.kaise.size) }; assertTrue(News.all { it.second.size == it.third.size })
        assertEquals("G-11, Islamabad", Here.label("G-11", null, "Islamabad")); assertEquals("Islamabad", Here.label(null, "Unnamed Road", "Islamabad", "Islamabad")); assertEquals("", Here.label(null, null)); assertEquals("Near Islamabad", Here.near(33.71, 73.05)); assertEquals("", Here.near(28.0, 62.0)) }
    @Test fun buses() { val l = Buses.base; assertEquals(l.size, l.map { it.code }.distinct().size); l.forEach { assertTrue(it.code, it.stops.size > 1 && it.stops.size == it.stops.distinct().size) }
        val a = Buses.find(l, "Rehmanabad", "26 Number"); assertEquals(listOf("Red", "Orange"), a.first().rides.map { it.bus.code }); assertEquals("Faiz Ahmed Faiz", a.first().rides[1].from); assertEquals(80, a.first().fare); assertTrue(a.joinToString { it.key }, a.size >= 3); assertEquals(Buses.plain("FR-07"), Buses.plain("fr 7")); assertTrue(a.size > 1); assertEquals(a.size, a.map { it.key }.distinct().size); assertTrue(a.zipWithNext().all { (x, y) -> x.min <= y.min })
        val b = Buses.find(l, "Karachi Company", "Barakahu"); assertTrue(b.isNotEmpty()); b.forEach { t -> assertEquals("Karachi Company", t.rides.first().from); assertEquals("Barakahu", t.rides.last().to); t.rides.zipWithNext().forEach { (x, y) -> assertEquals(x.to, y.from) }; t.rides.forEach { r -> r.stops.zipWithNext().forEach { (x, y) -> assertEquals(1, kotlin.math.abs(r.bus.stops.indexOf(x) - r.bus.stops.indexOf(y))) } } }
        assertTrue(Buses.find(l, "Saddar", "Koral Chowk").isNotEmpty()); assertTrue(Buses.find(l, "Rehmanabad", "Nowhere").isEmpty()); assertTrue(Buses.find(l, "PIMS", "PIMS").isEmpty()); assertTrue(Buses.find(l, "Nilore", "Bani Gala Stop").isEmpty()); assertTrue(Buses.find(l, "Nilore", "Bani Gala Stop", true).isNotEmpty())
        val all = Buses.stations(l.filter { it.kind != "Pink" && it.every > 0 }); val dead = all.filter { it != "Faizabad" && Buses.find(l, "Faizabad", it, max = 1).isEmpty() }; assertEquals(emptyList<String>(), dead)
        val m = Extra(items = listOf(Item("line/FR-07", "line", mapOf("code" to "FR-07", "stops" to "PIMS|New Stop|NUST")), Item("line/Wagon 21", "line", mapOf("code" to "Wagon 21", "name" to "x", "stops" to "Rehmanabad|Pandora|F-9", "every" to "10")))); assertEquals(3, Buses.all(m).first { it.code == "FR-07" }.stops.size); assertEquals("Wagon 21", Buses.find(Buses.all(m), "Rehmanabad", "F-9").first().key)
        val w = Buses.way(a.first(), "Route 1", "w"); assertEquals(8, Buses.between(l, w.legs[0]).size); assertEquals(w, extraOf(Extra(ways = listOf(w)).json()).ways[0]) }
    @Test fun mealsAndPosts() { val m = Extra(items = listOf(Item("diet/all", "diet", mapOf("avoid" to "No beef|Less fried food", "dislike" to "karela, okra", "like" to "biryani")))); val now = LocalDate.of(2026, 12, 29); val p = Kitchen.plan(Kitchen.all(m), m.items, now, 30, 7); assertEquals(30, p.size); val by = Kitchen.base.associateBy { it.name }; val used = p.values.flatMap { it.values }
        assertTrue(p.values.all { it.size == 3 }); assertTrue(used.none { n -> by[n]!!.tags.split(",").any { it == "beef" || it == "fried" } || n in listOf("Okra", "Bitter gourd") }); p.values.toList().windowed(3).forEach { x -> val d = x.flatMap { listOf(it["L"], it["D"]) }; assertEquals(d.size, d.distinct().size) }; assertTrue(p.values.none { v -> Kitchen.meat(by[v["L"]]!!) && Kitchen.meat(by[v["D"]]!!) })
        val h = Extra(items = listOf(Item("pantry", "pantry", mapOf("list" to "Potatoes|Eggs|Onions|Tomatoes")), Item("meal/$now", "meal", mapOf("L" to "Potatoes and peas")))); assertEquals("Potatoes with egg", Kitchen.cook(h).first().first.name); assertEquals(listOf("Peas"), Kitchen.buy(listOf(now), h)); (Shop.greens + Shop.staples).forEach { (n, _) -> assertTrue(n, Shop.picture(n) != "🛒") }; Kitchen.base.flatMap { it.list }.distinct().filter { Shop.picture(it) == "🛒" }.let { assertEquals(emptyList<String>(), it) }
        BizTips.keys.forEach { k -> for (ur in listOf(true, false)) { val l = Planner.make(Item("b", "biz", mapOf("name" to "Test shop", "type" to k, "week" to "3", "sells" to "LED, AC")), now, now.plusDays(30), ur); assertTrue(k, l.size in 11..18); assertTrue(l.any { it.title == "New Year" }); assertTrue(l.all { it.text.isNotBlank() && it.title.isNotBlank() }) } }
        val o = Planner.occasions(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31)).associate { it.second to it.first }; assertEquals(LocalDate.of(2027, 5, 9), o["Mother's Day"]); assertTrue("${o["Eid ul Fitr"]}", java.time.temporal.ChronoUnit.DAYS.between(LocalDate.of(2027, 3, 10), o["Eid ul Fitr"]) in -1..1); assertEquals(LocalDate.of(2027, 11, 26), o["Black Friday"])
        val t = { d: Long, p2: Double, dn: Boolean -> Task("x$d", "Tomatoes", "1 kg", kind = "grocery", rem = null, at = d, order = d, price = p2, done = dn, doneAt = d) }; val pr = Shop.prices(listOf(t(1, 100.0, true), t(2, 140.0, true), t(3, 0.0, true))); assertEquals(140.0, pr[0].now, .1); assertEquals(100.0, pr[0].before, .1)
        val x = Extra(items = listOf(Item("g", "groom", mapOf("name" to "Haircut", "every" to "28"), log = listOf(Entry("2026-12-05"))), Item("s", "solo", mapOf("date" to "2026-12-28")), Item("c", "care", mapOf("name" to "Shampoo", "opened" to "2026-12-20", "days" to "30")))); assertEquals(listOf("Haircut is due", "Shampoo is nearly empty"), Items.calls(x, now.atTime(8, 0)).sortedBy { it.at }.map { it.title }); assertTrue(Find.all(Db(more = x), "2026-12-28", true).none { it.go == "men" }); assertTrue(Find.all(Db(more = x), "private log", true).isEmpty()) }
    @Test fun prayerTimes() { val z = java.time.ZoneId.of("Asia/Karachi"); val n = Namaz(lat = 33.69, lng = 73.06)
        fun near(d: LocalDate, vararg w: String) = Prayer.times(d, n, z).map { it.second }.zip(w.toList()).forEach { (a, b) -> assertTrue("$d $a $b", kotlin.math.abs(java.time.Duration.between(a, java.time.LocalTime.parse(b)).toMinutes()) <= 2) }
        near(LocalDate.of(2026, 12, 28), "05:42", "07:11", "12:09", "15:29", "17:07", "18:36"); near(LocalDate.of(2027, 7, 14), "03:27", "05:08", "12:14", "17:12", "19:20", "21:00"); near(LocalDate.of(2027, 3, 5), "05:09", "06:32", "12:19", "16:26", "18:07", "19:30") }
    @Test fun backupBringsAllBack() { val b = Db(memos = listOf(Memo("m", "x", "")), since = listOf(Since("s", "Went")), more = Extra(items = listOf(Item("i", "loan")), clothes = listOf(Cloth("c", "Shirt", "Shirt")), people = listOf(Person("p", "Ali")))); val j = Db(more = Extra(items = listOf(Item("k", "bill")))).join(b); assertEquals(listOf("k", "i"), j.more.items.map { it.id }); assertEquals(1, j.since.size); assertEquals(1, j.more.clothes.size); assertEquals(1, j.more.people.size); assertEquals(j, j.join(b)) }
    @Test fun pricesHabitsVoice() {
        assertEquals("aloo 2 kg" to 200.0, Shop.price("aloo 2 kg rs 200")); assertEquals("chicken" to 1250.0, Shop.price("chicken 1,250 rupay")); assertEquals("7up" to 0.0, Shop.price("7up")); assertEquals(listOf(Triple("Aloo", "2 kg", 200.0), Triple("Doodh", "", 0.0)), Shop.many("2 kg aloo rs 200, doodh"))
        assertEquals(1250.0, Shop.many("chicken rs 1,250")[0].third, 0.0); val g = Task("a", "Milk", "2 l", kind = "grocery", price = 440.0); val w = JSONObject(Sync.addTask(g)).getJSONObject("args"); assertEquals("2 l\nPrice: 440", w.getString("description")); val b = Sync.task(w.put("id", "a"), null, null); assertEquals(440.0, b.price, 0.0); assertEquals("2 l", b.note)
        val h = Habit("h", "Walk", on = listOf(1, 3, 5), target = 2, log = mapOf("2026-12-25" to 2, "2026-12-23" to 2, "2026-12-21" to 1)); assertEquals(2, Habits.streak(h, sun, Db())); assertEquals(2, Habits.streak(h, sun.plusDays(1), Db())); assertEquals(0, Habits.streak(h, sun.plusDays(3), Db()))
        assertEquals(1, Habits.streak(Habit("x", "Dhikr", target = 33, counter = "c"), sun, Db(counters = listOf(Counter("c", "C", days = mapOf("2026-12-27" to 40))))))
        val v = p(Voice.clean("علی کو کال کل ۵ بجے")); assertEquals("علی کو کال", v.title); assertEquals(sun.plusDays(1), v.due); assertEquals(LocalTime.of(17, 0), v.time); assertEquals(LocalTime.of(9, 0), p(Voice.clean("میٹنگ صبح نو بجے")).time); assertEquals("دو کتابیں", Voice.clean("دو کتابیں"))
    }
    @Test fun todoist() {
        val local = Db(listOf(Task("t1", "Old", proj = "p1", day = "2026-12-27", dur = 60)), listOf(Project("p1", "New one")))
        val q = Sync.everything(local); assertEquals(2, q.size)
        val later = Sync.cmd("item_update", JSONObject().put("id", "t1").put("content", "Newer"))
        val status = JSONObject(); q.forEach { status.put(JSONObject(it).getString("uuid"), "ok") }
        val r = JSONObject().put("sync_token", "S1").put("full_sync", true).put("sync_status", status).put("temp_id_mapping", JSONObject().put("t1", "RT1").put("p1", "RP1"))
            .put("projects", JSONArray().put(JSONObject().put("id", "IN").put("name", "Inbox").put("inbox_project", true)).put(JSONObject().put("id", "RP1").put("name", "New one").put("color", "red")))
            .put("items", JSONArray()
                .put(JSONObject().put("id", "RT1").put("content", "Old").put("project_id", "RP1").put("priority", 4))
                .put(JSONObject().put("id", "R2").put("content", "From Claude").put("project_id", "IN").put("priority", 1).put("labels", JSONArray()).put("due", JSONObject().put("date", "2026-12-28T17:00:00").put("string", "every day at 17:00").put("is_recurring", true)))
                .put(JSONObject().put("id", "R3").put("content", "Fixed zone").put("project_id", "IN").put("due", JSONObject().put("date", "2026-12-28T12:00:00Z").put("is_recurring", false))))
        val a = Sync.apply(local.copy(queue = q + later), r, q)
        assertTrue(a.problems.isEmpty()); assertEquals(1, a.db.queue.size); assertTrue(a.db.queue[0].contains("\"RT1\"")); assertEquals("S1", a.db.syncToken)
        val t = a.db.tasks.associateBy { it.id }
        assertEquals("RP1", t["RT1"]!!.proj); assertEquals(4, t["RT1"]!!.p) // a change is waiting, so Todoist's older copy must not win
        assertEquals(60, t["RT1"]!!.dur); assertNull(t["R2"]!!.proj); assertEquals("17:00", t["R2"]!!.time); assertEquals("every day at 17:00", t["R2"]!!.rep); assertEquals(4, t["R2"]!!.p)
        assertEquals("17:00", Sync.task(r.getJSONArray("items").getJSONObject(2), null, "IN", ZoneId.of("Asia/Karachi")).time)
        val gone = Sync.apply(a.db, JSONObject("""{"sync_token":"S2","full_sync":false,"items":[{"id":"R2","is_deleted":true,"content":""}]}"""), emptyList())
        assertFalse(gone.db.tasks.any { it.id == "R2" }); assertTrue(gone.db.tasks.any { it.id == "R3" })
        val bad = Sync.apply(local.copy(queue = q), JSONObject().put("sync_token", "S1").put("full_sync", true).put("sync_status", JSONObject().put(JSONObject(q[0]).getString("uuid"), JSONObject().put("error", "Limit")).put(JSONObject(q[1]).getString("uuid"), JSONObject().put("error", "No project"))), q)
        assertEquals(2, bad.problems.size); assertEquals("nothing on the phone is lost", 1, bad.db.tasks.size)
        val due = JSONObject(JSONObject(Sync.changes(Task("a", "x"), Task("a", "x", due = "2027-01-02", time = "17:00", rep = "every day at 9:00"), "IN")[0]).getJSONObject("args").getJSONObject("due").toString())
        assertEquals("every day at 17:00", due.getString("string")); assertEquals("2027-01-02T17:00:00", due.getString("date"))
        assertTrue(Sync.changes(Task("a", "x", proj = "P"), Task("a", "x"), "IN")[0].contains("\"project_id\":\"IN\""))
    }
}
