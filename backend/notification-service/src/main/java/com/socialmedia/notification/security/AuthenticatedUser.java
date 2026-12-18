package com.socialmedia.notification.security;

/**
 * The caller, taken from a verified JWT. Inject it with
 * {@code @AuthenticationPrincipal AuthenticatedUser me}. Never read the caller from request parameters.
 */
public record AuthenticatedUser(Long id, String username) {
}
