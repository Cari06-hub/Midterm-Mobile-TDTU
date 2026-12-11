package com.tdtu.studentmanagement.data;

/** Thrown when an account cannot be used; the message is shown to the user as it is. */
public class LoginException extends Exception {

    public LoginException(String message) {
        super(message);
    }
}
