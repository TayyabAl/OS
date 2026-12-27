package com.tayyab.priora

import java.io.File
import java.net.URLDecoder
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.zip.ZipFile

/** A paragraph, heading, picture or line of a book. [spans] are start, end and style (1 bold, 2 italic). */
class Block(val kind: Int, val text: String, val spans: List<Triple<Int, Int, Int>> = emptyList()) { companion object { const val P = 0; const val H1 = 1; const val H2 = 2; const val PIC = 3; const val LINE = 4 } }
class Story(val title: String, val author: String, val blocks: List<Block>, /** The path of the cover inside the file. */ val cover: String?)

object Epub {
    private const val MAX = 24 * 1024 * 1024
    private fun ZipFile.bytes(p: String): ByteArray? { val e = getEntry(p) ?: entries().asSequence().firstOrNull { it.name.equals(p, true) } ?: return null; return getInputStream(e).use { i -> val o = java.io.ByteArrayOutputStream(); val b = ByteArray(65536); while (true) { val n = i.read(b); if (n < 0) break; o.write(b, 0, n); require(o.size() <= MAX) }; o.toByteArray() } }
    private fun attr(tag: String, k: String) = Regex("(?:^|[\\s:])$k\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", RegexOption.IGNORE_CASE).find(tag)?.let { it.groupValues[1] + it.groupValues[2] }?.let(::plain)
    /** A link in a file that lies in [dir], as a path from the top. */
    fun path(dir: String, href: String): String { val h = runCatching { URLDecoder.decode(href.substringBefore('#').replace("+", "%2B"), "UTF-8") }.getOrDefault(href); val o = ArrayList<String>(); (if (h.startsWith("/")) h else if (dir.isEmpty()) h else "$dir/$h").split('/').forEach { if (it == "..") o.removeLastOrNull() else if (it.isNotEmpty() && it != ".") o += it }; return o.joinToString("/") }
    fun picture(f: File, p: String): ByteArray? = runCatching { ZipFile(f).use { it.bytes(p) } }.getOrNull()

