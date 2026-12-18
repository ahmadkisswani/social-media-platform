package com.socialmedia.feed.service;

import com.socialmedia.feed.dto.PostCreatedEvent;
import com.socialmedia.feed.messaging.ProcessedEvents;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes one post into many feeds in a single transaction.
 *
 * <p>Uses batched inserts instead of save() per row, and
 * {@code ON CONFLICT DO NOTHING} on (user_id, post_id). Redelivery is handled twice over:
 * the event id is recorded first (a duplicate stops there), and the unique key
 * still protects feed items if the same post ever arrives under a new event id.
 */
@Component
@RequiredArgsConstructor
public class FeedWriter {

    static final int BATCH_SIZE = 500;

    private static final String INSERT_SQL = """
            INSERT INTO feed_items (user_id, post_id, author_id, content, image_url, created_at, read)
            VALUES (?, ?, ?, ?, ?, ?, false)
            ON CONFLICT (user_id, post_id) DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;
    private final ProcessedEvents processedEvents;

    /**
     * @return number of feed items actually inserted (0 for a duplicate event)
     */
    @Transactional
    public int fanOut(UUID eventId, PostCreatedEvent event, List<Long> followerIds) {
        if (!processedEvents.markProcessed(eventId, "post.created") || followerIds.isEmpty()) {
            return 0;
        }
        Timestamp createdAt = Timestamp.valueOf(event.createdAt());

        int[][] results = jdbcTemplate.batchUpdate(INSERT_SQL, followerIds, BATCH_SIZE, (ps, followerId) -> {
            ps.setLong(1, followerId);
            ps.setLong(2, event.postId());
            ps.setLong(3, event.userId());
            ps.setString(4, event.content());
            ps.setString(5, event.imageUrl());
            ps.setTimestamp(6, createdAt);
        });

        int inserted = 0;
        for (int[] batch : results) {
            for (int count : batch) {
                // SUCCESS_NO_INFO (-2) means the driver did not report a count
                inserted += Math.max(count, 0);
            }
        }
        return inserted;
    }

    /**
     * Removes a deleted post from all feeds.
     *
     * @return number of feed items removed (0 for a duplicate event)
     */
    @Transactional
    public int removePost(UUID eventId, long postId) {
        if (!processedEvents.markProcessed(eventId, "post.deleted")) {
            return 0;
        }
        return jdbcTemplate.update("DELETE FROM feed_items WHERE post_id = ?", postId);
    }
}
