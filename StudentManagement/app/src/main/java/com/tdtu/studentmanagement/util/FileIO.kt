package com.tdtu.studentmanagement.util

import android.content.Context
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

enum class FileFormat(val mime: String, val extension: String, val label: String) {
    CSV("text/csv", "csv", "CSV (.csv)"),
    XLSX(XlsxUtil.MIME, "xlsx", "Excel (.xlsx)")
}

/** Reads/writes tables (list of rows) from/to a file chosen with the system file picker. */
object FileIO {

    /** MIME types accepted by the "open file" picker. */
    val IMPORT_MIME_TYPES = arrayOf(
        "text/csv", "text/comma-separated-values", "text/plain", "application/csv",
        XlsxUtil.MIME, "application/vnd.ms-excel", "application/octet-stream"
    )

    /** The format is detected from the content: an .xlsx file is a ZIP archive and starts with "PK". */
    fun readRows(context: Context, uri: Uri): List<List<String>> {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("Cannot open the selected file")
        return when {
            bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() ->
                XlsxUtil.read(ByteArrayInputStream(bytes))
            bytes.size >= 2 && bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() ->
                throw IOException("Old Excel 97-2003 (.xls) files are not supported. Save the file as .xlsx or .csv.")
            else -> CsvUtil.parse(bytes.toString(Charsets.UTF_8))
        }
    }

    fun writeRows(context: Context, uri: Uri, format: FileFormat, sheetName: String, rows: List<List<Any?>>) {
        val out = context.contentResolver.openOutputStream(uri)
            ?: throw IOException("Cannot create the file")
        out.use { stream ->
            when (format) {
                FileFormat.CSV -> {
                    // UTF-8 BOM so that Excel shows Vietnamese characters correctly.
                    stream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                    val text = CsvUtil.write(rows.map { row -> row.map { cellToString(it) } })
                    stream.write(text.toByteArray(Charsets.UTF_8))
                }
                FileFormat.XLSX -> XlsxUtil.write(stream, sheetName, rows)
            }
        }
    }

    /** Suggested file name, e.g. "students_20231115_0930.xlsx". */
    fun fileName(prefix: String, format: FileFormat): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "${prefix}_$stamp.${format.extension}"
    }

    private fun cellToString(value: Any?): String = when (value) {
        null -> ""
        is Double -> if (value == floor(value)) value.toLong().toString() else value.toString()
        else -> value.toString()
    }
}