package com.socialmedia.post.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.socialmedia.post.outbox.OutboxRecord;
import com.socialmedia.post.outbox.OutboxStore;
import com.socialmedia.post.outbox.OutboxWriter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;

import com.socialmedia.post.entity.Comment;
import com.socialmedia.post.entity.Post;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs the Flyway migrations on a real PostgreSQL and lets Hibernate validate the
 * entities against them. If a migration and an entity disagree, the context fails to start.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class SchemaMigrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private PostRepository postRepository;

    @Test
    void postsArePagedNewestFirstPerAuthor() {
        Post first = postRepository.save(Post.builder().userId(1L).content("first").build());
        Post second = postRepository.save(Post.builder().userId(1L).content("second").build());
        postRepository.save(Post.builder().userId(2L).content("someone else").build());
        postRepository.flush();

        assertThat(postRepository.findActiveByAuthor(1L, PageRequest.of(0, 10)))
                .extracting(Post::getContent).containsExactly("second", "first");
        assertThat(postRepository.findActiveByAuthorBefore(1L, second.getId(), PageRequest.of(0, 10)))
                .extracting(Post::getId).containsExactly(first.getId());

        second.setDeletedAt(java.time.LocalDateTime.now());
        postRepository.flush();
        assertThat(postRepository.findActiveByAuthor(1L, PageRequest.of(0, 10)))
                .extracting(Post::getContent).containsExactly("first");
        assertThat(postRepository.findActive(second.getId())).isEmpty();
    }

    @Autowired
    private DataSource dataSource;

    @Test
    void outboxRowsAreLockedSentAndNotPickedUpAgain() {
        OutboxStore store = new OutboxStore(new JdbcTemplate(dataSource));
        OutboxWriter writer = new OutboxWriter(store, new ObjectMapper().findAndRegisterModules());

        UUID eventId = writer.append("post-created", "7", "post.created", Map.of("postId", 1));

        List<OutboxRecord> batch = store.lockUnsent(10);
        assertThat(batch).extracting(OutboxRecord::id).containsExactly(eventId);
        assertThat(batch.get(0).messageKey()).isEqualTo("7");
        assertThat(batch.get(0).payload())
                .contains("\"eventId\":\"" + eventId + "\"")
                .contains("\"eventType\":\"post.created\"")
                .contains("\"version\":1")
                .contains("\"data\":{\"postId\":1}");

        store.markSent(eventId);
        assertThat(store.lockUnsent(10)).isEmpty();
    }

    @Test
    void failedSendsAreCountedAndStayPending() {
        OutboxStore store = new OutboxStore(new JdbcTemplate(dataSource));
        UUID id = UUID.randomUUID();
        store.insert(new OutboxRecord(id, "post-created", "7", "{}"), "7", "post.created");

        store.markFailed(id, "broker down");

        assertThat(store.lockUnsent(10)).extracting(OutboxRecord::id).containsExactly(id);
        assertThat(new JdbcTemplate(dataSource).queryForObject(
                "SELECT attempts FROM outbox_events WHERE id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void aDuplicateLikeCountsOnceAndUnlikeOnce() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        InteractionStore store = new InteractionStore(jdbc, new NamedParameterJdbcTemplate(dataSource));
        Post post = postRepository.saveAndFlush(Post.builder().userId(1L).content("liked").build());

        for (int i = 0; i < 2; i++) {
            if (store.insertLike(post.getId(), 2L)) {
                store.addToLikeCount(post.getId(), 1);
            }
        }
        assertThat(store.likeCount(post.getId())).isEqualTo(1);
        assertThat(store.likedByUser(2L, List.of(post.getId()))).containsExactly(post.getId());

        for (int i = 0; i < 2; i++) {
            if (store.deleteLike(post.getId(), 2L)) {
                store.addToLikeCount(post.getId(), -1);
            }
        }
        assertThat(store.likeCount(post.getId())).isZero();
    }

    @Autowired
    private CommentRepository commentRepository;

    @Test
    void commentsArePagedOldestFirstAndSkipDeletedOnes() {
        Post post = postRepository.saveAndFlush(Post.builder().userId(1L).content("p").build());
        Comment a = commentRepository.save(Comment.builder().postId(post.getId()).userId(2L).content("a").build());
        Comment b = commentRepository.save(Comment.builder().postId(post.getId()).userId(3L).content("b").build());
        Comment c = commentRepository.save(Comment.builder().postId(post.getId()).userId(4L).content("c").build());
        b.setDeletedAt(java.time.LocalDateTime.now());
        commentRepository.flush();

        assertThat(commentRepository.findPage(post.getId(), 0L, PageRequest.of(0, 1)))
                .extracting(Comment::getContent).containsExactly("a");
        assertThat(commentRepository.findPage(post.getId(), a.getId(), PageRequest.of(0, 10)))
                .extracting(Comment::getId).containsExactly(c.getId());
    }
}
