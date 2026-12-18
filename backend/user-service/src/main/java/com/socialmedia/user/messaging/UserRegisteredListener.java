package com.socialmedia.user.messaging;

import com.socialmedia.user.dto.UserRegisteredEnvelope;
import com.socialmedia.user.dto.UserRegisteredEvent;
import com.socialmedia.user.exception.InvalidEventException;
import com.socialmedia.user.service.UserProvisioningService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Creates the public profile when someone registers in auth-service.
 * Redelivery is safe: the event id is recorded, and the insert is skipped if the profile exists.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserRegisteredListener {

    private final UserProvisioningService provisioningService;

    @KafkaListener(topics = "user-registered", groupId = "user-service")
    public void onUserRegistered(UserRegisteredEnvelope envelope) {
        UserRegisteredEvent event = envelope == null ? null : envelope.data();
        if (envelope == null || envelope.eventId() == null || event == null
                || event.userId() == null || event.username() == null || event.email() == null) {
            throw new InvalidEventException("user-registered message is missing required fields: " + envelope);
        }
        boolean created = provisioningService.createProfile(envelope.eventId(), event);
        log.info("Profile for user {}: {}", event.userId(), created ? "created" : "already existed");
    }
}
