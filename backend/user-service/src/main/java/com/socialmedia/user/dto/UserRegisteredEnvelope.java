package com.socialmedia.user.dto;

import java.time.Instant;
import java.util.UUID;

/** A {@code user-registered} message: the event envelope around {@link UserRegisteredEvent}. */
public record UserRegisteredEnvelope(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        Integer version,
        UserRegisteredEvent data) {
}
