-- Transactional outbox: events are written here in the same transaction as the
-- change that caused them, then sent to Kafka by the outbox relay.
CREATE TABLE outbox_events (
    id           UUID PRIMARY KEY,
    aggregate_id VARCHAR(64)   NOT NULL,
    event_type   VARCHAR(100)  NOT NULL,
    topic        VARCHAR(200)  NOT NULL,
    message_key  VARCHAR(200)  NOT NULL,
    payload      TEXT          NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    sent_at      TIMESTAMPTZ,
    attempts     INTEGER       NOT NULL DEFAULT 0,
    last_error   VARCHAR(1000)
);

-- The relay only ever looks for unsent rows, oldest first.
CREATE INDEX idx_outbox_events_unsent ON outbox_events (created_at) WHERE sent_at IS NULL;
