package com.socialmedia.notification.exception;

/**
 * An event that is malformed and will never succeed. Not retried.
 */
public class InvalidEventException extends RuntimeException {

    public InvalidEventException(String message) {
        super(message);
    }
}
