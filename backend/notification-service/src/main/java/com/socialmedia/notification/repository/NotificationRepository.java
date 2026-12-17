package com.socialmedia.notification.repository;

import com.socialmedia.notification.entity.Notification;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    List<Notification> findByUserIdAndIdLessThanOrderByIdDesc(Long userId, Long cursor, Pageable pageable);

    /**
     * Inserts once per event key. A redelivered event hits the unique key and is skipped.
     *
     * @return 1 if inserted, 0 if this event was already handled
     */
    @Modifying
    @Query(value = """
            INSERT INTO notifications (event_key, user_id, type, source_user_id, post_id, message, read, created_at)
            VALUES (:eventKey, :userId, :type, :sourceUserId, :postId, :message, false, now())
            ON CONFLICT (event_key) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("eventKey") String eventKey,
                       @Param("userId") Long userId,
                       @Param("type") String type,
                       @Param("sourceUserId") Long sourceUserId,
                       @Param("postId") Long postId,
                       @Param("message") String message);
}
