package com.socialmedia.feed.controller;

import com.socialmedia.feed.entity.FeedItem;
import com.socialmedia.feed.service.FeedService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/feed")
@RequiredArgsConstructor
@Slf4j
public class FeedController {
    
    private final FeedService feedService;
    
    @GetMapping
    public ResponseEntity<List<FeedItem>> getFeed(
            @RequestParam Long userId,
            @RequestParam(required = false) Long lastFeedItemId,
            @RequestParam(defaultValue = "20") int limit) {
        log.info("Get feed for user: {}, cursor: {}", userId, lastFeedItemId);
        List<FeedItem> feed = feedService.getFeed(userId, lastFeedItemId, limit);
        return ResponseEntity.ok(feed);
    }
}
