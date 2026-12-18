package com.socialmedia.notification.dto;

import com.socialmedia.notification.entity.Notification;
import java.time.LocalDateTime;

/** One notification for the caller. */
public record NotificationDto(
        Long id,
        String type,
        Long sourceUserId,
        Long postId,
        String message,
        boolean read,
        LocalDateTime createdAt) {

    public static NotificationDto from(Notification notification) {
        return new NotificationDto(notification.getId(), notification.getType(), notification.getSourceUserId(),
                notification.getPostId(), notification.getMessage(), notification.isRead(),
                notification.getCreatedAt());
    }
}
