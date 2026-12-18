package com.socialmedia.post.exception;

/** The caller is authenticated but does not own the resource. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
