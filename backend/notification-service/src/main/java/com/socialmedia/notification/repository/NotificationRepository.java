package com.socialmedia.notification.repository;

import com.socialmedia.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Notification> findByUserIdAndIdLessThanOrderByCreatedAtDesc(Long userId, Long lastNotificationId, org.springframework.data.domain.Pageable pageable);
}
