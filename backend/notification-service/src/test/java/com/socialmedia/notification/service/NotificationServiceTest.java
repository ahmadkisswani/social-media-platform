package com.socialmedia.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.socialmedia.notification.messaging.ProcessedEvents;
import com.socialmedia.notification.repository.NotificationRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository repository;

    @Mock
    private ProcessedEvents processedEvents;

    @InjectMocks
    private NotificationService service;

    private static final UUID EVENT_ID = UUID.randomUUID();

    @Test
    void firstDeliveryCreatesNotification() {
        when(processedEvents.markProcessed(EVENT_ID, "post.created")).thenReturn(true);
        when(repository.insertIfAbsent(eq("POST_CREATED:10"), anyLong(), anyString(), anyLong(), any(), anyString()))
                .thenReturn(1);

        assertThat(service.notifyPostCreated(EVENT_ID, 10L, 1L)).isTrue();
    }

    @Test
    void sameEventIdTwiceCreatesNothingTheSecondTime() {
        when(processedEvents.markProcessed(EVENT_ID, "post.created")).thenReturn(false);

        assertThat(service.notifyPostCreated(EVENT_ID, 10L, 1L)).isFalse();
        verifyNoInteractions(repository);
    }

    @Test
    void samePostUnderANewEventIdIsStillCaughtByTheEventKey() {
        when(processedEvents.markProcessed(EVENT_ID, "post.created")).thenReturn(true);
        when(repository.insertIfAbsent(eq("POST_CREATED:10"), anyLong(), anyString(), anyLong(), any(), anyString()))
                .thenReturn(0);

        assertThat(service.notifyPostCreated(EVENT_ID, 10L, 1L)).isFalse();
    }

    @Test
    void likingYourOwnPostNotifiesNoOne() {
        assertThat(service.notifyPostLiked(EVENT_ID, 10L, 1L, 1L)).isFalse();
        verifyNoInteractions(repository, processedEvents);
    }

    @Test
    void aLikeNotifiesTheAuthorOncePerPersonAndPost() {
        when(processedEvents.markProcessed(EVENT_ID, "post.liked")).thenReturn(true);
        when(repository.insertIfAbsent(eq("POST_LIKED:10:2"), eq(1L), eq("POST_LIKED"), eq(2L), eq(10L), anyString()))
                .thenReturn(1);

        assertThat(service.notifyPostLiked(EVENT_ID, 10L, 1L, 2L)).isTrue();
    }

    @Test
    void aRepeatedLikeEventCreatesNothing() {
        when(processedEvents.markProcessed(EVENT_ID, "post.liked")).thenReturn(false);

        assertThat(service.notifyPostLiked(EVENT_ID, 10L, 1L, 2L)).isFalse();
        verifyNoInteractions(repository);
    }

    @Test
    void commentingOnYourOwnPostNotifiesNoOne() {
        assertThat(service.notifyCommentAdded(EVENT_ID, 9L, 10L, 1L, 1L)).isFalse();
        verifyNoInteractions(repository, processedEvents);
    }

    @Test
    void aCommentNotifiesThePostAuthor() {
        when(processedEvents.markProcessed(EVENT_ID, "comment.added")).thenReturn(true);
        when(repository.insertIfAbsent(eq("COMMENT_ADDED:9"), eq(1L), eq("COMMENT_ADDED"), eq(3L), eq(10L), anyString()))
                .thenReturn(1);

        assertThat(service.notifyCommentAdded(EVENT_ID, 9L, 10L, 1L, 3L)).isTrue();
    }

    @Test
    void pageSizeIsClamped() {
        assertThat(NotificationService.clampPageSize(0)).isEqualTo(1);
        assertThat(NotificationService.clampPageSize(500)).isEqualTo(NotificationService.MAX_PAGE_SIZE);
    }
}
