package com.socialmedia.feed.dto;

import com.socialmedia.feed.exception.InvalidEventException;
import java.time.Instant;
import java.util.UUID;

/** A {@code post-deleted} message: the event envelope around {@link PostDeletedEvent}. */
public record PostDeletedEnvelope(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        Integer version,
        PostDeletedEvent data) {

    /** Malformed messages are not retried; they go straight to the dead-letter topic. */
    public void validate() {
        if (eventId == null || data == null) {
            throw new InvalidEventException("post-deleted message has no eventId or data: " + this);
        }
        data.validate();
    }
}
