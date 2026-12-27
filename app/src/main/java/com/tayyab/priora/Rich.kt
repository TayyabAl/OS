package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Text where every letter knows if it is bold, italic or underlined. It is kept as Markdown, which Todoist and Claude read too. */
data class Rich(val text: String = "", val st: List<Int> = List(text.length) { 0 }) {
    /** The text after typing. New letters get the style [mask]. */
    fun edit(new: String, mask: Int): Rich { val max = minOf(text.length, new.length); var p = 0; while (p < max && text[p] == new[p]) p++
        var s = 0; while (s < max - p && text[text.length - 1 - s] == new[new.length - 1 - s]) s++
        return Rich(new, st.subList(0, p) + List(new.length - p - s) { mask } + st.subList(text.length - s, text.length)) }
    fun has(a: Int, b: Int, k: Int) = a < b && (a until b).all { st[it] and k != 0 || text[it].isWhitespace() }
    fun toggle(a: Int, b: Int, k: Int): Rich { val off = has(a, b, k); return copy(st = st.mapIndexed { i, m -> if (i !in a until b) m else if (off) m and k.inv() else m or k }) }
    private fun lineAt(i: Int) = text.lastIndexOf('\n', i - 1) + 1
    fun mark(i: Int): String { val l = lineAt(i); return MARKS.firstOrNull { text.startsWith(it, l) } ?: "" }
    /** Give the lines from [a] to [b] the mark [to], and tell how far the cursor moves. */
    fun marks(a: Int, b: Int, to: String): Pair<Rich, Int> { var r = this; var moved = 0; var l = lineAt(b); while (true) { val old = MARKS.firstOrNull { r.text.startsWith(it, l) } ?: ""
        r = Rich(r.text.replaceRange(l, l + old.length, to), r.st.subList(0, l) + List(to.length) { 0 } + r.st.subList(l + old.length, r.st.size)); moved += to.length - old.length
        if (l <= a || l == 0) break; l = r.text.lastIndexOf('\n', l - 2) + 1 }; return r to moved }

    fun md(): String { val o = StringBuilder(); var cur = 0
        fun to(m: Int) { if ((m xor cur) and B != 0) o.append("**"); if ((m xor cur) and I != 0) o.append("*"); if ((m xor cur) and H != 0) o.append("=="); if ((m xor cur) and S != 0) o.append("~~"); if ((m xor cur) and U != 0) o.append(if (m and U != 0) "<u>" else "</u>"); cur = m }
        // These two are only marks in pairs, so a single one stays as it is, unless the style is in use.
        val hs = st.any { it and H != 0 }; val ss = st.any { it and S != 0 }
        fun esc(i: Int): Boolean { val c = text[i]; if (c == '*' || c == '\\') return true; if (c != '=' && c != '~') return false; return (if (c == '=') hs else ss) || i > 0 && text[i - 1] == c || i + 1 < text.length && text[i + 1] == c }
        // A space only keeps a style when both of its neighbours have it, so marks always touch letters.
        fun at(i: Int): Int { if (!text[i].isWhitespace()) return st[i]; var a = i; while (a >= 0 && text[a].isWhitespace() && text[a] != '\n') a--; var b = i; while (b < text.length && text[b].isWhitespace() && text[b] != '\n') b++
            return if (a < 0 || b >= text.length || text[a] == '\n' || text[b] == '\n') 0 else st[a] and st[b] }
        var i = 0; while (i < text.length) { if (i == 0 || text[i - 1] == '\n') { val k = MARKS.firstOrNull { text.startsWith(it, i) }; if (k != null) { o.append(MD[MARKS.indexOf(k)]); i += k.length; continue } }
            val c = text[i]; if (c == '\n') to(0) else to(at(i)); if (esc(i)) o.append('\\'); o.append(c); i++ }
        to(0); return o.toString() }

