package com.socialmedia.notification.service;

import com.socialmedia.notification.entity.Notification;
import com.socialmedia.notification.repository.NotificationRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    static final int MAX_PAGE_SIZE = 50;

    private final NotificationRepository notificationRepository;

    /** @return true if a new notification was stored, false if the event was a duplicate */
    @Transactional
    public boolean notifyPostCreated(long postId, long authorId) {
        return notificationRepository.insertIfAbsent(
                "POST_CREATED:" + postId,
                authorId, "POST_CREATED", authorId, postId,
                "Your post was created successfully") == 1;
    }

    /**
     * One notification per follower/followed pair, so follow, unfollow and
     * follow again does not spam the user.
     */
    @Transactional
    public boolean notifyUserFollowed(long followerId, long followedId) {
        return notificationRepository.insertIfAbsent(
                "USER_FOLLOWED:" + followerId + ":" + followedId,
                followedId, "USER_FOLLOWED", followerId, null,
                "You have a new follower") == 1;
    }

    /**
     * One page of notifications, newest first.
     *
     * @param cursor id of the last notification from the previous page, or null for the first page
     */
    @Transactional(readOnly = true)
    public List<Notification> getNotifications(Long userId, Long cursor, int limit) {
        Pageable page = PageRequest.of(0, clampPageSize(limit));
        return cursor == null
                ? notificationRepository.findByUserIdOrderByIdDesc(userId, page)
                : notificationRepository.findByUserIdAndIdLessThanOrderByIdDesc(userId, cursor, page);
    }

    static int clampPageSize(int limit) {
        return Math.max(1, Math.min(limit, MAX_PAGE_SIZE));
    }
}
