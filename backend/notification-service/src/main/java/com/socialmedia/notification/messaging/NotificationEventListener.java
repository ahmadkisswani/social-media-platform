package com.socialmedia.notification.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;
import com.socialmedia.notification.exception.InvalidEventException;
import com.socialmedia.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Turns domain events into notifications.
 *
 * <p>Exceptions are not caught: the Kafka error handler retries them and then
 * moves the record to {@code <topic>.DLT}, so no event is lost silently.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationService notificationService;

    @KafkaListener(topics = "post-created", groupId = "notification-service")
    public void onPostCreated(JsonNode message) {
        UUID eventId = requiredEventId(message);
        JsonNode data = requiredData(message);
        long postId = requiredLong(data, "postId");
        long authorId = requiredLong(data, "userId");
        boolean created = notificationService.notifyPostCreated(eventId, postId, authorId);
        log.info("post.created handled: eventId={}, postId={}, created={}", eventId, postId, created);
    }

    @KafkaListener(topics = "user-followed", groupId = "notification-service")
    public void onUserFollowed(JsonNode message) {
        UUID eventId = requiredEventId(message);
        JsonNode data = requiredData(message);
        long followerId = requiredLong(data, "followerId");
        long followedId = requiredLong(data, "followedId");
        boolean created = notificationService.notifyUserFollowed(eventId, followerId, followedId);
        log.info("user.followed handled: eventId={}, {} -> {}, created={}", eventId, followerId, followedId, created);
    }

    @KafkaListener(topics = "post-liked", groupId = "notification-service")
    public void onPostLiked(JsonNode message) {
        UUID eventId = requiredEventId(message);
        JsonNode data = requiredData(message);
        long postId = requiredLong(data, "postId");
        long authorId = requiredLong(data, "authorId");
        long likerId = requiredLong(data, "likerId");
        boolean created = notificationService.notifyPostLiked(eventId, postId, authorId, likerId);
        log.info("post.liked handled: eventId={}, postId={}, created={}", eventId, postId, created);
    }

    @KafkaListener(topics = "comment-added", groupId = "notification-service")
    public void onCommentAdded(JsonNode message) {
        UUID eventId = requiredEventId(message);
        JsonNode data = requiredData(message);
        long commentId = requiredLong(data, "commentId");
        long postId = requiredLong(data, "postId");
        long authorId = requiredLong(data, "authorId");
        long commenterId = requiredLong(data, "commenterId");
        boolean created = notificationService.notifyCommentAdded(eventId, commentId, postId, authorId, commenterId);
        log.info("comment.added handled: eventId={}, commentId={}, created={}", eventId, commentId, created);
    }

    /** Every message is an envelope: eventId, eventType, occurredAt, version and data. */
    static UUID requiredEventId(JsonNode message) {
        JsonNode value = message == null ? null : message.get("eventId");
        try {
            return UUID.fromString(value.asText());
        } catch (RuntimeException e) {
            throw new InvalidEventException("Message has no valid eventId: " + message);
        }
    }

    static JsonNode requiredData(JsonNode message) {
        JsonNode data = message == null ? null : message.get("data");
        if (data == null || !data.isObject()) {
            throw new InvalidEventException("Message has no data object: " + message);
        }
        return data;
    }

    static long requiredLong(JsonNode event, String field) {
        JsonNode value = event == null ? null : event.get(field);
        if (value == null || !value.canConvertToLong()) {
            throw new InvalidEventException("Event is missing numeric field '" + field + "': " + event);
        }
        return value.asLong();
    }
}
