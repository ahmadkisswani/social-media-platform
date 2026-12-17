package com.socialmedia.feed.repository;

import com.socialmedia.feed.entity.FeedItem;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Keyset pagination on the id: newest first, backed by the (user_id, id) index.
 */
@Repository
public interface FeedItemRepository extends JpaRepository<FeedItem, Long> {

    List<FeedItem> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    List<FeedItem> findByUserIdAndIdLessThanOrderByIdDesc(Long userId, Long cursor, Pageable pageable);
}
