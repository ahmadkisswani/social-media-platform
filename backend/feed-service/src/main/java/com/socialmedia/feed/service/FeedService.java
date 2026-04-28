package com.socialmedia.feed.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.socialmedia.feed.entity.FeedItem;
import com.socialmedia.feed.repository.FeedItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class FeedService {
    
    private final FeedItemRepository feedItemRepository;
    private final WebClient.Builder webClientBuilder;
    
    @Value("${user-service.url}")
    private String userServiceUrl;
    
    // Kafka consumer for POST_CREATED events
    @KafkaListener(topics = "post-created", groupId = "feed-service")
    @Transactional
    public void handlePostCreated(JsonNode event) {
        try {
            Long postId = event.get("postId").asLong();
            Long authorId = event.get("userId").asLong();
            String content = event.get("content").asText();
            String imageUrl = event.has("imageUrl") && !event.get("imageUrl").isNull() 
                ? event.get("imageUrl").asText() : null;
            LocalDateTime createdAt = LocalDateTime.parse(event.get("createdAt").asText());
            
            log.info("Processing POST_CREATED event: postId={}, authorId={}", postId, authorId);
            
            // Get author's followers from User Service
            List<Long> followerIds = getFollowers(authorId);
            
            // Fan-out: Insert post into each follower's feed
            for (Long followerId : followerIds) {
                FeedItem feedItem = FeedItem.builder()
                    .userId(followerId)
                    .postId(postId)
                    .authorId(authorId)
                    .content(content)
                    .imageUrl(imageUrl)
                    .createdAt(createdAt)
                    .read(false)
                    .build();
                
                feedItemRepository.save(feedItem);
            }
            
            log.info("Fan-out complete: post {} pushed to {} followers", postId, followerIds.size());
            
        } catch (Exception e) {
            log.error("Failed to process POST_CREATED event", e);
        }
    }
    
    // Cursor-based feed retrieval
    public List<FeedItem> getFeed(Long userId, Long lastFeedItemId, int limit) {
        if (lastFeedItemId != null) {
            return feedItemRepository.findByUserIdAndIdLessThanOrderByCreatedAtDesc(
                userId, lastFeedItemId, org.springframework.data.domain.PageRequest.of(0, limit)
            );
        } else {
            return feedItemRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .limit(limit)
                .collect(java.util.stream.Collectors.toList());
        }
    }
    
    private List<Long> getFollowers(Long userId) {
        try {
            JsonNode response = webClientBuilder.build()
                .get()
                .uri(userServiceUrl + "/api/users/{id}/followers", userId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
            
            List<Long> followerIds = new java.util.ArrayList<>();
            if (response != null && response.isArray()) {
                for (JsonNode follower : response) {
                    followerIds.add(follower.get("id").asLong());
                }
            }
            return followerIds;
        } catch (Exception e) {
            log.error("Failed to fetch followers for user: {}", userId, e);
            return new java.util.ArrayList<>();
        }
    }
}
