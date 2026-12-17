package com.socialmedia.user.messaging;

import com.socialmedia.user.dto.UserRegisteredEvent;
import com.socialmedia.user.exception.InvalidEventException;
import com.socialmedia.user.service.UserProvisioningService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Creates the public profile when someone registers in auth-service.
 * Redelivery is safe: the insert is skipped if the profile exists.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserRegisteredListener {

    private final UserProvisioningService provisioningService;

    @KafkaListener(topics = "user-registered", groupId = "user-service")
    public void onUserRegistered(UserRegisteredEvent event) {
        if (event == null || event.userId() == null || event.username() == null || event.email() == null) {
            throw new InvalidEventException("user-registered event is missing required fields: " + event);
        }
        boolean created = provisioningService.createProfile(event);
        log.info("Profile for user {}: {}", event.userId(), created ? "created" : "already existed");
    }
}
