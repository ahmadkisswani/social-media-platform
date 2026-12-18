package com.socialmedia.post.dto;

/** Payload of the {@code comment-added} topic. {@code authorId} is the post's author. */
public record CommentAddedEvent(Long commentId, Long postId, Long authorId, Long commenterId) {
}
