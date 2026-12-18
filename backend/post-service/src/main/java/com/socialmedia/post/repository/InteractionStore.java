package com.socialmedia.post.repository;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Likes and counters in plain SQL. Each counter change is one atomic UPDATE in the
 * caller's transaction, and only runs when the like or comment row really changed,
 * so retries and double taps can never push a count out of line.
 */
@Repository
@RequiredArgsConstructor
public class InteractionStore {

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbcTemplate;

    /** @return true if this person had not liked the post yet */
    public boolean insertLike(long postId, long userId) {
        return jdbcTemplate.update("""
                INSERT INTO post_likes (post_id, user_id) VALUES (?, ?)
                ON CONFLICT (post_id, user_id) DO NOTHING
                """, postId, userId) == 1;
    }

    /** @return true if a like was removed */
    public boolean deleteLike(long postId, long userId) {
        return jdbcTemplate.update("DELETE FROM post_likes WHERE post_id = ? AND user_id = ?", postId, userId) == 1;
    }

    public void addToLikeCount(long postId, int delta) {
        jdbcTemplate.update("UPDATE posts SET like_count = GREATEST(like_count + ?, 0) WHERE id = ?", delta, postId);
    }

    public void addToCommentCount(long postId, int delta) {
        jdbcTemplate.update(
                "UPDATE posts SET comment_count = GREATEST(comment_count + ?, 0) WHERE id = ?", delta, postId);
    }

    public int likeCount(long postId) {
        Integer count = jdbcTemplate.queryForObject("SELECT like_count FROM posts WHERE id = ?", Integer.class, postId);
        return count == null ? 0 : count;
    }

    /** Which of these posts the person has liked, in one query (no N+1). */
    public Set<Long> likedByUser(long userId, Collection<Long> postIds) {
        if (postIds.isEmpty()) {
            return Set.of();
        }
        List<Long> liked = namedJdbcTemplate.queryForList(
                "SELECT post_id FROM post_likes WHERE user_id = :userId AND post_id IN (:postIds)",
                new MapSqlParameterSource().addValue("userId", userId).addValue("postIds", postIds),
                Long.class);
        return new HashSet<>(liked);
    }
}
