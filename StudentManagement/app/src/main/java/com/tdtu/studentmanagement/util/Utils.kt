package com.tdtu.studentmanagement.util

import android.app.DatePickerDialog
import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.firebase.Timestamp
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.Roles
import com.tdtu.studentmanagement.data.UserStatus
import java.text.Normalizer
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.text.Collator

fun Context.toast(message: String) =
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

fun View.visible(show: Boolean) {
    visibility = if (show) View.VISIBLE else View.GONE
}

fun deviceName(): String =
    "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})"

fun formatGpa(gpa: Double): String = String.format(Locale.US, "%.2f", gpa)

/** Coloured label for a role (admin / manager / employee). */
fun TextView.showRole(role: String) {
    text = Roles.label(role)
    val color = when (role) {
        Roles.ADMIN -> R.color.role_admin
        Roles.MANAGER -> R.color.role_manager
        else -> R.color.role_employee
    }
    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, color))
}

/** Coloured label for a status (Normal / Locked). */
fun TextView.showStatus(status: String) {
    text = status
    val color = if (status == UserStatus.LOCKED) R.color.danger else R.color.success
    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, color))
}

object TextUtil {
    /** Vietnamese alphabet order: a < ă < â < b ... d < đ ... (accents taken into account). */
    private val viCollator: Collator =
        Collator.getInstance(Locale.forLanguageTag("vi-VN")).apply { strength = Collator.SECONDARY }

    /** Given name = last word: "Nguyễn Văn An" -> "An". */
    fun givenName(name: String): String = name.trim().substringAfterLast(' ')

    /** Vietnamese name order: by given name first, then by the full name (family + middle name). */
    val vietnameseNameComparator: Comparator<String> = Comparator { a, b ->
        val byGiven = viCollator.compare(givenName(a), givenName(b))
        if (byGiven != 0) byGiven else viCollator.compare(a.trim(), b.trim())
    }

    /** Lower case, no Vietnamese accents: "Nguyễn Đức" -> "nguyen duc". Used for searching. */
    fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace('đ', 'd').replace('Đ', 'D')
            .lowercase(Locale.ROOT)
            .trim()

    /** "Nguyen Van An" -> "NA" */
    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
        }
    }
}

/** Dates are stored as ISO "yyyy-MM-dd" and shown as "dd/MM/yyyy". */
object DateUtil {
    private const val ISO = "yyyy-MM-dd"
    private const val DISPLAY = "dd/MM/yyyy"

    private fun fmt(pattern: String) = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }

    fun todayIso(): String = fmt(ISO).format(Date())

    fun isoToDisplay(iso: String): String {
        if (iso.isBlank()) return ""
        return try {
            fmt(DISPLAY).format(fmt(ISO).parse(iso)!!)
        } catch (e: Exception) {
            iso
        }
    }

    fun formatTimestamp(ts: Timestamp?): String =
        if (ts == null) "—" else SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(ts.toDate())

    /**
     * Parses a date coming from an imported file. Accepts yyyy-MM-dd, dd/MM/yyyy, dd-MM-yyyy,
     * MM/dd/yyyy and Excel serial numbers (e.g. 38000). Returns "" for an empty cell, null if invalid.
     */
    fun parseFlexible(raw: String): String? {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        s.toDoubleOrNull()?.let { serial ->
            if (serial in 1000.0..100000.0) {
                val millis = ((serial - 25569) * 86_400_000L).toLong()
                return SimpleDateFormat(ISO, Locale.US)
                    .apply { timeZone = TimeZone.getTimeZone("UTC") }
                    .format(Date(millis))
            }
            return null
        }
        for (pattern in listOf(ISO, "dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd", "MM/dd/yyyy")) {
            try {
                val date = fmt(pattern).parse(s)
                if (date != null) return fmt(ISO).format(date)
            } catch (_: ParseException) {
            }
        }
        return null
    }

    /** Shows a date picker and returns the picked date as ISO. */
    fun pickDate(context: Context, currentIso: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        if (currentIso.isNotBlank()) {
            try {
                cal.time = fmt(ISO).parse(currentIso)!!
            } catch (_: Exception) {
            }
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}