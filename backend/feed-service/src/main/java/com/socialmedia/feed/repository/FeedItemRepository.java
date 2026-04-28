package com.socialmedia.feed.repository;

import com.socialmedia.feed.entity.FeedItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FeedItemRepository extends JpaRepository<FeedItem, Long> {
    List<FeedItem> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<FeedItem> findByUserIdAndIdLessThanOrderByCreatedAtDesc(Long userId, Long lastFeedItemId, org.springframework.data.domain.Pageable pageable);
}
