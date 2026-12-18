package com.socialmedia.notification.messaging;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Remembers which events this service has applied, so a redelivered message
 * changes nothing. The marker is written in the same transaction as the effect:
 * either both are saved, or neither is and the retry applies it again.
 */
@Component
@RequiredArgsConstructor
public class ProcessedEvents {

    private final JdbcTemplate jdbcTemplate;

    /** @return true the first time this event is seen, false for a duplicate */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean markProcessed(UUID eventId, String eventType) {
        return jdbcTemplate.update("""
                INSERT INTO processed_events (event_id, event_type) VALUES (?, ?)
                ON CONFLICT (event_id) DO NOTHING
                """, eventId, eventType) == 1;
    }

    /** Cheap check before expensive work (it does not lock; {@link #markProcessed} decides). */
    public boolean alreadyProcessed(UUID eventId) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM processed_events WHERE event_id = ?)", Boolean.class, eventId);
        return Boolean.TRUE.equals(exists);
    }
}
