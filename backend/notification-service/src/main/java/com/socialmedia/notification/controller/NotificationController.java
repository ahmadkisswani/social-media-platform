package com.socialmedia.notification.controller;

import com.socialmedia.notification.entity.Notification;
import com.socialmedia.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {
    
    private final NotificationService notificationService;
    
    @GetMapping
    public ResponseEntity<List<Notification>> getNotifications(
            @RequestParam Long userId,
            @RequestParam(required = false) Long lastNotificationId,
            @RequestParam(defaultValue = "20") int limit) {
        log.info("Get notifications for user: {}, cursor: {}", userId, lastNotificationId);
        List<Notification> notifications = notificationService.getNotifications(userId, lastNotificationId, limit);
        return ResponseEntity.ok(notifications);
    }
}
