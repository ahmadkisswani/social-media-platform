package com.socialmedia.notification.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "notifications",
    uniqueConstraints = @UniqueConstraint(name = "uk_notifications_event_key", columnNames = "event_key"),
    indexes = @Index(name = "idx_notifications_user_id_id", columnList = "user_id, id")
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /** Identifies the source event; makes event handling idempotent. */
    @Column(name = "event_key", length = 120)
    private String eventKey;

    @Column(nullable = false)
    private Long userId; // Notification recipient
    
    @Column(nullable = false)
    private String type; // POST_CREATED, USER_FOLLOWED, POST_LIKED, COMMENT_ADDED
    
    @Column(nullable = false)
    private Long sourceUserId; // Who triggered the notification
    
    private Long postId;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;
    
    @Column(nullable = false)
    private boolean read;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        read = false;
    }
}
