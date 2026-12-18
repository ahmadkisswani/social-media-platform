package com.socialmedia.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.socialmedia.user.dto.UserRegisteredEvent;
import com.socialmedia.user.messaging.ProcessedEvents;
import com.socialmedia.user.repository.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserProvisioningServiceTest {

    private static final UUID EVENT_ID = UUID.randomUUID();
    private static final UserRegisteredEvent EVENT = new UserRegisteredEvent(7L, "alice", "alice@example.com", "Alice");

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProcessedEvents processedEvents;

    @InjectMocks
    private UserProvisioningService service;

    @Test
    void firstDeliveryCreatesTheProfile() {
        when(processedEvents.markProcessed(EVENT_ID, "user.registered")).thenReturn(true);
        when(userRepository.insertIfAbsent(7L, "alice", "alice@example.com", "Alice")).thenReturn(1);

        assertThat(service.createProfile(EVENT_ID, EVENT)).isTrue();
    }

    @Test
    void sameEventTwiceDoesNothingTheSecondTime() {
        when(processedEvents.markProcessed(EVENT_ID, "user.registered")).thenReturn(false);

        assertThat(service.createProfile(EVENT_ID, EVENT)).isFalse();
        verifyNoInteractions(userRepository);
    }
}
