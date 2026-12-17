package com.socialmedia.user.dto;

/** Payload of the {@code user-followed} topic. */
public record UserFollowedEvent(Long followerId, Long followedId) {
}