    fun read(f: File): Story = ZipFile(f).use { z ->
        val root = z.bytes("META-INF/container.xml")?.let(::text)?.let { attr(it, "full-path") } ?: z.entries().asSequence().first { it.name.endsWith(".opf", true) }.name
        val opf = text(z.bytes(root)!!); val dir = root.substringBeforeLast('/', "")
        val items = Regex("<(?:\\w+:)?item\\s[^>]*>").findAll(opf).map { it.value }.toList(); val by = items.associateBy({ attr(it, "id") ?: "" }, { path(dir, attr(it, "href") ?: "") })
        val spine = Regex("<(?:\\w+:)?itemref\\s[^>]*>").findAll(opf).mapNotNull { by[attr(it.value, "idref")] }.toList()
        fun meta(k: String) = Regex("<dc:$k[^>]*>(.*?)</dc:$k>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(opf)?.let { plain(it.groupValues[1].replace(Regex("<[^>]+>"), "")).trim() } ?: ""
        val cover = items.firstOrNull { "cover-image" in (attr(it, "properties") ?: "") }?.let { path(dir, attr(it, "href") ?: "") } ?: Regex("<meta\\s[^>]*>").findAll(opf).firstOrNull { attr(it.value, "name") == "cover" }?.let { by[attr(it.value, "content")] }?.takeIf(::isPic) ?: items.firstOrNull { "cover" in (attr(it, "id") ?: "").lowercase() && isPic(attr(it, "href") ?: "") }?.let { path(dir, attr(it, "href")!!) }
        val l = ArrayList<Block>(); spine.forEach { p -> z.bytes(p)?.let { b -> val x = blocks(text(b), p.substringBeforeLast('/', "")); if (x.isNotEmpty()) { if (l.isNotEmpty() && l.last().kind != Block.LINE) l += Block(Block.LINE, ""); l += x } } }
        Story(meta("title"), meta("creator"), l, cover) }
    private fun isPic(s: String) = s.substringAfterLast('.').lowercase() in listOf("jpg", "jpeg", "png", "gif", "webp")

    private val ENT = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ", "mdash" to "—", "ndash" to "–", "hellip" to "…", "lsquo" to "‘", "rsquo" to "’", "ldquo" to "“", "rdquo" to "”", "bull" to "•", "middot" to "·", "copy" to "©", "reg" to "®", "trade" to "™", "deg" to "°", "eacute" to "é", "egrave" to "è", "agrave" to "à", "ccedil" to "ç", "uuml" to "ü", "ouml" to "ö", "auml" to "ä", "pound" to "£", "euro" to "€", "times" to "×", "frac12" to "½", "shy" to "", "zwnj" to "\u200c", "zwj" to "\u200d", "laquo" to "«", "raquo" to "»")
    fun plain(s: String) = if ('&' !in s) s else Regex("&(#x?[0-9a-fA-F]+|\\w+);").replace(s) { m -> val k = m.groupValues[1]; if (k[0] == '#') runCatching { val n = if (k[1] == 'x' || k[1] == 'X') k.drop(2).toInt(16) else k.drop(1).toInt(); String(Character.toChars(n)) }.getOrDefault("") else ENT[k] ?: m.value }

    private val BREAKS = setOf("p", "div", "section", "article", "body", "blockquote", "li", "ul", "ol", "dl", "dt", "dd", "tr", "table", "pre", "br", "figure", "figcaption", "header", "footer", "aside", "h1", "h2", "h3", "h4", "h5", "h6")
    /** The readable parts of a page, in order. */
    fun blocks(html: String, dir: String): List<Block> { val h = Regex("<!--.*?-->|<head[\\s>].*?</head>|<style[\\s>].*?</style>|<script[\\s>].*?</script>|<\\?.*?\\?>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).replace(html, " ")
        val out = ArrayList<Block>(); val t = StringBuilder(); val sp = ArrayList<Triple<Int, Int, Int>>(); var bold = 0; var ital = 0; var head = 0; var item = false
        fun flush() { val n = t.trimEnd().length; if (n > 0) { val pre = if (item) "• " else ""; val k = pre.length; out += Block(if (head in 1..2) Block.H1 else if (head > 2) Block.H2 else Block.P, pre + t.substring(0, n), if (head > 0) emptyList() else sp.filter { it.first < n }.map { Triple(it.first + k, minOf(it.second, n) + k, it.third) }); item = false }; t.setLength(0); sp.clear() }
        var i = 0; while (i < h.length) { if (h[i] == '<') { val e = h.indexOf('>', i).let { if (it < 0) h.length - 1 else it }; val tag = h.substring(i + 1, e); i = e + 1; val close = tag.startsWith("/"); val n = tag.trimStart('/').takeWhile { !it.isWhitespace() && it != '/' }.lowercase().substringAfter(':'); val d = if (close) -1 else if (tag.endsWith("/")) 0 else 1
                if (n in BREAKS) { flush(); if (n == "li" && !close) item = true; if (n.length == 2 && n[0] == 'h' && n[1].isDigit()) head = if (close || d == 0) 0 else n[1] - '0' }
                else when (n) { "b", "strong" -> bold = maxOf(0, bold + d); "i", "em", "cite" -> ital = maxOf(0, ital + d); "hr" -> { flush(); if (out.isNotEmpty()) out += Block(Block.LINE, "") }
                    "img", "image" -> (attr(tag, "src") ?: attr(tag, "href"))?.let { if (isPic(it)) { flush(); out += Block(Block.PIC, path(dir, it)) } } } }
            else { val e = h.indexOf('<', i).let { if (it < 0) h.length else it }; val a = t.length; for (c in plain(h.substring(i, e))) if (c.isWhitespace() || c == '\u00a0') { if (t.isNotEmpty() && t.last() != ' ') t.append(' ') } else t.append(c); i = e
                val st = (if (bold > 0) 1 else 0) or (if (ital > 0) 2 else 0); if (st != 0 && t.length > a) sp += Triple(a, t.length, st) } }
        flush(); return out }

    /** Bytes to text: marked Unicode first, then UTF-8, then the old Western letters. */
    fun text(b: ByteArray): String { fun at(i: Int) = b.getOrNull(i)?.toInt()?.and(255) ?: -1
        if (at(0) == 0xEF && at(1) == 0xBB && at(2) == 0xBF) return String(b, 3, b.size - 3); if (at(0) == 0xFF && at(1) == 0xFE) return String(b, Charsets.UTF_16LE).drop(1); if (at(0) == 0xFE && at(1) == 0xFF) return String(b, Charsets.UTF_16BE).drop(1)
        return runCatching { Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b)).toString() }.getOrElse { String(b, Charset.forName("windows-1252")) } }
    private val CHAPTER = Regex("^(chapter|part|book|prologue|epilogue|introduction|preface|باب|حصہ)\\b.*", RegexOption.IGNORE_CASE)
    /** A plain text file. Lines cut to a fixed width are joined again. */
    fun plainText(s: String): List<Block> { val t = s.replace("\r\n", "\n").replace('\r', '\n'); val gaps = Regex("\n[ \t]*\n+"); val l = t.split(gaps); val parts = if (l.size > 1 && t.length / l.size < 3000) l.map { p -> p.trim().replace(Regex("\\s*\n\\s*"), " ") } else t.split('\n').map { it.trim() }
        return parts.filter { it.isNotEmpty() }.flatMap { p -> if (p.length < 6000) listOf(p) else p.chunked(3000) }.map { Block(if (it.length < 60 && CHAPTER.matches(it)) Block.H1 else Block.P, it) } }
}
