package com.socialmedia.feed.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.socialmedia.feed.exception.FollowerLookupException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Reads follower ids from user-service.
 *
 * <p>Failures are thrown, never turned into an empty list: an empty list would
 * look like "no followers" and the post would silently never reach any feed.
 */
@Component
public class FollowerClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final WebClient webClient;

    public FollowerClient(WebClient.Builder webClientBuilder,
                          @Value("${user-service.url}") String userServiceUrl) {
        this.webClient = webClientBuilder.baseUrl(userServiceUrl).build();
    }

    public List<Long> getFollowerIds(Long userId) {
        JsonNode response;
        try {
            response = webClient.get()
                    .uri("/api/v1/users/{id}/followers", userId)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block(TIMEOUT);
        } catch (RuntimeException e) {
            throw new FollowerLookupException("Could not load followers of user " + userId, e);
        }

        if (response == null || !response.isArray()) {
            throw new FollowerLookupException("Unexpected followers response for user " + userId, null);
        }

        List<Long> followerIds = new ArrayList<>(response.size());
        for (JsonNode follower : response) {
            JsonNode id = follower.get("id");
            if (id != null && id.canConvertToLong()) {
                followerIds.add(id.asLong());
            }
        }
        return followerIds;
    }
}
