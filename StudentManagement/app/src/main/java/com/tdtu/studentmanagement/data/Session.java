package com.tdtu.studentmanagement.data;

/**
 * Keeps the signed-in user in memory and answers "what is this user allowed to do?".
 * The same permissions are enforced again on the server by firestore.rules.
 */
public final class Session {

    /** Built-in admin account. It is created automatically on the first launch. */
    public static final String DEFAULT_ADMIN_EMAIL = "admin@studentapp.com";
    public static final String DEFAULT_ADMIN_PASSWORD = "admin123";

    private static volatile AppUser currentUser;

    private Session() {
    }

    public static AppUser getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(AppUser user) {
        currentUser = user;
    }

    /** Admin: everything. */
    public static boolean isAdmin() {
        AppUser user = currentUser;
        return user != null && Roles.ADMIN.equals(user.getRole());
    }

    /** Admin + manager: every student function (add, edit, delete, import, export, certificates). */
    public static boolean canEditStudents() {
        AppUser user = currentUser;
        return user != null
                && (Roles.ADMIN.equals(user.getRole()) || Roles.MANAGER.equals(user.getRole()));
    }

    public static void clear() {
        currentUser = null;
    }
}
