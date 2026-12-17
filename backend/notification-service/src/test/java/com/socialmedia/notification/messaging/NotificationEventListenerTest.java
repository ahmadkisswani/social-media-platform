package com.socialmedia.notification.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.socialmedia.notification.exception.InvalidEventException;
import com.socialmedia.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationEventListener listener;

    @Test
    void postCreatedNotifiesTheAuthor() {
        ObjectNode event = mapper.createObjectNode().put("postId", 10).put("userId", 1);

        listener.onPostCreated(event);

        verify(notificationService).notifyPostCreated(10L, 1L);
    }

    @Test
    void userFollowedNotifiesTheFollowedUser() {
        ObjectNode event = mapper.createObjectNode().put("followerId", 2).put("followedId", 3);

        listener.onUserFollowed(event);

        verify(notificationService).notifyUserFollowed(2L, 3L);
    }

    @Test
    void malformedEventIsRejectedNotSwallowed() {
        ObjectNode event = mapper.createObjectNode().put("postId", "not-a-number");

        assertThatThrownBy(() -> listener.onPostCreated(event))
                .isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(notificationService);
    }
}
