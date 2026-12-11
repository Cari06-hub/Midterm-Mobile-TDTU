package com.tdtu.studentmanagement.data

/**
 * Keeps the signed-in user in memory and answers "what is this user allowed to do?".
 * The same permissions are enforced again on the server by firestore.rules.
 */
object Session {
    /** Built-in admin account. It is created automatically on the first launch. */
    const val DEFAULT_ADMIN_EMAIL = "admin@studentapp.com"
    const val DEFAULT_ADMIN_PASSWORD = "admin123"

    @Volatile
    var currentUser: AppUser? = null

    /** Admin: everything. */
    val isAdmin: Boolean
        get() = currentUser?.role == Roles.ADMIN

    /** Admin + manager: every student function (add, edit, delete, import, export, certificates). */
    val canEditStudents: Boolean
        get() = currentUser?.role == Roles.ADMIN || currentUser?.role == Roles.MANAGER

    fun clear() {
        currentUser = null
    }
}