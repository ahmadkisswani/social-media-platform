package com.socialmedia.post.dto;

/** Payload of the {@code post-liked} topic. {@code authorId} is who should hear about it. */
public record PostLikedEvent(Long postId, Long authorId, Long likerId) {
}
