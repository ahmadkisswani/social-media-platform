package com.socialmedia.notification.repository;

import static org.assertj.core.api.Assertions.assertThat;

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
    private NotificationRepository notificationRepository;

    @Test
    void sameEventIsStoredOnce() {
        assertThat(notificationRepository.insertIfAbsent("POST_CREATED:10", 1L, "POST_CREATED", 1L, 10L, "hi"))
                .isEqualTo(1);
        assertThat(notificationRepository.insertIfAbsent("POST_CREATED:10", 1L, "POST_CREATED", 1L, 10L, "hi"))
                .isZero();
    }
}
