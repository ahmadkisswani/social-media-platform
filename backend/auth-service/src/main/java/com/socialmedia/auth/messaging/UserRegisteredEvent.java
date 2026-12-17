package com.socialmedia.auth.messaging;

/** Payload of the {@code user-registered} topic. user-service builds the profile from it. */
public record UserRegisteredEvent(Long userId, String username, String email, String fullName) {
}
