package com.socialmedia.post.service;

import com.socialmedia.post.dto.CommentAddedEvent;
import com.socialmedia.post.dto.CommentDto;
import com.socialmedia.post.dto.LikeStateDto;
import com.socialmedia.post.dto.PostLikedEvent;
import com.socialmedia.post.entity.Comment;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.exception.ForbiddenException;
import com.socialmedia.post.exception.NotFoundException;
import com.socialmedia.post.outbox.OutboxWriter;
import com.socialmedia.post.repository.CommentRepository;
import com.socialmedia.post.repository.InteractionStore;
import com.socialmedia.post.repository.PostRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Likes and comments.
 *
 * <p>Every action is idempotent: liking twice, unliking twice or deleting a comment twice
 * changes the data once. Counters move only when the like or comment row really changed,
 * in the same transaction, so they cannot drift.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InteractionService {

    static final int MAX_PAGE_SIZE = 50;

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final InteractionStore interactions;
    private final OutboxWriter outboxWriter;

    @Transactional
    public LikeStateDto like(Long postId, Long userId) {
        Post post = activePost(postId);
        if (interactions.insertLike(postId, userId)) {
            interactions.addToLikeCount(postId, 1);
            // Keyed by post so the likes of one post stay in order.
            outboxWriter.append(Topics.POST_LIKED, String.valueOf(postId), "post.liked",
                    new PostLikedEvent(postId, post.getUserId(), userId));
        }
        return new LikeStateDto(postId, true, interactions.likeCount(postId));
    }

    @Transactional
    public LikeStateDto unlike(Long postId, Long userId) {
        activePost(postId);
        if (interactions.deleteLike(postId, userId)) {
            interactions.addToLikeCount(postId, -1);
        }
        return new LikeStateDto(postId, false, interactions.likeCount(postId));
    }

    @Transactional
    public CommentDto addComment(Long postId, Long userId, String content) {
        Post post = activePost(postId);
        Comment comment = commentRepository.save(Comment.builder()
                .postId(postId)
                .userId(userId)
                .content(content.strip())
                .build());
        interactions.addToCommentCount(postId, 1);
        outboxWriter.append(Topics.COMMENT_ADDED, String.valueOf(postId), "comment.added",
                new CommentAddedEvent(comment.getId(), postId, post.getUserId(), userId));
        return toDto(comment);
    }

    /**
     * One page of a post's comments, oldest first.
     *
     * @param afterId id of the last comment from the previous page, or null for the first page
     */
    @Transactional(readOnly = true)
    public List<CommentDto> comments(Long postId, Long afterId, int limit) {
        activePost(postId);
        return commentRepository.findPage(postId, afterId == null ? 0L : afterId, PageRequest.of(0, clamp(limit)))
                .stream().map(InteractionService::toDto).toList();
    }

    /** Only the person who wrote the comment can delete it. Deleting twice is a no-op. */
    @Transactional
    public void deleteComment(Long postId, Long commentId, Long callerId) {
        Comment comment = commentRepository.findById(commentId)
                .filter(found -> found.getPostId().equals(postId))
                .orElseThrow(() -> new NotFoundException("Comment " + commentId + " not found"));
        if (!comment.getUserId().equals(callerId)) {
            throw new ForbiddenException("You can only delete your own comments");
        }
        if (comment.getDeletedAt() == null) {
            comment.setDeletedAt(LocalDateTime.now());
            interactions.addToCommentCount(postId, -1);
        }
    }

    private Post activePost(Long postId) {
        return postRepository.findActive(postId)
                .orElseThrow(() -> new NotFoundException("Post " + postId + " not found"));
    }

    static int clamp(int limit) {
        return Math.max(1, Math.min(limit, MAX_PAGE_SIZE));
    }

    static CommentDto toDto(Comment comment) {
        return new CommentDto(comment.getId(), comment.getPostId(), comment.getUserId(), comment.getContent(),
                comment.getCreatedAt());
    }
}
