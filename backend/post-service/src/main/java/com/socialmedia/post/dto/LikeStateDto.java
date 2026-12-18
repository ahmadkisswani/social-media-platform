package com.socialmedia.post.dto;

/** The like state after a like or unlike, so the client can settle its optimistic update. */
public record LikeStateDto(Long postId, boolean liked, int likeCount) {
}
