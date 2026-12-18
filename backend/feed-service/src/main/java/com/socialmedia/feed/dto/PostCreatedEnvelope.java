package com.socialmedia.feed.dto;

import com.socialmedia.feed.exception.InvalidEventException;
import java.time.Instant;
import java.util.UUID;

/** A {@code post-created} message: the event envelope around {@link PostCreatedEvent}. */
public record PostCreatedEnvelope(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        Integer version,
        PostCreatedEvent data) {

    /** Malformed messages are not retried; they go straight to the dead-letter topic. */
    public void validate() {
        if (eventId == null || data == null) {
            throw new InvalidEventException("post-created message has no eventId or data: " + this);
        }
        data.validate();
    }
}
