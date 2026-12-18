package com.socialmedia.auth.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.transaction.support.TransactionTemplate;

class OutboxRelayTest {

    private OutboxStore store;
    private KafkaTemplate<String, String> kafkaTemplate;
    private OutboxRelay relay;

    private final OutboxRecord first = new OutboxRecord(UUID.randomUUID(), "user-registered", "7", "{\"n\":1}");
    private final OutboxRecord second = new OutboxRecord(UUID.randomUUID(), "user-registered", "7", "{\"n\":2}");

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        store = mock(OutboxStore.class);
        kafkaTemplate = mock(KafkaTemplate.class);
        relay = new OutboxRelay(store, kafkaTemplate, mock(TransactionTemplate.class), 100, Duration.ofDays(7));
    }

    @SuppressWarnings("unchecked")
    private static CompletableFuture<SendResult<String, String>> acked() {
        return CompletableFuture.completedFuture(mock(SendResult.class));
    }

    @Test
    void marksEachEventSentOnlyAfterKafkaConfirms() {
        when(store.lockUnsent(100)).thenReturn(List.of(first, second));
        when(kafkaTemplate.send("user-registered", "7", first.payload())).thenReturn(acked());
        when(kafkaTemplate.send("user-registered", "7", second.payload())).thenReturn(acked());

        assertThat(relay.publishPending()).isEqualTo(2);

        verify(store).markSent(first.id());
        verify(store).markSent(second.id());
    }

    @Test
    void aFailedSendLeavesTheRowAndStopsTheBatchToKeepOrder() {
        when(store.lockUnsent(100)).thenReturn(List.of(first, second));
        when(kafkaTemplate.send("user-registered", "7", first.payload()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        assertThat(relay.publishPending()).isZero();

        verify(store, never()).markSent(any());
        verify(store).markFailed(any(UUID.class), anyString());
        verify(kafkaTemplate, never()).send("user-registered", "7", second.payload());
    }

    @Test
    void nothingPendingSendsNothing() {
        when(store.lockUnsent(100)).thenReturn(List.of());

        assertThat(relay.publishPending()).isZero();

        verifyNoInteractions(kafkaTemplate);
    }
}
