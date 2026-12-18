package com.socialmedia.feed.dto;

import com.socialmedia.feed.entity.FeedItem;
import java.time.LocalDateTime;

/** One post in the caller's feed. */
public record FeedItemDto(
        Long id,
        Long postId,
        Long authorId,
        String content,
        String imageUrl,
        LocalDateTime createdAt,
        boolean read) {

    public static FeedItemDto from(FeedItem item) {
        return new FeedItemDto(item.getId(), item.getPostId(), item.getAuthorId(), item.getContent(),
                item.getImageUrl(), item.getCreatedAt(), item.isRead());
    }
}
