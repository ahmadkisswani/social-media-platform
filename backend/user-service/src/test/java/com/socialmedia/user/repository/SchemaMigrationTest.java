package com.socialmedia.user.repository;

import com.socialmedia.user.messaging.ProcessedEvents;
import com.socialmedia.user.outbox.OutboxRecord;
import com.socialmedia.user.outbox.OutboxStore;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;

import com.socialmedia.user.entity.Follow;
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
    private UserRepository userRepository;

    @Autowired
    private FollowRepository followRepository;

    @Test
    void profileCreationIsIdempotent() {
        assertThat(userRepository.insertIfAbsent(1L, "alice", "alice@example.com", "Alice")).isEqualTo(1);
        assertThat(userRepository.insertIfAbsent(1L, "alice", "alice@example.com", "Alice")).isZero();
    }

    @Test
    void followersAreReadWithOneJoinQuery() {
        userRepository.insertIfAbsent(1L, "alice", "alice@example.com", "Alice");
        userRepository.insertIfAbsent(2L, "bob", "bob@example.com", "Bob");
        followRepository.saveAndFlush(new Follow(2L, 1L));

        assertThat(followRepository.findFollowers(1L)).extracting("username").containsExactly("bob");
        assertThat(followRepository.countByIdFolloweeId(1L)).isEqualTo(1);
        assertThat(followRepository.countByIdFollowerId(2L)).isEqualTo(1);
    }

    @Autowired
    private DataSource dataSource;

    @Test
    void eachEventIsRecordedOnlyOnce() {
        ProcessedEvents processed = new ProcessedEvents(new JdbcTemplate(dataSource));
        UUID eventId = UUID.randomUUID();

        assertThat(processed.alreadyProcessed(eventId)).isFalse();
        assertThat(processed.markProcessed(eventId, "user.registered")).isTrue();
        assertThat(processed.markProcessed(eventId, "user.registered")).isFalse();
        assertThat(processed.alreadyProcessed(eventId)).isTrue();
    }

    @Test
    void outboxTableAcceptsEvents() {
        OutboxStore store = new OutboxStore(new JdbcTemplate(dataSource));
        UUID id = UUID.randomUUID();
        store.insert(new OutboxRecord(id, "user-followed", "2", "{}"), "2", "user.followed");

        assertThat(store.lockUnsent(10)).extracting(OutboxRecord::id).containsExactly(id);
    }
}
