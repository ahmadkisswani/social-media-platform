package com.socialmedia.feed.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.socialmedia.feed.dto.PostCreatedEvent;
import com.socialmedia.feed.service.FeedWriter;
import java.time.LocalDateTime;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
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
    private DataSource dataSource;

    @Autowired
    private FeedItemRepository feedItemRepository;

    @Test
    void redeliveredEventDoesNotDuplicateFeedItems() {
        FeedWriter writer = new FeedWriter(new JdbcTemplate(dataSource));
        PostCreatedEvent event = new PostCreatedEvent(10L, 1L, "hello", null, LocalDateTime.now());

        assertThat(writer.fanOut(event, List.of(2L, 3L))).isEqualTo(2);
        assertThat(writer.fanOut(event, List.of(2L, 3L))).isZero();
        assertThat(feedItemRepository.count()).isEqualTo(2);
    }
}
