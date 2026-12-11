package com.tdtu.studentmanagement.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.tdtu.studentmanagement.util.deviceName
import kotlinx.coroutines.tasks.await

class LoginException(message: String) : Exception(message)

/**
 * All reads/writes of the "users" collection and its "loginHistory" sub-collection.
 */
object UserRepository {

    private val db get() = FirebaseFirestore.getInstance()
    private val users get() = db.collection("users")
    private val auth get() = FirebaseAuth.getInstance()

    private const val SECONDARY_APP = "secondary"
    private const val PREFS = "app_prefs"
    private const val KEY_ADMIN_SEEDED = "admin_seeded"

    // ------------------------------------------------------------------ read

    suspend fun getUser(uid: String): AppUser? {
        val doc = users.document(uid).get().await()
        return if (doc.exists()) AppUser.from(doc) else null
    }

    /** Realtime listener on one user. Passes null when the document is deleted. */
    fun listenUser(
        uid: String,
        onChange: (AppUser?) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        users.document(uid).addSnapshotListener { snap, err ->
            when {
                err != null -> onError(err)
                snap != null -> onChange(if (snap.exists()) AppUser.from(snap) else null)
            }
        }

    /** Realtime listener on all users, sorted by name. */
    fun listenAllUsers(
        onChange: (List<AppUser>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        users.orderBy("name").addSnapshotListener { snap, err ->
            when {
                err != null -> onError(err)
                snap != null -> onChange(snap.documents.map { AppUser.from(it) })
            }
        }

    fun listenLoginHistory(
        uid: String,
        onChange: (List<LoginRecord>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        users.document(uid).collection("loginHistory")
            .orderBy("time", Query.Direction.DESCENDING)
            .limit(200)
            .addSnapshotListener { snap, err ->
                when {
                    err != null -> onError(err)
                    snap != null -> onChange(snap.documents.map { LoginRecord.from(it) })
                }
            }

    // ------------------------------------------------------------------ login

    /**
     * Signs in, checks that the profile exists and is not locked, then writes a login-history record.
     * Throws [LoginException] with a user-friendly message when the account cannot be used.
     */
    suspend fun login(email: String, password: String): AppUser {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: throw LoginException("Login failed. Please try again.")

        var user = getUser(uid)
        if (user == null) {
            if (email.equals(Session.DEFAULT_ADMIN_EMAIL, ignoreCase = true)) {
                // The admin account exists in Authentication but its profile is missing: recreate it.
                users.document(uid).set(defaultAdminProfile()).await()
                user = getUser(uid)
            } else {
                auth.signOut()
                throw LoginException("This account has been removed from the system.")
            }
        }
        if (user == null) {
            auth.signOut()
            throw LoginException("Cannot load your profile. Please try again.")
        }

        if (user.status == UserStatus.LOCKED) {
            addLoginRecord(uid, success = false, note = "Blocked: account is locked")
            auth.signOut()
            throw LoginException("Your account is locked. Please contact the administrator.")
        }

        addLoginRecord(uid, success = true, note = "Login successful")
        return user
    }

    private suspend fun addLoginRecord(uid: String, success: Boolean, note: String) {
        users.document(uid).collection("loginHistory").add(
            mapOf(
                "time" to FieldValue.serverTimestamp(),
                "device" to deviceName(),
                "success" to success,
                "note" to note
            )
        ).await()
    }

    // ------------------------------------------------------------------ admin account

    /**
     * Creates the built-in admin account the first time the app runs, so nobody has to create it by hand.
     * Uses a secondary FirebaseApp so the current session is never touched.
     */
    suspend fun ensureDefaultAdmin(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ADMIN_SEEDED, false)) return

        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp(context))
        try {
            val result = secondaryAuth.createUserWithEmailAndPassword(
                Session.DEFAULT_ADMIN_EMAIL, Session.DEFAULT_ADMIN_PASSWORD
            ).await()
            val uid = result.user!!.uid
            // Write with the secondary app's Firestore: it is signed in as the new admin, so the rules allow it.
            FirebaseFirestore.getInstance(secondaryAuth.app)
                .collection("users").document(uid)
                .set(defaultAdminProfile()).await()
        } catch (e: FirebaseAuthUserCollisionException) {
            // The admin account already exists: nothing to do.
        } finally {
            secondaryAuth.signOut()
        }
        prefs.edit().putBoolean(KEY_ADMIN_SEEDED, true).apply()
    }

    private fun defaultAdminProfile(): Map<String, Any?> =
        AppUser(
            email = Session.DEFAULT_ADMIN_EMAIL,
            name = "Administrator",
            age = 30,
            phone = "0900000000",
            role = Roles.ADMIN,
            status = UserStatus.NORMAL
        ).toMap() + ("createdAt" to FieldValue.serverTimestamp())

    private fun secondaryApp(context: Context): FirebaseApp =
        FirebaseApp.getApps(context).firstOrNull { it.name == SECONDARY_APP }
            ?: FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, SECONDARY_APP)

    // ------------------------------------------------------------------ user management (admin)

    /**
     * Admin creates a new account. Firebase Auth normally signs in the account it creates,
     * which would log the admin out, so the account is created on a secondary FirebaseApp instead.
     */
    suspend fun createUser(context: Context, email: String, password: String, user: AppUser): String {
        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp(context))
        val uid: String
        try {
            val result = secondaryAuth.createUserWithEmailAndPassword(email, password).await()
            uid = result.user!!.uid
        } finally {
            secondaryAuth.signOut()
        }
        // Written by the admin's own session (primary app).
        users.document(uid).set(
            user.copy(email = email).toMap() + ("createdAt" to FieldValue.serverTimestamp())
        ).await()
        return uid
    }

    suspend fun updateUser(uid: String, fields: Map<String, Any>) {
        users.document(uid).update(fields).await()
    }

    suspend fun updateAvatar(uid: String, base64: String) {
        users.document(uid).update("avatarBase64", base64).await()
    }

    /**
     * Deletes the profile and its login history. Without a profile the account can no longer sign in.
     * (Removing the Authentication record of another user needs the Admin SDK / Cloud Functions.)
     */
    suspend fun deleteUser(uid: String) {
        val history = users.document(uid).collection("loginHistory").get().await()
        history.documents.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
        users.document(uid).delete().await()
    }
}