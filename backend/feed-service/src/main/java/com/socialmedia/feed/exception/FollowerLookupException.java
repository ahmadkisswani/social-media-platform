package com.socialmedia.feed.exception;

/**
 * user-service could not return the follower list. Usually temporary, so the
 * Kafka error handler retries the event.
 */
public class FollowerLookupException extends RuntimeException {

    public FollowerLookupException(String message, Throwable cause) {
        super(message, cause);
    }
}
