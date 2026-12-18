package com.socialmedia.market.outbox;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sends committed outbox events to Kafka.
 *
 * <p>A row is marked sent only after Kafka confirms the write. A crash between the
 * confirmation and the update means the event is sent again; consumers drop the
 * duplicate by its {@code eventId}. On the first failure the batch stops, so later
 * events for the same key never overtake an earlier one.
 *
 * <p>The transaction is opened with {@link TransactionTemplate}, not
 * {@code @Transactional}: a scheduled method calling a {@code @Transactional}
 * method on its own bean would skip the proxy and run without a transaction.
 */
@Slf4j
@Component
public class OutboxRelay {

    static final Duration SEND_TIMEOUT = Duration.ofSeconds(10);

    private final OutboxStore store;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;
    private final int batchSize;
    private final Duration retention;

    public OutboxRelay(OutboxStore store,
                       KafkaTemplate<String, String> kafkaTemplate,
                       TransactionTemplate transactionTemplate,
                       @Value("${outbox.relay.batch-size:100}") int batchSize,
                       @Value("${outbox.retention:P7D}") Duration retention) {
        this.store = store;
        this.kafkaTemplate = kafkaTemplate;
        this.transactionTemplate = transactionTemplate;
        this.batchSize = batchSize;
        this.retention = retention;
    }

    @Scheduled(fixedDelayString = "${outbox.relay.fixed-delay-ms:1000}")
    public void relay() {
        Integer sent = transactionTemplate.execute(status -> publishPending());
        if (sent != null && sent > 0) {
            log.debug("Outbox relay sent {} event(s)", sent);
        }
    }

    @Scheduled(cron = "${outbox.cleanup.cron:0 17 * * * *}")
    public void cleanUp() {
        int deleted = store.deleteSentBefore(Instant.now().minus(retention));
        if (deleted > 0) {
            log.info("Outbox clean-up removed {} sent event(s)", deleted);
        }
    }

    /** Sends one locked batch. Must run inside a transaction (the row locks live there). */
    int publishPending() {
        List<OutboxRecord> batch = store.lockUnsent(batchSize);
        int sent = 0;
        for (OutboxRecord record : batch) {
            try {
                kafkaTemplate.send(record.topic(), record.messageKey(), record.payload())
                        .get(SEND_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
                store.markSent(record.id());
                sent++;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                store.markFailed(record.id(), "interrupted");
                break;
            } catch (ExecutionException | TimeoutException | RuntimeException e) {
                Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
                log.warn("Outbox send failed for event {} on {}: {}", record.id(), record.topic(), cause.toString());
                store.markFailed(record.id(), cause.toString());
                break;
            }
        }
        return sent;
    }
}
