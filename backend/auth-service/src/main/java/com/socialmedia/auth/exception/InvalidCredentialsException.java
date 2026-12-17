package com.socialmedia.auth.exception;

/** Wrong username/password or an invalid session. Always answered with 401. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
