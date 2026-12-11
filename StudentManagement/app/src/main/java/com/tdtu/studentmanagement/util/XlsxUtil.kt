package com.tdtu.studentmanagement.util

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.floor
import kotlin.text.iterator

/**
 * Minimal Excel (.xlsx) reader and writer without any external library.
 * An .xlsx file is a ZIP archive of XML files (Office Open XML), so java.util.zip and the
 * XmlPullParser built into Android are enough. Apache POI would add ~10 MB to the app.
 */
object XlsxUtil {

    const val MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    // ================================================================= WRITE

    fun write(out: OutputStream, sheetName: String, rows: List<List<Any?>>) {
        val zip = ZipOutputStream(out)
        fun put(name: String, content: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        put("[Content_Types].xml", CONTENT_TYPES)
        put("_rels/.rels", ROOT_RELS)
        put("xl/workbook.xml", workbook(sheetName))
        put("xl/_rels/workbook.xml.rels", WORKBOOK_RELS)
        put("xl/styles.xml", STYLES)
        put("xl/worksheets/sheet1.xml", sheet(rows))
        zip.finish()
        zip.flush()
    }

    private fun sheet(rows: List<List<Any?>>): String {
        val columns = (rows.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols><col min="1" max="$columns" width="22" customWidth="1"/></cols>""")
        sb.append("<sheetData>")
        rows.forEachIndexed { r, row ->
            val rowNumber = r + 1
            sb.append("""<row r="$rowNumber">""")
            row.forEachIndexed { c, value ->
                val ref = columnName(c) + rowNumber
                val style = if (r == 0) """ s="1"""" else ""
                when (value) {
                    null -> Unit
                    is Number -> sb.append("""<c r="$ref"$style><v>$value</v></c>""")
                    else -> sb.append(
                        """<c r="$ref" t="inlineStr"$style><is><t xml:space="preserve">${escape(value.toString())}</t></is></c>"""
                    )
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun workbook(sheetName: String): String {
        val name = escape(sheetName.take(31).replace(Regex("[\\[\\]:*?/\\\\]"), " "))
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" """ +
                """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""" +
                """<sheets><sheet name="$name" sheetId="1" r:id="rId1"/></sheets></workbook>"""
    }

    /** 0 -> A, 25 -> Z, 26 -> AA */
    private fun columnName(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem))
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun escape(s: String): String = buildString {
        s.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\t', '\n', '\r' -> append(ch)
                else -> if (ch.code >= 0x20) append(ch) // drop characters that are invalid in XML
            }
        }
    }

    private const val CONTENT_TYPES =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
                """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
                """<Default Extension="xml" ContentType="application/xml"/>""" +
                """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
                """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
                """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
                """</Types>"""

    private const val ROOT_RELS =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
                """</Relationships>"""

    private const val WORKBOOK_RELS =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>""" +
                """<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""" +
                """</Relationships>"""

    /** Style 0 = normal, style 1 = bold header with a light fill. */
    private const val STYLES =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
                """<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font>""" +
                """<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font></fonts>""" +
                """<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill>""" +
                """<fill><patternFill patternType="solid"><fgColor rgb="FF3949AB"/><bgColor indexed="64"/></patternFill></fill></fills>""" +
                """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
                """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
                """<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
                """<xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/></cellXfs>""" +
                """<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>""" +
                """</styleSheet>"""

    // ================================================================= READ

    /** Returns the cells of the first worksheet as text. */
    fun read(input: InputStream): List<List<String>> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name == "xl/sharedStrings.xml" || name.startsWith("xl/worksheets/sheet")) {
                    entries[name] = zip.readBytes()
                }
                entry = zip.nextEntry
            }
        }
        val shared = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val sheetKey = if (entries.containsKey("xl/worksheets/sheet1.xml")) {
            "xl/worksheets/sheet1.xml"
        } else {
            entries.keys.filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }.minOrNull()
                ?: throw IllegalArgumentException("No worksheet found in this Excel file")
        }
        return parseSheet(entries.getValue(sheetKey), shared)
    }

    private fun newParser(bytes: ByteArray): XmlPullParser =
        Xml.newPullParser().apply { setInput(ByteArrayInputStream(bytes), "UTF-8") }

    private fun XmlPullParser.tag(): String = name.substringAfter(':')

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val parser = newParser(bytes)
        val list = mutableListOf<String>()
        var current: StringBuilder? = null
        var inText = false
        var inPhonetic = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.tag()) {
                    "si" -> current = StringBuilder()
                    "t" -> inText = true
                    "rPh" -> inPhonetic = true
                }
                XmlPullParser.END_TAG -> when (parser.tag()) {
                    "si" -> { list.add(current?.toString().orEmpty()); current = null }
                    "t" -> inText = false
                    "rPh" -> inPhonetic = false
                }
                XmlPullParser.TEXT -> if (inText && !inPhonetic) current?.append(parser.text)
            }
            event = parser.next()
        }
        return list
    }

    private fun parseSheet(bytes: ByteArray, shared: List<String>): List<List<String>> {
        val parser = newParser(bytes)
        val rows = sortedMapOf<Int, MutableMap<Int, String>>()
        var currentRow: MutableMap<Int, String>? = null
        var rowIndex = -1
        var nextCol = 0
        var colIndex = 0
        var cellType = ""
        val value = StringBuilder()
        var inValue = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.tag()) {
                    "row" -> {
                        rowIndex = parser.getAttributeValue(null, "r")?.toIntOrNull()?.minus(1) ?: (rowIndex + 1)
                        currentRow = mutableMapOf()
                        nextCol = 0
                    }
                    "c" -> {
                        colIndex = parser.getAttributeValue(null, "r")?.let { columnIndex(it) } ?: nextCol
                        cellType = parser.getAttributeValue(null, "t") ?: ""
                        value.clear()
                    }
                    "v", "t" -> inValue = true
                }
                XmlPullParser.TEXT -> if (inValue) value.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.tag()) {
                    "v", "t" -> inValue = false
                    "c" -> {
                        val raw = value.toString()
                        val text = when (cellType) {
                            "s" -> raw.trim().toIntOrNull()?.let { shared.getOrNull(it) } ?: ""
                            "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
                            "inlineStr", "str", "e" -> raw
                            else -> cleanNumber(raw)
                        }
                        currentRow?.put(colIndex, text)
                        nextCol = colIndex + 1
                    }
                    "row" -> {
                        currentRow?.let { rows[rowIndex] = it }
                        currentRow = null
                    }
                }
            }
            event = parser.next()
        }

        return rows.values.map { cells ->
            val width = (cells.keys.maxOrNull() ?: -1) + 1
            List(width) { cells[it] ?: "" }
        }.filter { r -> r.any { it.isNotBlank() } }
    }

    /** "C12" -> 2 */
    private fun columnIndex(ref: String): Int {
        var n = 0
        for (ch in ref) {
            if (ch.isLetter()) n = n * 26 + (ch.uppercaseChar() - 'A' + 1) else break
        }
        return n - 1
    }

    /** "52400119.0" -> "52400119", "3.5" -> "3.5" */
    private fun cleanNumber(raw: String): String {
        val trimmed = raw.trim()
        val d = trimmed.toDoubleOrNull() ?: return trimmed
        return if (d == floor(d) && abs(d) < 1e15) {
            d.toLong().toString()
        } else {
            try {
                BigDecimal(trimmed).stripTrailingZeros().toPlainString()
            } catch (e: NumberFormatException) {
                trimmed
            }
        }
    }
}