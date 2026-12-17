package com.socialmedia.post.dto;

import java.time.LocalDateTime;

/** Payload of the {@code post-created} topic. */
public record PostCreatedEvent(Long postId, Long userId, String content, String imageUrl, LocalDateTime createdAt) {
}
