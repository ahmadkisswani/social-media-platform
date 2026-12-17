package com.socialmedia.feed.dto;

import com.socialmedia.feed.exception.InvalidEventException;
import java.time.LocalDateTime;

/**
 * Payload of the {@code post-created} topic, published by post-service.
 */
public record PostCreatedEvent(
        Long postId,
        Long userId,
        String content,
        String imageUrl,
        LocalDateTime createdAt) {

    /**
     * Rejects events that can never be processed. These go straight to the
     * dead-letter topic instead of being retried.
     */
    public void validate() {
        if (postId == null || userId == null || content == null || createdAt == null) {
            throw new InvalidEventException("post-created event is missing required fields: " + this);
        }
    }
}
