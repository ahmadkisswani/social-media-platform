# ADR 003: Transactional outbox and idempotent consumers

**Status:** accepted

## Context

Services used to save a change and then call `kafkaTemplate.send(...)`. That is a dual write:

- if the service crashed, or Kafka was down, between the two steps, the event was lost;
- if the transaction rolled back after the send, an event went out for something that never happened.

Kafka also delivers at least once, so every consumer can see the same message twice.

## Decision

1. **Outbox.** auth-service (`user-registered`), user-service (`user-followed`) and post-service (`post-created`) write each event into an `outbox_events` table in the same transaction as the change. `OutboxWriter` requires an existing transaction (`Propagation.MANDATORY`), so an event can't be written outside one by mistake.

2. **Relay.** `OutboxRelay` runs every second. It locks up to 100 unsent rows with `FOR UPDATE SKIP LOCKED` and sends each to Kafka, keyed by the aggregate (author, follower, user). It marks a row sent only after Kafka confirms the write.
   - On a failure it counts the attempt, records the error and stops the batch, so a later event for the same key never overtakes an earlier one.
   - Sent rows are deleted after 7 days.
   - The producer uses `acks=all` and idempotence.

3. **Envelope.** Every message is `{eventId, eventType, occurredAt, version, data}`.

4. **Idempotent consumers.** feed-service, notification-service and user-service record each `eventId` in `processed_events`, in the same transaction as the effect. A repeated `eventId` changes nothing.
   - The older unique keys stay as a second line of defence: `(user_id, post_id)` on feed items and `event_key` on notifications.
   - feed-service checks `processed_events` before calling user-service, so a duplicate does not cost an HTTP call.

5. **Topics** are declared in code: 3 partitions, 7 days' retention for events and 14 for dead-letter topics. The replica count comes from `kafka.topics.replicas` (1 locally).

## Consequences

- No lost events and no phantom events. Delivery is at least once, and the effect happens exactly once.
- An event reaches Kafka up to about a second after the commit. That is fine for feeds and notifications.
- The relay holds row locks while it waits for Kafka, at most 10 seconds per event. With several instances, `SKIP LOCKED` spreads the rows between them.
- Ordering is per key within one relay batch. Two instances can interleave different keys, which consumers don't depend on.
- Old local databases pick up the new tables through Flyway (`V2`/`V3`).
