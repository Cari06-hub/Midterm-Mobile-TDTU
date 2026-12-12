package com.tdtu.studentmanagement.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.tdtu.studentmanagement.util.Background;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** All reads/writes of the "users" collection and its "loginHistory" sub-collection. */
public final class UserRepository {

    private static final String SECONDARY_APP = "secondary";
    private static final String PREFS = "app_prefs";
    private static final String KEY_ADMIN_SEEDED = "admin_seeded";

    private UserRepository() {
    }

    private static FirebaseFirestore db() {
        return FirebaseFirestore.getInstance();
    }

    private static CollectionReference users() {
        return db().collection("users");
    }

    private static FirebaseAuth auth() {
        return FirebaseAuth.getInstance();
    }

    // ------------------------------------------------------------------ read

    /** Result is null when the user has no profile. */
    public static Task<AppUser> getUser(String uid) {
        return users().document(uid).get().continueWith(task -> {
            DocumentSnapshot doc = task.getResult();
            return doc.exists() ? AppUser.from(doc) : null;
        });
    }

    /** Realtime listener on one user. Passes null when the document is deleted. */
    public static ListenerRegistration listenUser(String uid, Consumer<AppUser> onChange,
                                                  Consumer<Exception> onError) {
        return users().document(uid).addSnapshotListener((snap, err) -> {
            if (err != null) {
                onError.accept(err);
            } else if (snap != null) {
                onChange.accept(snap.exists() ? AppUser.from(snap) : null);
            }
        });
    }

    /** Realtime listener on all users, sorted by name. */
    public static ListenerRegistration listenAllUsers(Consumer<List<AppUser>> onChange,
                                                      Consumer<Exception> onError) {
        return users().orderBy("name").addSnapshotListener((snap, err) -> {
            if (err != null) {
                onError.accept(err);
            } else if (snap != null) {
                List<AppUser> list = new ArrayList<>();
                for (DocumentSnapshot doc : snap.getDocuments()) list.add(AppUser.from(doc));
                onChange.accept(list);
            }
        });
    }

    public static ListenerRegistration listenLoginHistory(String uid,
                                                          Consumer<List<LoginRecord>> onChange,
                                                          Consumer<Exception> onError) {
        return users().document(uid).collection("loginHistory")
                .orderBy("time", Query.Direction.DESCENDING)
                .limit(200)
                .addSnapshotListener((snap, err) -> {
                    if (err != null) {
                        onError.accept(err);
                    } else if (snap != null) {
                        List<LoginRecord> list = new ArrayList<>();
                        for (DocumentSnapshot doc : snap.getDocuments()) list.add(LoginRecord.from(doc));
                        onChange.accept(list);
                    }
                });
    }

    // ------------------------------------------------------------------ login

    /**
     * Signs in, checks that the profile exists and is not locked, then writes a login-history record.
     * Fails with {@link LoginException} (user-friendly message) when the account cannot be used.
     */
    public static Task<AppUser> login(String email, String password) {
        return Background.run(() -> {
            AuthResult result = Background.await(auth().signInWithEmailAndPassword(email, password));
            FirebaseUser firebaseUser = result.getUser();
            if (firebaseUser == null) throw new LoginException("Login failed. Please try again.");
            String uid = firebaseUser.getUid();

            AppUser user = Background.await(getUser(uid));
            if (user == null) {
                if (email.equalsIgnoreCase(Session.DEFAULT_ADMIN_EMAIL)) {
                    // The admin account exists in Authentication but its profile is missing: recreate it.
                    Background.await(users().document(uid).set(defaultAdminProfile()));
                    user = Background.await(getUser(uid));
                } else {
                    auth().signOut();
                    throw new LoginException("This account has been removed from the system.");
                }
            }
            if (user == null) {
                auth().signOut();
                throw new LoginException("Cannot load your profile. Please try again.");
            }

            if (user.isLocked()) {
                Background.await(addLoginRecord(uid, false, "Blocked: account is locked"));
                auth().signOut();
                throw new LoginException("Your account is locked. Please contact the administrator.");
            }

            Background.await(addLoginRecord(uid, true, "Login successful"));
            return user;
        });
    }

