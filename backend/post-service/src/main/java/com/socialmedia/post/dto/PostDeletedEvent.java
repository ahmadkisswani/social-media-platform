package com.socialmedia.post.dto;

/** Payload of the {@code post-deleted} topic. */
public record PostDeletedEvent(Long postId, Long userId) {
}
