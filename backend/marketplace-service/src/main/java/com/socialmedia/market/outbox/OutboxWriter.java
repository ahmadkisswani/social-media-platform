package com.socialmedia.market.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records an event in the same transaction as the business change. If the
 * transaction rolls back, the event is gone too; if it commits, the relay will
 * send it, even after a crash.
 */
@Component
@RequiredArgsConstructor
public class OutboxWriter {

    private final OutboxStore store;
    private final ObjectMapper objectMapper;

    /**
     * @param key Kafka message key; events with the same key keep their order
     * @return the new event's id
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public UUID append(String topic, String key, String eventType, Object data) {
        UUID eventId = UUID.randomUUID();
        EventEnvelope envelope =
                new EventEnvelope(eventId, eventType, Instant.now(), EventEnvelope.CURRENT_VERSION, data);
        try {
            String payload = objectMapper.writeValueAsString(envelope);
            store.insert(new OutboxRecord(eventId, topic, key, payload), key, eventType);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize " + eventType, e);
        }
        return eventId;
    }
}
