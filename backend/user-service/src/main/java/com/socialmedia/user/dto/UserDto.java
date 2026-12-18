package com.socialmedia.user.dto;

import java.time.LocalDateTime;

/**
 * Public profile. Email is only included for the owner ({@code GET /api/v1/users/me}).
 */
public record UserDto(
        Long id,
        String username,
        String email,
        String fullName,
        String bio,
        String profilePictureUrl,
        long followersCount,
        long followingCount,
        boolean isFollowing,
        LocalDateTime createdAt) {
}
