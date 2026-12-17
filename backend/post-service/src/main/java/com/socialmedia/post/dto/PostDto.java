package com.socialmedia.post.dto;

import java.time.LocalDateTime;

public record PostDto(Long id, Long userId, String content, String imageUrl, LocalDateTime createdAt) {
}
