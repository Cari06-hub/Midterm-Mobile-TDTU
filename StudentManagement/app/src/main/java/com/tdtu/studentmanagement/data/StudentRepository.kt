package com.tdtu.studentmanagement.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.tdtu.studentmanagement.util.TextUtil
import kotlinx.coroutines.tasks.await

/** Sort options. Sorting is done by Firestore itself with orderBy(). */
enum class SortOption(val field: String, val descending: Boolean, val label: String) {
    NAME_ASC("fullName", false, "Name (A → Z)"),
    NAME_DESC("fullName", true, "Name (Z → A)"),
    ID_ASC("studentId", false, "Student ID (ascending)"),
    ID_DESC("studentId", true, "Student ID (descending)"),
    GPA_DESC("gpa", true, "GPA (high → low)"),
    GPA_ASC("gpa", false, "GPA (low → high)"),
    DOB_ASC("dob", false, "Date of birth (oldest first)"),
    DOB_DESC("dob", true, "Date of birth (youngest first)"),
    NEWEST("createdAt", true, "Recently added")
}

/**
 * Multi-criteria search. Firestore has no full-text search and needs a composite index for every
 * combination of filters, so the criteria are applied to the realtime list on the device.
 */
data class StudentFilter(
    val keyword: String = "",
    val className: String = "",
    val faculty: String = "",
    val gender: String = "",
    val gpaMin: Double? = null,
    val gpaMax: Double? = null
) {
    /** Number of criteria set in the filter dialog (the keyword is not counted). */
    val activeCount: Int
        get() = listOf(className.isNotEmpty(), faculty.isNotEmpty(), gender.isNotEmpty(),
            gpaMin != null, gpaMax != null).count { it }

    fun matches(s: Student): Boolean {
        if (keyword.isNotBlank()) {
            val k = TextUtil.normalize(keyword)
            val haystack = listOf(s.fullName, s.studentId, s.email, s.phone, s.className)
                .joinToString(" ") { TextUtil.normalize(it) }
            if (!haystack.contains(k)) return false
        }
        if (className.isNotEmpty() && !s.className.equals(className, ignoreCase = true)) return false
        if (faculty.isNotEmpty() && !s.faculty.equals(faculty, ignoreCase = true)) return false
        if (gender.isNotEmpty() && !s.gender.equals(gender, ignoreCase = true)) return false
        if (gpaMin != null && s.gpa < gpaMin) return false
        if (gpaMax != null && s.gpa > gpaMax) return false
        return true
    }
}

data class ImportSummary(val added: Int, val updated: Int)

/**
 * All reads/writes of the "students" collection and the "certificates" sub-collection.
 */
object StudentRepository {

    private val db get() = FirebaseFirestore.getInstance()
    private val students get() = db.collection("students")
    private fun certificates(studentDocId: String) =
        students.document(studentDocId).collection("certificates")

    // ------------------------------------------------------------------ students

    fun listenStudents(
        sort: SortOption,
        onChange: (List<Student>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        val direction = if (sort.descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING
        return students.orderBy(sort.field, direction).addSnapshotListener { snap, err ->
            when {
                err != null -> onError(err)
                snap != null -> onChange(snap.documents.map { Student.from(it) })
            }
        }
    }

    fun listenStudent(
        docId: String,
        onChange: (Student?) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        students.document(docId).addSnapshotListener { snap, err ->
            when {
                err != null -> onError(err)
                snap != null -> onChange(if (snap.exists()) Student.from(snap) else null)
            }
        }

    suspend fun getStudent(docId: String): Student? {
        val doc = students.document(docId).get().await()
        return if (doc.exists()) Student.from(doc) else null
    }

    /** Student ID must be unique. [exceptDocId] is the student being edited. */
    suspend fun isStudentIdTaken(studentId: String, exceptDocId: String?): Boolean {
        val snap = students.whereEqualTo("studentId", studentId).get().await()
        return snap.documents.any { it.id != exceptDocId }
    }

    suspend fun addStudent(student: Student): String {
        val ref = students.document()
        ref.set(
            student.toMap() + mapOf(
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        return ref.id
    }

    suspend fun updateStudent(docId: String, student: Student) {
        students.document(docId).set(
            student.toMap() + ("updatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge()
        ).await()
    }

    /** Deletes the student together with all of its certificates. */
    suspend fun deleteStudent(docId: String) {
        val certs = certificates(docId).get().await()
        certs.documents.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
        students.document(docId).delete().await()
    }

    /**
     * Import: a row whose Student ID already exists updates that student, otherwise a new student is added.
     * Uses batched writes (max 500 operations per batch).
     */
    suspend fun importStudents(list: List<Student>): ImportSummary {
        val existing = students.get().await().documents
            .associate { (it.getString("studentId") ?: "") to it.id }
        val unique = list.associateBy { it.studentId }.values // the last row wins for duplicated IDs
        var added = 0
        var updated = 0
        unique.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { s ->
                val docId = existing[s.studentId]
                if (docId != null) {
                    batch.set(
                        students.document(docId),
                        s.toMap() + ("updatedAt" to FieldValue.serverTimestamp()),
                        SetOptions.merge()
                    )
                    updated++
                } else {
                    batch.set(
                        students.document(),
                        s.toMap() + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    added++
                }
            }
            batch.commit().await()
        }
        return ImportSummary(added, updated)
    }

    // ------------------------------------------------------------------ certificates

    fun listenCertificates(
        studentDocId: String,
        onChange: (List<Certificate>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        certificates(studentDocId)
            .orderBy("issueDate", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                when {
                    err != null -> onError(err)
                    snap != null -> onChange(snap.documents.map { Certificate.from(it) })
                }
            }

    suspend fun addCertificate(studentDocId: String, c: Certificate) {
        certificates(studentDocId).add(c.toMap() + ("createdAt" to FieldValue.serverTimestamp())).await()
    }

    suspend fun updateCertificate(studentDocId: String, c: Certificate) {
        certificates(studentDocId).document(c.id).set(c.toMap(), SetOptions.merge()).await()
    }

    suspend fun deleteCertificate(studentDocId: String, certId: String) {
        certificates(studentDocId).document(certId).delete().await()
    }

    suspend fun importCertificates(studentDocId: String, list: List<Certificate>): Int {
        list.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { c ->
                batch.set(
                    certificates(studentDocId).document(),
                    c.toMap() + ("createdAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }
        return list.size
    }
}