package com.socialmedia.market.chat;

import java.time.OffsetDateTime;

/** A buyer-seller conversation about one listing, from the caller's point of view. */
public record ConversationDto(
        Long id,
        Long listingId,
        String listingTitle,
        Person with,
        Role myRole,
        LastMessage lastMessage,
        boolean unread) {

    public enum Role { buyer, seller }

    public record Person(Long id, String name) {
    }

    public record LastMessage(String body, boolean fromMe, OffsetDateTime at) {
    }
}
