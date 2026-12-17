package com.socialmedia.feed.service;

import com.socialmedia.feed.entity.FeedItem;
import com.socialmedia.feed.repository.FeedItemRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedService {

    static final int MAX_PAGE_SIZE = 50;

    private final FeedItemRepository feedItemRepository;

    /**
     * Returns one page of the feed, newest first.
     *
     * @param cursor id of the last item from the previous page, or null for the first page
     */
    @Transactional(readOnly = true)
    public List<FeedItem> getFeed(Long userId, Long cursor, int limit) {
        Pageable page = PageRequest.of(0, clampPageSize(limit));
        return cursor == null
                ? feedItemRepository.findByUserIdOrderByIdDesc(userId, page)
                : feedItemRepository.findByUserIdAndIdLessThanOrderByIdDesc(userId, cursor, page);
    }

    static int clampPageSize(int limit) {
        return Math.max(1, Math.min(limit, MAX_PAGE_SIZE));
    }
}
