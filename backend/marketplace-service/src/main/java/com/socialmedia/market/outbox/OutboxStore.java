package com.socialmedia.market.outbox;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * SQL for the outbox table. Plain JDBC on purpose: it joins the caller's JPA
 * transaction and keeps the outbox out of the entity model.
 */
@Repository
@RequiredArgsConstructor
public class OutboxStore {

    private final JdbcTemplate jdbcTemplate;

    public void insert(OutboxRecord record, String aggregateId, String eventType) {
        jdbcTemplate.update("""
                INSERT INTO outbox_events (id, aggregate_id, event_type, topic, message_key, payload)
                VALUES (?, ?, ?, ?, ?, ?)
                """, record.id(), aggregateId, eventType, record.topic(), record.messageKey(), record.payload());
    }

    /**
     * Oldest unsent events, locked for this transaction. {@code SKIP LOCKED} lets
     * several service instances relay in parallel without sending the same row twice.
     */
    public List<OutboxRecord> lockUnsent(int limit) {
        return jdbcTemplate.query("""
                SELECT id, topic, message_key, payload
                  FROM outbox_events
                 WHERE sent_at IS NULL
                 ORDER BY created_at
                 LIMIT ?
                   FOR UPDATE SKIP LOCKED
                """, (rs, i) -> new OutboxRecord(
                rs.getObject("id", UUID.class),
                rs.getString("topic"),
                rs.getString("message_key"),
                rs.getString("payload")), limit);
    }

    public void markSent(UUID id) {
        jdbcTemplate.update("UPDATE outbox_events SET sent_at = now() WHERE id = ?", id);
    }

    public void markFailed(UUID id, String error) {
        String message = error == null ? "unknown" : error.substring(0, Math.min(error.length(), 1000));
        jdbcTemplate.update(
                "UPDATE outbox_events SET attempts = attempts + 1, last_error = ? WHERE id = ?", message, id);
    }

    /** Sent events are only kept for a while, for debugging. */
    public int deleteSentBefore(java.time.Instant cutoff) {
        return jdbcTemplate.update(
                "DELETE FROM outbox_events WHERE sent_at IS NOT NULL AND sent_at < ?",
                java.sql.Timestamp.from(cutoff));
    }
}
