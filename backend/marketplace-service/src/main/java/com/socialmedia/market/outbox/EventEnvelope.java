package com.socialmedia.market.outbox;

import java.time.Instant;
import java.util.UUID;

/**
 * The shape of every event on Kafka. {@code eventId} is what consumers use to
 * ignore a message they have already applied.
 */
public record EventEnvelope(UUID eventId, String eventType, Instant occurredAt, int version, Object data) {

    public static final int CURRENT_VERSION = 1;
}
