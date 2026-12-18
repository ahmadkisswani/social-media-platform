package com.socialmedia.user.service;

import com.socialmedia.user.dto.UserRegisteredEvent;
import com.socialmedia.user.messaging.ProcessedEvents;
import com.socialmedia.user.repository.UserRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProvisioningService {

    private final UserRepository userRepository;
    private final ProcessedEvents processedEvents;

    /** @return true if the profile was created, false for a duplicate event or an existing profile */
    @Transactional
    public boolean createProfile(UUID eventId, UserRegisteredEvent event) {
        if (!processedEvents.markProcessed(eventId, "user.registered")) {
            return false;
        }
        return userRepository.insertIfAbsent(
                event.userId(), event.username(), event.email(), event.fullName()) == 1;
    }
}
