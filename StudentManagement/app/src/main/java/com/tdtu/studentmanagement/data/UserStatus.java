package com.tdtu.studentmanagement.data;

/** Status of a user account. A locked account cannot sign in. */
public final class UserStatus {

    public static final String NORMAL = "Normal";
    public static final String LOCKED = "Locked";

    private UserStatus() {
    }
}
