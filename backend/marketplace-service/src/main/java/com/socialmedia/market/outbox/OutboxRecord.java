package com.socialmedia.market.outbox;

import java.util.UUID;

/** One row of {@code outbox_events}, as the relay needs it. */
public record OutboxRecord(UUID id, String topic, String messageKey, String payload) {
}
