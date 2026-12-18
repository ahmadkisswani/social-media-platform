package com.socialmedia.post.service;

import com.socialmedia.post.dto.PostCreatedEvent;
import com.socialmedia.post.dto.PostDeletedEvent;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.exception.ForbiddenException;
import com.socialmedia.post.exception.NotFoundException;
import com.socialmedia.post.outbox.OutboxWriter;
import com.socialmedia.post.repository.PostRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes to posts together with their events, in one transaction.
 *
 * <p>A separate bean from {@link PostService} so that the image upload (a slow
 * network call) happens before the transaction starts, and so the
 * {@code @Transactional} proxy is really used (no self-invocation).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PostWriter {

    private final PostRepository postRepository;
    private final OutboxWriter outboxWriter;

    @Transactional
    public Post create(Long authorId, String content, String imageUrl) {
        Post post = postRepository.save(Post.builder()
                .userId(authorId)
                .content(content)
                .imageUrl(imageUrl)
                .build());

        // Keyed by author so all events of one author stay in order on one partition.
        outboxWriter.append(Topics.POST_CREATED, String.valueOf(authorId), "post.created",
                new PostCreatedEvent(post.getId(), authorId, post.getContent(), imageUrl, post.getCreatedAt()));

        log.info("Post created: id={}, author={}", post.getId(), authorId);
        return post;
    }

    /** Author only. The counters are not touched: they are not updatable through the entity. */
    @Transactional
    public Post edit(Long postId, Long callerId, String content) {
        Post post = ownedActivePost(postId, callerId, "edit");
        post.setContent(content);
        post.setEditedAt(LocalDateTime.now());
        log.info("Post {} edited by its author", postId);
        return post;
    }

    /**
     * Soft delete: the row stays (likes and comments keep their foreign keys) but the post
     * is gone from every read. Followers' feeds drop it when feed-service gets post-deleted.
     */
    @Transactional
    public void delete(Long postId, Long callerId) {
        Post post = ownedActivePost(postId, callerId, "delete");
        post.setDeletedAt(LocalDateTime.now());
        outboxWriter.append(Topics.POST_DELETED, String.valueOf(post.getUserId()), "post.deleted",
                new PostDeletedEvent(postId, post.getUserId()));
        log.info("Post {} deleted by its author", postId);
    }

    private Post ownedActivePost(Long postId, Long callerId, String action) {
        Post post = postRepository.findActive(postId)
                .orElseThrow(() -> new NotFoundException("Post " + postId + " not found"));
        if (!post.getUserId().equals(callerId)) {
            throw new ForbiddenException("You can only " + action + " your own posts");
        }
        return post;
    }
}