    companion object {
        const val B = 1; const val I = 2; const val U = 4; const val H = 8; const val S = 16
        const val DOT = "• "; const val BOX = "☐ "; const val TICK = "☑ "; const val QUOTE = "▎ "
        /** Headings carry a sign of no width, so there is nothing to see and Backspace takes it away. */
        const val H1 = "\u2061"; const val H2 = "\u2062"; const val LINE = "────────────"
        private val MARKS = listOf(DOT, BOX, TICK, QUOTE, H1, H2, LINE); private val MD = listOf("- ", "- [ ] ", "- [x] ", "> ", "# ", "## ", "---")
        fun of(md: String): Rich { val t = StringBuilder(); val s = ArrayList<Int>()
            md.split('\n').forEachIndexed { n, full -> if (n > 0) { t.append('\n'); s += 0 }; var line = full; val k = listOf(2, 1, 0, 3, 4, 5, 6).firstOrNull { line.startsWith(MD[it], true) }; if (k != null) { t.append(MARKS[k]); repeat(MARKS[k].length) { s += 0 }; line = line.substring(MD[k].length) }
                var m = 0; var i = 0
                // A star after an odd number of backslashes is a real star, not a mark.
                fun real(j: Int): Boolean { var k = j; while (k > 0 && line[k - 1] == '\\') k--; return (j - k) % 2 == 1 }
                fun later(tok: String, from: Int): Boolean { var j = line.indexOf(tok, from); while (j > 0 && real(j)) j = line.indexOf(tok, j + 1); return j > from }
                fun opens(e: Int) = e < line.length && !line[e].isWhitespace()
                while (i < line.length) { val c = line[i]
                    if (c == '\\' && i + 1 < line.length && line[i + 1] in "*\\=~") { t.append(line[i + 1]); s += m; i += 2 }
                    else if (line.startsWith("**", i) && (m and B != 0 || opens(i + 2) && later("**", i + 2))) { m = m xor B; i += 2 }
                    else if (c == '*' && (m and I != 0 || opens(i + 1) && later("*", i + 1))) { m = m xor I; i++ }
                    else if (line.startsWith("==", i) && (m and H != 0 || opens(i + 2) && later("==", i + 2))) { m = m xor H; i += 2 }
                    else if (line.startsWith("~~", i) && (m and S != 0 || opens(i + 2) && later("~~", i + 2))) { m = m xor S; i += 2 }
                    else if (line.startsWith("<u>", i) && later("</u>", i + 3)) { m = m or U; i += 3 } else if (line.startsWith("</u>", i) && m and U != 0) { m = m and U.inv(); i += 4 }
                    else { t.append(c); s += m; i++ } } }
            return Rich(t.toString(), s) }
        /** One plain line, for lists. */
        fun line(md: String) = if (md.isEmpty()) "" else of(md).text.replace(H1, "").replace(H2, "").replace(LINE, "").replace('\n', ' ').trim()
        fun plain(md: String) = of(md).text.replace(H1, "").replace(H2, "")
    }
}

/** Drawn as it will look: no stars or tags to be seen. A ticked line is struck through. */
@Composable fun shown(r: Rich): AnnotatedString { val mut = pal.mut; val dark = pal.dark; return remember(r, mut) { buildAnnotatedString { append(r.text)
    // Headings first, so that bold and colour inside them still count.
    var a = 0; r.text.split('\n').forEach { l -> val e = a + l.length; if (l.startsWith(Rich.TICK) && l.length > 2) addStyle(SpanStyle(mut, textDecoration = TextDecoration.LineThrough), a + 2, e) else if (l.startsWith(Rich.H1)) addStyle(SpanStyle(fontSize = 1.5.em, fontWeight = FontWeight.SemiBold), a, e) else if (l.startsWith(Rich.H2)) addStyle(SpanStyle(fontSize = 1.22.em, fontWeight = FontWeight.SemiBold), a, e) else if (l.startsWith(Rich.QUOTE)) { addStyle(SpanStyle(Gold), a, a + 1); addStyle(SpanStyle(mut, fontStyle = FontStyle.Italic), a + 1, e) } else if (l.startsWith(Rich.LINE)) addStyle(SpanStyle(mut.copy(alpha = .5f)), a, e); a = e + 1 }
    var i = 0; while (i < r.st.size) { val m = r.st[i]; var j = i; while (j < r.st.size && r.st[j] == m) j++; if (m != 0) addStyle(SpanStyle(fontWeight = if (m and Rich.B != 0) FontWeight.SemiBold else null, fontStyle = if (m and Rich.I != 0) FontStyle.Italic else null, background = if (m and Rich.H != 0) Color(0xFFFFD84D).copy(alpha = if (dark) .32f else .55f) else Color.Unspecified,
        textDecoration = listOfNotNull(TextDecoration.Underline.takeIf { m and Rich.U != 0 }, TextDecoration.LineThrough.takeIf { m and Rich.S != 0 }).let { if (it.isEmpty()) null else TextDecoration.combine(it) }), i, j); i = j } } } }

/** What a toolbar may ask of the text it belongs to. */
class RichCtl { var style: (Int) -> Unit = {}; var list: (String) -> Unit = {}; var insert: (String) -> Unit = {}; var on by mutableIntStateOf(0); var mark by mutableStateOf("") }

