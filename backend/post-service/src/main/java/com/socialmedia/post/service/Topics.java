package com.socialmedia.post.service;

/** Topics post-service publishes to, with the event type each one carries. */
public final class Topics {

    public static final String POST_CREATED = "post-created";
    public static final String POST_DELETED = "post-deleted";
    public static final String POST_LIKED = "post-liked";
    public static final String COMMENT_ADDED = "comment-added";

    private Topics() {
    }
}
