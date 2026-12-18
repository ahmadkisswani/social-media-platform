package com.socialmedia.feed.messaging;

import com.socialmedia.feed.dto.PostDeletedEnvelope;
import com.socialmedia.feed.service.FeedWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Removes a deleted post from every feed it was copied into. */
@Component
@RequiredArgsConstructor
@Slf4j
public class PostDeletedListener {

    private final FeedWriter feedWriter;

    // This topic carries a different payload, so it gets its own target type.
    @KafkaListener(
            topics = "${feed.topics.post-deleted:post-deleted}",
            groupId = "feed-service",
            properties = "spring.json.value.default.type=com.socialmedia.feed.dto.PostDeletedEnvelope")
    public void onPostDeleted(PostDeletedEnvelope envelope) {
        envelope.validate();
        int removed = feedWriter.removePost(envelope.eventId(), envelope.data().postId());
        log.info("post.deleted handled: eventId={}, postId={}, feedItemsRemoved={}",
                envelope.eventId(), envelope.data().postId(), removed);
    }
}
