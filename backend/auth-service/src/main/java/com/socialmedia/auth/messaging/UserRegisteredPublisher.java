package com.socialmedia.auth.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publishes only after the user row is committed, so user-service never
 * creates a profile for a registration that was rolled back.
 * (A crash between commit and send can still lose the event; the
 * transactional outbox in roadmap phase 3 closes that gap.)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserRegisteredPublisher {

    static final String TOPIC = "user-registered";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(UserRegisteredEvent event) {
        kafkaTemplate.send(TOPIC, String.valueOf(event.userId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish user-registered for user {}", event.userId(), ex);
                    }
                });
    }
}
