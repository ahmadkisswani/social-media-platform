package com.socialmedia.notification.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.UUID;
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

    private static final UUID EVENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000042");

    private ObjectNode envelope(ObjectNode data) {
        ObjectNode message = mapper.createObjectNode()
                .put("eventId", EVENT_ID.toString())
                .put("eventType", "test")
                .put("occurredAt", "2026-12-18T09:00:00Z")
                .put("version", 1);
        message.set("data", data);
        return message;
    }

    @Test
    void postCreatedNotifiesTheAuthor() {
        listener.onPostCreated(envelope(mapper.createObjectNode().put("postId", 10).put("userId", 1)));

        verify(notificationService).notifyPostCreated(EVENT_ID, 10L, 1L);
    }

    @Test
    void userFollowedNotifiesTheFollowedUser() {
        listener.onUserFollowed(envelope(mapper.createObjectNode().put("followerId", 2).put("followedId", 3)));

        verify(notificationService).notifyUserFollowed(EVENT_ID, 2L, 3L);
    }

    @Test
    void malformedEventIsRejectedNotSwallowed() {
        ObjectNode bad = envelope(mapper.createObjectNode().put("postId", "not-a-number"));

        assertThatThrownBy(() -> listener.onPostCreated(bad)).isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(notificationService);
    }

    @Test
    void messageWithoutEnvelopeIsRejected() {
        ObjectNode bare = mapper.createObjectNode().put("postId", 10).put("userId", 1);

        assertThatThrownBy(() -> listener.onPostCreated(bare)).isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(notificationService);
    }
}
