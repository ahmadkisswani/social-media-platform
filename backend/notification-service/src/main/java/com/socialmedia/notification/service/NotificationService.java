package com.socialmedia.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.socialmedia.notification.entity.Notification;
import com.socialmedia.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    
    private final NotificationRepository notificationRepository;
    
    // Consume POST_CREATED events
    @KafkaListener(topics = "post-created", groupId = "notification-service")
    @Transactional
    public void handlePostCreated(JsonNode event) {
        try {
            Long postId = event.get("postId").asLong();
            Long authorId = event.get("userId").asLong();
            
            log.info("Processing POST_CREATED notification: postId={}, authorId={}", postId, authorId);
            
            // Create notification for post author (you could also notify followers here)
            Notification notification = Notification.builder()
                .userId(authorId)
                .type("POST_CREATED")
                .sourceUserId(authorId)
                .postId(postId)
                .message("Your post was created successfully")
                .build();
            
            notificationRepository.save(notification);
            log.info("Notification created for post: {}", postId);
            
        } catch (Exception e) {
            log.error("Failed to process POST_CREATED notification", e);
        }
    }
    
    // Consume USER_FOLLOWED events
    @KafkaListener(topics = "user-followed", groupId = "notification-service")
    @Transactional
    public void handleUserFollowed(JsonNode event) {
        try {
            Long followerId = event.get("followerId").asLong();
            Long followedId = event.get("followedId").asLong();
            
            log.info("Processing USER_FOLLOWED notification: {} followed {}", followerId, followedId);
            
            // Notify the followed user
            Notification notification = Notification.builder()
                .userId(followedId)
                .type("USER_FOLLOWED")
                .sourceUserId(followerId)
                .message("You have a new follower")
                .build();
            
            notificationRepository.save(notification);
            log.info("Notification created for user follow: {} -> {}", followerId, followedId);
            
        } catch (Exception e) {
            log.error("Failed to process USER_FOLLOWED notification", e);
        }
    }
    
    // Get notifications with cursor-based pagination
    public List<Notification> getNotifications(Long userId, Long lastNotificationId, int limit) {
        if (lastNotificationId != null) {
            return notificationRepository.findByUserIdAndIdLessThanOrderByCreatedAtDesc(
                userId, lastNotificationId, org.springframework.data.domain.PageRequest.of(0, limit)
            );
        } else {
            return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .limit(limit)
                .collect(java.util.stream.Collectors.toList());
        }
    }
}
