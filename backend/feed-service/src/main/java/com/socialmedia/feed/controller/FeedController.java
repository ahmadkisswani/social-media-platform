package com.socialmedia.feed.controller;

import com.socialmedia.feed.dto.FeedItemDto;
import com.socialmedia.feed.security.AuthenticatedUser;
import com.socialmedia.feed.service.FeedService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/feed")
@RequiredArgsConstructor
public class FeedController {

    private final FeedService feedService;

    /** The caller's own feed. There is no way to ask for someone else's. */
    @GetMapping
    public ResponseEntity<List<FeedItemDto>> getMyFeed(
            @AuthenticationPrincipal AuthenticatedUser me,
            @RequestParam(required = false) Long lastFeedItemId,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(feedService.getFeed(me.id(), lastFeedItemId, limit).stream()
                .map(FeedItemDto::from)
                .toList());
    }
}
