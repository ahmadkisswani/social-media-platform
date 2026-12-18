package com.socialmedia.post.service;

import com.socialmedia.post.dto.PostCreatedEvent;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.outbox.OutboxWriter;
import com.socialmedia.post.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves a post and its post-created event in one transaction.
 *
 * <p>A separate bean from {@link PostService} so that the image upload (a slow
 * network call) happens before the transaction starts, and so the
 * {@code @Transactional} proxy is really used (no self-invocation).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PostWriter {

    static final String POST_CREATED_TOPIC = "post-created";

    private final PostRepository postRepository;
    private final OutboxWriter outboxWriter;

    @Transactional
    public Post create(Long authorId, String content, String imageUrl) {
        Post post = postRepository.save(Post.builder()
                .userId(authorId)
                .content(content)
                .imageUrl(imageUrl)
                .build());

        // Keyed by author so all events of one author stay in order on one partition.
        outboxWriter.append(POST_CREATED_TOPIC, String.valueOf(authorId), "post.created",
                new PostCreatedEvent(post.getId(), authorId, post.getContent(), imageUrl, post.getCreatedAt()));

        log.info("Post created: id={}, author={}", post.getId(), authorId);
        return post;
    }
}