@Composable fun RichBar(c: RichCtl, all: Boolean, m: Modifier = Modifier) = Row(m.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(4.dp)) {
    @Composable fun key(icon: String, label: String, on: Boolean, go: () -> Unit) = Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (on) pal.ac else pal.soft).clickable(role = Role.Button, onClick = go).semantics { selected = on }, Alignment.Center) { Ico(icon, 20.dp, if (on) pal.onAc else pal.ink, label = label) }
    @Composable fun st(icon: String, label: String, k: Int) = key(icon, label, c.on and k != 0) { c.style(k) }
    @Composable fun ln(icon: String, label: String, k: String) = key(icon, label, c.mark == k || k == Rich.BOX && c.mark == Rich.TICK) { c.list(k) }
    if (all) { ln("heading-1", "Heading", Rich.H1); ln("heading-2", "Small heading", Rich.H2) }
    st("bold", "Bold", Rich.B); st("italic", "Italic", Rich.I); st("underline", "Underline", Rich.U)
    if (all) { st("highlighter", "Highlight", Rich.H); st("strikethrough", "Strike through", Rich.S) }
    ln("list", "Bullets", Rich.DOT); ln("list-checks", "Checklist", Rich.BOX)
    if (all) { key("list-ordered", "Numbers", false) { c.insert("1. ") }; ln("quote", "Quote", Rich.QUOTE); key("minus", "Divider", false) { c.insert("\n" + Rich.LINE + "\n") }; key("clock", "Date and time", false) { c.insert(fmt(java.time.LocalDate.now(), "EEE d MMM") + ", " + clockText(java.time.LocalTime.now()) + " ") } } }

/** A place to write. With [tools] it has its own toolbar, with [ctl] the toolbar is somewhere else. */
@Composable fun RichField(v: Rich, set: (Rich) -> Unit, hint: String, m: Modifier = Modifier, min: Dp = 110.dp, tools: Boolean = true, size: TextUnit = 16.sp, box: Boolean = true, ctl: RichCtl? = null) {
    var f by remember { mutableStateOf(TextFieldValue(v.text, TextRange(v.text.length))) }; var next by remember { mutableStateOf<Int?>(null) }; val focus = remember { FocusRequester() }; val c = ctl ?: remember { RichCtl() }
    if (f.text != v.text) f = TextFieldValue(v.text, TextRange(v.text.length))
    val a = f.selection.min; val b = f.selection.max; val mask = next ?: if (a in 1..v.st.size && v.text[a - 1] != '\n') v.st[a - 1] else 0
    val look = shown(v)
    fun put(r: Rich, sel: TextRange) { f = TextFieldValue(r.text, TextRange(sel.start.coerceIn(0, r.text.length), sel.end.coerceIn(0, r.text.length))); set(r) }
    fun typed(n: TextFieldValue) { if (n.text == f.text) { if (n.selection != f.selection) next = null; f = n; return }
        val r = v.edit(n.text, mask); val at = n.selection.start
        // Enter goes on with the list. On an empty line of it, Enter ends the list.
        if (n.text.length == f.text.length + 1 && n.selection.collapsed && at > 0 && n.text[at - 1] == '\n') { val l = r.text.lastIndexOf('\n', at - 2) + 1; val num = Regex("^(\\d{1,3})\\. ").find(r.text.substring(l, at - 1)); val k = num?.value ?: r.mark(at - 1)
            if (k.isNotEmpty() && k != Rich.H1 && k != Rich.H2 && k != Rich.LINE) {
                if (at - 1 - l == k.length) { val t = r.text.removeRange(l, at); put(r.edit(t, 0), TextRange(l)) } else { val add = if (num != null) "${num.groupValues[1].toInt() + 1}. " else if (k == Rich.TICK) Rich.BOX else k; val t = r.text.replaceRange(at, at, add); put(r.edit(t, 0).let { x -> x.copy(st = x.st.mapIndexed { i, q -> if (i in at until at + add.length) 0 else q }) }, TextRange(at + add.length)) }; return } }
        f = n.copy(annotatedString = AnnotatedString(n.text)); set(r) }
    c.style = { k -> if (a < b) set(v.toggle(a, b, k)) else next = mask xor k; runCatching { focus.requestFocus() } }
    c.list = { to -> val now = v.mark(a); val (r, d) = v.marks(a, b, if (now == to) (if (to == Rich.BOX) Rich.TICK else "") else if (to == Rich.BOX && now == Rich.TICK) "" else to); put(r, TextRange(b + d)); runCatching { focus.requestFocus() } }
    c.insert = { s -> val t = v.text.replaceRange(a, b, s); put(v.edit(t, 0), TextRange(a + s.length)); runCatching { focus.requestFocus() } }
    val on = if (a < b) listOf(1, 2, 4, 8, 16).filter { v.has(a, b, it) }.sum() else mask; val mk = v.mark(a); SideEffect { c.on = on; c.mark = mk }
    Column(m) {
        if (tools) RichBar(c, false, Modifier.padding(bottom = 6.dp))
        BasicTextField(f, ::typed, Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = hint }, textStyle = TextStyle(pal.ink, size, fontFamily = Geist, lineHeight = 1.45.em), cursorBrush = SolidColor(pal.ink), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
            visualTransformation = VisualTransformation { t -> TransformedText(if (look.text == t.text) look else t, OffsetMapping.Identity) },
            decorationBox = { inner -> Box((if (box) Modifier.background(pal.soft, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 14.dp) else Modifier).fillMaxWidth().heightIn(min = min)) { if (f.text.isEmpty()) Txt(hint, size, c = pal.mut.copy(alpha = .8f)); inner() } })
    }
}
