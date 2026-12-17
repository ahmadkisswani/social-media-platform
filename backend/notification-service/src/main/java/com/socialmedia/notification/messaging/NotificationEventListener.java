package com.socialmedia.notification.messaging;

import com.fasterxml.jackson.databind.JsonNode;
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
    public void onPostCreated(JsonNode event) {
        long postId = requiredLong(event, "postId");
        long authorId = requiredLong(event, "userId");
        boolean created = notificationService.notifyPostCreated(postId, authorId);
        log.info("POST_CREATED handled: postId={}, created={}", postId, created);
    }

    @KafkaListener(topics = "user-followed", groupId = "notification-service")
    public void onUserFollowed(JsonNode event) {
        long followerId = requiredLong(event, "followerId");
        long followedId = requiredLong(event, "followedId");
        boolean created = notificationService.notifyUserFollowed(followerId, followedId);
        log.info("USER_FOLLOWED handled: {} -> {}, created={}", followerId, followedId, created);
    }

    static long requiredLong(JsonNode event, String field) {
        JsonNode value = event == null ? null : event.get(field);
        if (value == null || !value.canConvertToLong()) {
            throw new InvalidEventException("Event is missing numeric field '" + field + "': " + event);
        }
        return value.asLong();
    }
}
