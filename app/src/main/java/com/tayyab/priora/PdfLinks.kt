package com.tayyab.priora

/** A place on the first page that opens [to], measured in points from the top left. */
class Spot(val l: Float, val t: Float, val r: Float, val b: Float, val to: String)

/** The phone can draw a PDF but not put links in it. They are added at the end of the file, the way the PDF format allows for later changes. */
fun pdfLinks(pdf: ByteArray, high: Float, spots: List<Spot>): ByteArray { val s = String(pdf, Charsets.ISO_8859_1); val start = Regex("startxref\\s+(\\d+)").findAll(s).last().groupValues[1]; val tail = s.substring(s.lastIndexOf("trailer")); val size = Regex("/Size\\s+(\\d+)").find(tail)!!.groupValues[1].toInt(); val root = Regex("/Root\\s+(\\d+)\\s+(\\d+)\\s+R").find(tail)!!
    fun obj(n: Int): String { val m = Regex("(?:^|[\\r\\n])$n 0 obj").findAll(s).last(); val a = m.range.last + 1; return s.substring(a, s.indexOf("endobj", a)).trim() }
    fun kid(d: String) = Regex("/Kids\\s*\\[\\s*(\\d+)").find(d)?.groupValues?.get(1)?.toInt()
    var page = Regex("/Pages\\s+(\\d+)").find(obj(root.groupValues[1].toInt()))!!.groupValues[1].toInt(); while (true) page = kid(obj(page)) ?: break
    val d = obj(page); val o = StringBuilder("\n"); val at = pdf.size + 1
    // Brackets and backslashes would end the address early.
    fun esc(x: String) = x.filter { it.code in 33..126 }.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
    val list = spots.joinToString(" ") { "<</Type/Annot/Subtype/Link/Border[0 0 0]/Rect[${it.l} ${high - it.b} ${it.r} ${high - it.t}]/A<</S/URI/URI(${esc(it.to)})>>>>" }
    o.append("$page 0 obj\n<</Annots[$list]").append(d.substring(d.indexOf("<<") + 2)).append("\nendobj\n"); val x = pdf.size + o.length
    o.append("xref\n$page 1\n${at.toString().padStart(10, '0')} 00000 n \ntrailer\n<</Size $size/Root ${root.groupValues[1]} ${root.groupValues[2]} R/Prev $start>>\nstartxref\n$x\n%%EOF\n")
    return pdf + o.toString().toByteArray(Charsets.ISO_8859_1) }
