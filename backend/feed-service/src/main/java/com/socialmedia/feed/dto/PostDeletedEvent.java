package com.socialmedia.feed.dto;

import com.socialmedia.feed.exception.InvalidEventException;

/** Payload of the {@code post-deleted} topic, published by post-service. */
public record PostDeletedEvent(Long postId, Long userId) {

    public void validate() {
        if (postId == null) {
            throw new InvalidEventException("post-deleted event has no postId: " + this);
        }
    }
}
