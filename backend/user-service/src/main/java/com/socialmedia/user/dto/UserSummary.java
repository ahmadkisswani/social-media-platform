package com.socialmedia.user.dto;

/** Minimal public view of a user, used in lists. */
public record UserSummary(Long id, String username, String fullName, String profilePictureUrl) {
}
