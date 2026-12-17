package com.socialmedia.user.dto;

/** Payload of the {@code user-registered} topic, published by auth-service. */
public record UserRegisteredEvent(Long userId, String username, String email, String fullName) {
}
