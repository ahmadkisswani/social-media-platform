package com.socialmedia.auth.exception;

/** Username or email already taken. Answered with 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
