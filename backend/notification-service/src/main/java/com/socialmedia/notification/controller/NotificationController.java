package com.socialmedia.notification.controller;

import com.socialmedia.notification.dto.NotificationDto;
import com.socialmedia.notification.security.AuthenticatedUser;
import com.socialmedia.notification.service.NotificationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /** The caller's own notifications, newest first. */
    @GetMapping
    public ResponseEntity<List<NotificationDto>> getMyNotifications(
            @AuthenticationPrincipal AuthenticatedUser me,
            @RequestParam(required = false) Long lastNotificationId,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(notificationService.getNotifications(me.id(), lastNotificationId, limit).stream()
                .map(NotificationDto::from)
                .toList());
    }
}
