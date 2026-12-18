package com.socialmedia.feed.messaging;

import com.socialmedia.feed.client.FollowerClient;
import com.socialmedia.feed.dto.PostCreatedEnvelope;
import com.socialmedia.feed.dto.PostCreatedEvent;
import com.socialmedia.feed.service.FeedWriter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Fan-out on write: copies every new post into each follower's feed.
 *
 * <p>Not {@code @Transactional} on purpose: the HTTP call to user-service runs
 * outside any database transaction, and only the insert is transactional
 * (in {@link FeedWriter}). Exceptions are not caught here; they reach the
 * Kafka error handler, which retries and then sends the record to the
 * dead-letter topic.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PostCreatedListener {

    private final FollowerClient followerClient;
    private final FeedWriter feedWriter;
    private final ProcessedEvents processedEvents;

    @KafkaListener(topics = "${feed.topics.post-created:post-created}", groupId = "feed-service")
    public void onPostCreated(PostCreatedEnvelope envelope) {
        envelope.validate();
        PostCreatedEvent event = envelope.data();

        // Skip the follower lookup for a message we already applied; FeedWriter makes the final call.
        if (processedEvents.alreadyProcessed(envelope.eventId())) {
            log.info("Duplicate post-created skipped: eventId={}, postId={}", envelope.eventId(), event.postId());
            return;
        }
        log.info("Fan-out started: eventId={}, postId={}, authorId={}",
                envelope.eventId(), event.postId(), event.userId());

        List<Long> followerIds = followerClient.getFollowerIds(event.userId());
        int inserted = feedWriter.fanOut(envelope.eventId(), event, followerIds);

        log.info("Fan-out complete: postId={}, followers={}, inserted={}",
                event.postId(), followerIds.size(), inserted);
    }
}
