package com.socialmedia.post.dto;

import java.time.LocalDateTime;

public record CommentDto(Long id, Long postId, Long userId, String content, LocalDateTime createdAt) {
}