    private static Task<Void> addLoginRecord(String uid, boolean success, String note) {
        Map<String, Object> record = new HashMap<>();
        record.put("time", FieldValue.serverTimestamp());
        record.put("device", UiUtil.deviceName());
        record.put("success", success);
        record.put("note", note);
        return users().document(uid).collection("loginHistory").document().set(record);
    }

    // ------------------------------------------------------------------ admin account

    /**
     * Creates the built-in admin account the first time the app runs, so nobody has to create it
     * by hand. Uses a secondary FirebaseApp so the current session is never touched.
     */
    public static Task<Void> ensureDefaultAdmin(Context context) {
        Context app = context.getApplicationContext();
        return Background.run(() -> {
            SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (prefs.getBoolean(KEY_ADMIN_SEEDED, false)) return null;

            FirebaseAuth secondaryAuth = FirebaseAuth.getInstance(secondaryApp(app));
            try {
                AuthResult result = Background.await(secondaryAuth.createUserWithEmailAndPassword(
                        Session.DEFAULT_ADMIN_EMAIL, Session.DEFAULT_ADMIN_PASSWORD));
                String uid = result.getUser().getUid();
                // Written with the secondary app's Firestore: it is signed in as the new admin,
                // so the rules allow it.
                Background.await(FirebaseFirestore.getInstance(secondaryAuth.getApp())
                        .collection("users").document(uid)
                        .set(defaultAdminProfile()));
            } catch (FirebaseAuthUserCollisionException e) {
                // The admin account already exists: nothing to do.
            } finally {
                secondaryAuth.signOut();
            }
            prefs.edit().putBoolean(KEY_ADMIN_SEEDED, true).apply();
            return null;
        });
    }

    private static Map<String, Object> defaultAdminProfile() {
        Map<String, Object> profile = new AppUser(Session.DEFAULT_ADMIN_EMAIL, "Administrator", 30,
                "0900000000", Roles.ADMIN, UserStatus.NORMAL).toMap();
        profile.put("createdAt", FieldValue.serverTimestamp());
        return profile;
    }

    private static FirebaseApp secondaryApp(Context context) {
        for (FirebaseApp app : FirebaseApp.getApps(context)) {
            if (app.getName().equals(SECONDARY_APP)) return app;
        }
        return FirebaseApp.initializeApp(context, FirebaseApp.getInstance().getOptions(), SECONDARY_APP);
    }

    // ------------------------------------------------------------------ user management (admin)

    /**
     * Admin creates a new account. Firebase Auth normally signs in the account it creates,
     * which would log the admin out, so the account is created on a secondary FirebaseApp instead.
     * Result = uid of the new account.
     */
    public static Task<String> createUser(Context context, String email, String password,
                                          String name, int age, String phone, String role,
                                          String status) {
        Context app = context.getApplicationContext();
        return Background.run(() -> {
            FirebaseAuth secondaryAuth = FirebaseAuth.getInstance(secondaryApp(app));
            String uid;
            try {
                AuthResult result = Background.await(
                        secondaryAuth.createUserWithEmailAndPassword(email, password));
                uid = result.getUser().getUid();
            } finally {
                secondaryAuth.signOut();
            }
            // Written by the admin's own session (primary app).
            Map<String, Object> profile = new AppUser(email, name, age, phone, role, status).toMap();
            profile.put("createdAt", FieldValue.serverTimestamp());
            Background.await(users().document(uid).set(profile));
            return uid;
        });
    }

    public static Task<Void> updateUser(String uid, Map<String, Object> fields) {
        return users().document(uid).update(fields);
    }

    public static Task<Void> updateAvatar(String uid, String base64) {
        return users().document(uid).update("avatarBase64", base64);
    }

    /**
     * Deletes the profile and its login history. Without a profile the account can no longer sign in.
     * (Removing the Authentication record of another user needs the Admin SDK / Cloud Functions.)
     */
    public static Task<Void> deleteUser(String uid) {
        return Background.run(() -> {
            List<DocumentSnapshot> history = Background.await(
                    users().document(uid).collection("loginHistory").get()).getDocuments();
            StudentRepository.deleteInBatches(history);
            Background.await(users().document(uid).delete());
            return null;
        });
    }
}
