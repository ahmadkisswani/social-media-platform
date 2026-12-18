package com.socialmedia.notification.service;

import com.socialmedia.notification.entity.Notification;
import com.socialmedia.notification.messaging.ProcessedEvents;
import com.socialmedia.notification.repository.NotificationRepository;
import java.util.List;
import java.util.UUID;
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
    private final ProcessedEvents processedEvents;

    /**
     * @return true if a new notification was stored, false if the event was a duplicate
     *         (same event id, or the same post under a new id: the event key catches that)
     */
    @Transactional
    public boolean notifyPostCreated(UUID eventId, long postId, long authorId) {
        if (!processedEvents.markProcessed(eventId, "post.created")) {
            return false;
        }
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
    public boolean notifyUserFollowed(UUID eventId, long followerId, long followedId) {
        if (!processedEvents.markProcessed(eventId, "user.followed")) {
            return false;
        }
        return notificationRepository.insertIfAbsent(
                "USER_FOLLOWED:" + followerId + ":" + followedId,
                followedId, "USER_FOLLOWED", followerId, null,
                "You have a new follower") == 1;
    }

    /**
     * Tells the author someone liked their post. Never for liking your own post, and once
     * per person per post, so like, unlike and like again does not spam.
     */
    @Transactional
    public boolean notifyPostLiked(UUID eventId, long postId, long authorId, long likerId) {
        if (authorId == likerId || !processedEvents.markProcessed(eventId, "post.liked")) {
            return false;
        }
        return notificationRepository.insertIfAbsent(
                "POST_LIKED:" + postId + ":" + likerId,
                authorId, "POST_LIKED", likerId, postId,
                "Someone liked your post") == 1;
    }

    /** Tells the author about a new comment on their post. Never for commenting on your own post. */
    @Transactional
    public boolean notifyCommentAdded(UUID eventId, long commentId, long postId, long authorId, long commenterId) {
        if (authorId == commenterId || !processedEvents.markProcessed(eventId, "comment.added")) {
            return false;
        }
        return notificationRepository.insertIfAbsent(
                "COMMENT_ADDED:" + commentId,
                authorId, "COMMENT_ADDED", commenterId, postId,
                "Someone commented on your post") == 1;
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
