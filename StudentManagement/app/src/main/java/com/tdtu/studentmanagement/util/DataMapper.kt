package com.tdtu.studentmanagement.util

import com.tdtu.studentmanagement.data.Certificate
import com.tdtu.studentmanagement.data.Student

/** Valid items read from a file, plus one message per row that was skipped or corrected. */
data class ParseResult<T>(val items: List<T>, val warnings: List<String>)

private val NON_ALNUM = Regex("[^a-z0-9]")

/** Finds each column by its header name. Headers are matched without case, spaces or accents. */
private fun buildIndex(header: List<String>, aliases: Map<String, List<String>>): Map<String, Int> {
    val normalized = header.map { TextUtil.normalize(it).replace(NON_ALNUM, "") }
    return aliases.mapNotNull { (key, names) ->
        val index = normalized.indexOfFirst { it in names }
        if (index >= 0) key to index else null
    }.toMap()
}

private fun List<String>.cell(index: Map<String, Int>, key: String): String =
    index[key]?.let { getOrNull(it) }?.trim() ?: ""

/** Converts between Student objects and table rows (CSV / Excel). */
object StudentIO {

    val HEADERS = listOf("StudentID", "FullName", "DOB", "Gender", "Email", "Phone", "Class", "Faculty", "GPA", "Address")

    private val ALIASES = mapOf(
        "studentId" to listOf("studentid", "mssv", "id", "studentcode", "masv", "masosinhvien"),
        "fullName" to listOf("fullname", "name", "hoten", "hovaten", "studentname"),
        "dob" to listOf("dob", "dateofbirth", "birthday", "birthdate", "ngaysinh"),
        "gender" to listOf("gender", "sex", "gioitinh"),
        "email" to listOf("email", "mail"),
        "phone" to listOf("phone", "phonenumber", "sdt", "sodienthoai", "mobile"),
        "className" to listOf("class", "classname", "lop"),
        "faculty" to listOf("faculty", "khoa", "department"),
        "gpa" to listOf("gpa", "diemtb", "dtb"),
        "address" to listOf("address", "diachi")
    )

    fun toRows(students: List<Student>): List<List<Any?>> =
        listOf(HEADERS) + students.map {
            listOf(it.studentId, it.fullName, it.dob, it.gender, it.email, it.phone,
                it.className, it.faculty, it.gpa, it.address)
        }

    fun fromRows(rows: List<List<String>>): ParseResult<Student> {
        if (rows.isEmpty()) return ParseResult(emptyList(), listOf("The file is empty."))
        val index = buildIndex(rows.first(), ALIASES)
        if (index["studentId"] == null || index["fullName"] == null) {
            return ParseResult(
                emptyList(),
                listOf("Columns StudentID and FullName are required. Expected header: ${HEADERS.joinToString(", ")}")
            )
        }

        val items = mutableListOf<Student>()
        val warnings = mutableListOf<String>()
        rows.drop(1).forEachIndexed { i, row ->
            val line = i + 2
            val studentId = row.cell(index, "studentId")
            val fullName = row.cell(index, "fullName")
            if (studentId.isEmpty() || fullName.isEmpty()) {
                warnings.add("Row $line: skipped (missing Student ID or Full Name)")
                return@forEachIndexed
            }

            val dobRaw = row.cell(index, "dob")
            val dob = DateUtil.parseFlexible(dobRaw) ?: run {
                warnings.add("Row $line: invalid date of birth \"$dobRaw\" (left empty)")
                ""
            }

            val gpaRaw = row.cell(index, "gpa").replace(',', '.')
            var gpa = gpaRaw.toDoubleOrNull() ?: 0.0
            if (gpaRaw.isNotEmpty() && gpaRaw.toDoubleOrNull() == null) {
                warnings.add("Row $line: invalid GPA \"$gpaRaw\" (set to 0)")
            }
            if (gpa < 0 || gpa > Student.MAX_GPA) {
                warnings.add("Row $line: GPA $gpa is outside 0–${Student.MAX_GPA} (adjusted)")
                gpa = gpa.coerceIn(0.0, Student.MAX_GPA)
            }

            items.add(
                Student(
                    studentId = studentId,
                    fullName = fullName,
                    dob = dob,
                    gender = normalizeGender(row.cell(index, "gender")),
                    email = row.cell(index, "email"),
                    phone = row.cell(index, "phone"),
                    className = row.cell(index, "className"),
                    faculty = row.cell(index, "faculty"),
                    gpa = gpa,
                    address = row.cell(index, "address")
                )
            )
        }
        return ParseResult(items, warnings)
    }

    private fun normalizeGender(raw: String): String = when (TextUtil.normalize(raw)) {
        "" -> ""
        "male", "m", "nam" -> "Male"
        "female", "f", "nu" -> "Female"
        else -> "Other"
    }
}

/** Converts between Certificate objects and table rows (CSV / Excel). */
object CertificateIO {

    val HEADERS = listOf("Name", "Issuer", "IssueDate", "ExpiryDate", "Result")

    private val ALIASES = mapOf(
        "name" to listOf("name", "certificate", "certificatename", "tenchungchi", "chungchi"),
        "issuer" to listOf("issuer", "organization", "issuedby", "donvicap", "noicap"),
        "issueDate" to listOf("issuedate", "dateissued", "issued", "ngaycap"),
        "expiryDate" to listOf("expirydate", "expiry", "expirationdate", "expires", "ngayhethan"),
        "result" to listOf("result", "score", "grade", "ketqua", "diem")
    )

    fun toRows(list: List<Certificate>): List<List<Any?>> =
        listOf(HEADERS) + list.map { listOf(it.name, it.issuer, it.issueDate, it.expiryDate, it.result) }

    fun fromRows(rows: List<List<String>>): ParseResult<Certificate> {
        if (rows.isEmpty()) return ParseResult(emptyList(), listOf("The file is empty."))
        val index = buildIndex(rows.first(), ALIASES)
        if (index["name"] == null) {
            return ParseResult(
                emptyList(),
                listOf("Column Name is required. Expected header: ${HEADERS.joinToString(", ")}")
            )
        }

        val items = mutableListOf<Certificate>()
        val warnings = mutableListOf<String>()
        rows.drop(1).forEachIndexed { i, row ->
            val line = i + 2
            val name = row.cell(index, "name")
            if (name.isEmpty()) {
                warnings.add("Row $line: skipped (missing certificate name)")
                return@forEachIndexed
            }
            fun date(key: String, label: String): String {
                val raw = row.cell(index, key)
                return DateUtil.parseFlexible(raw) ?: run {
                    warnings.add("Row $line: invalid $label \"$raw\" (left empty)")
                    ""
                }
            }
            items.add(
                Certificate(
                    name = name,
                    issuer = row.cell(index, "issuer"),
                    issueDate = date("issueDate", "issue date"),
                    expiryDate = date("expiryDate", "expiry date"),
                    result = row.cell(index, "result")
                )
            )
        }
        return ParseResult(items, warnings)
    }
}