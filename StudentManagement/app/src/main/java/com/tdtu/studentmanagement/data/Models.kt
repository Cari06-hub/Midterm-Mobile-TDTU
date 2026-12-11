package com.tdtu.studentmanagement.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

/** The three roles of the system. Stored in Firestore as lowercase strings. */
object Roles {
    const val ADMIN = "admin"
    const val MANAGER = "manager"
    const val EMPLOYEE = "employee"

    fun label(role: String): String = role.replaceFirstChar { it.uppercase() }
}

object UserStatus {
    const val NORMAL = "Normal"
    const val LOCKED = "Locked"
}

/** Document: users/{uid} */
data class AppUser(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val age: Int = 0,
    val phone: String = "",
    val role: String = Roles.EMPLOYEE,
    val status: String = UserStatus.NORMAL,
    val avatarBase64: String = "",
    val createdAt: Timestamp? = null
) {
    /** Fields written to Firestore (uid is the document id, so it is not stored). */
    fun toMap(): Map<String, Any?> = mapOf(
        "email" to email,
        "name" to name,
        "age" to age,
        "phone" to phone,
        "role" to role,
        "status" to status,
        "avatarBase64" to avatarBase64
    )

    companion object {
        fun from(doc: DocumentSnapshot) = AppUser(
            uid = doc.id,
            email = doc.getString("email") ?: "",
            name = doc.getString("name") ?: "",
            age = (doc.getLong("age") ?: 0L).toInt(),
            phone = doc.getString("phone") ?: "",
            role = doc.getString("role") ?: Roles.EMPLOYEE,
            status = doc.getString("status") ?: UserStatus.NORMAL,
            avatarBase64 = doc.getString("avatarBase64") ?: "",
            createdAt = doc.getTimestamp("createdAt")
        )
    }
}

/** Document: users/{uid}/loginHistory/{autoId} */
data class LoginRecord(
    val id: String = "",
    val time: Timestamp? = null,
    val device: String = "",
    val success: Boolean = true,
    val note: String = ""
) {
    companion object {
        fun from(doc: DocumentSnapshot) = LoginRecord(
            id = doc.id,
            time = doc.getTimestamp("time"),
            device = doc.getString("device") ?: "",
            success = doc.getBoolean("success") ?: true,
            note = doc.getString("note") ?: ""
        )
    }
}

/** Document: students/{autoId}. Dates are stored as "yyyy-MM-dd" so they sort correctly. */
data class Student(
    val id: String = "",
    val studentId: String = "",
    val fullName: String = "",
    val dob: String = "",
    val gender: String = "",
    val email: String = "",
    val phone: String = "",
    val className: String = "",
    val faculty: String = "",
    val gpa: Double = 0.0,
    val address: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "studentId" to studentId,
        "fullName" to fullName,
        "dob" to dob,
        "gender" to gender,
        "email" to email,
        "phone" to phone,
        "className" to className,
        "faculty" to faculty,
        "gpa" to gpa,
        "address" to address
    )

    companion object {
        /** GPA scale used by the app. Change to 10.0 if your faculty uses the 10-point scale. */
        const val MAX_GPA = 4.0
        val GENDERS = listOf("Male", "Female", "Other")

        fun from(doc: DocumentSnapshot) = Student(
            id = doc.id,
            studentId = doc.getString("studentId") ?: "",
            fullName = doc.getString("fullName") ?: "",
            dob = doc.getString("dob") ?: "",
            gender = doc.getString("gender") ?: "",
            email = doc.getString("email") ?: "",
            phone = doc.getString("phone") ?: "",
            className = doc.getString("className") ?: "",
            faculty = doc.getString("faculty") ?: "",
            gpa = doc.getDouble("gpa") ?: 0.0,
            address = doc.getString("address") ?: "",
            createdAt = doc.getTimestamp("createdAt"),
            updatedAt = doc.getTimestamp("updatedAt")
        )
    }
}

/** Document: students/{studentDocId}/certificates/{autoId} */
data class Certificate(
    val id: String = "",
    val name: String = "",
    val issuer: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val result: String = ""
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "name" to name,
        "issuer" to issuer,
        "issueDate" to issueDate,
        "expiryDate" to expiryDate,
        "result" to result
    )

    companion object {
        fun from(doc: DocumentSnapshot) = Certificate(
            id = doc.id,
            name = doc.getString("name") ?: "",
            issuer = doc.getString("issuer") ?: "",
            issueDate = doc.getString("issueDate") ?: "",
            expiryDate = doc.getString("expiryDate") ?: "",
            result = doc.getString("result") ?: ""
        )
    }
}