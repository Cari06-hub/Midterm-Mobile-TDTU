package com.tdtu.studentmanagement.data;

/** The three roles of the system. Stored in Firestore as lowercase strings. */
public final class Roles {

    public static final String ADMIN = "admin";
    public static final String MANAGER = "manager";
    public static final String EMPLOYEE = "employee";

    private Roles() {
    }

    /** "manager" -> "Manager" */
    public static String label(String role) {
        if (role == null || role.isEmpty()) return "";
        return Character.toUpperCase(role.charAt(0)) + role.substring(1);
    }
}
