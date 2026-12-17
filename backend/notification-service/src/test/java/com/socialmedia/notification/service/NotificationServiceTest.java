package com.socialmedia.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.socialmedia.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository repository;

    @InjectMocks
    private NotificationService service;

    @Test
    void firstDeliveryCreatesNotification() {
        when(repository.insertIfAbsent(eq("POST_CREATED:10"), anyLong(), anyString(), anyLong(), any(), anyString()))
                .thenReturn(1);

        assertThat(service.notifyPostCreated(10L, 1L)).isTrue();
    }

    @Test
    void redeliveredEventIsSkipped() {
        when(repository.insertIfAbsent(eq("POST_CREATED:10"), anyLong(), anyString(), anyLong(), any(), anyString()))
                .thenReturn(0);

        assertThat(service.notifyPostCreated(10L, 1L)).isFalse();
    }

    @Test
    void pageSizeIsClamped() {
        assertThat(NotificationService.clampPageSize(0)).isEqualTo(1);
        assertThat(NotificationService.clampPageSize(500)).isEqualTo(NotificationService.MAX_PAGE_SIZE);
    }
}
