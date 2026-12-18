package com.socialmedia.post.dto;

import java.time.LocalDateTime;

/**
 * A post as the caller sees it: counters, whether the caller liked it, and when it was edited.
 */
public record PostDto(
        Long id,
        Long userId,
        String content,
        String imageUrl,
        LocalDateTime createdAt,
        LocalDateTime editedAt,
        int likeCount,
        int commentCount,
        boolean likedByMe) {
}
