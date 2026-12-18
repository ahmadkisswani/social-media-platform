package com.socialmedia.feed.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.socialmedia.feed.client.FollowerClient;
import com.socialmedia.feed.security.TestTokens;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Real Kafka and PostgreSQL: the same post-created message delivered twice (as an
 * outbox relay does after a crash) reaches the feed exactly once.
 */
@SpringBootTest
class DuplicateDeliveryIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

    static {
        POSTGRES.start();
        KAFKA.start();
        // Create the topic before the listener subscribes, so it is assigned at once.
        Map<String, Object> adminConfig = Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        try (AdminClient admin = AdminClient.create(adminConfig)) {
            admin.createTopics(List.of(new NewTopic("post-created", 1, (short) 1))).all().get();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("jwt.public-key-path", TestTokens::publicKeyPath);
    }

    @MockBean
    private FollowerClient followerClient;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static String envelope(UUID eventId, long postId) {
        return """
                {"eventId":"%s","eventType":"post.created","occurredAt":"2026-12-18T09:00:00Z","version":1,
                 "data":{"postId":%d,"userId":1,"content":"hello","imageUrl":null,"createdAt":"2026-12-18T09:00:00"}}
                """.formatted(eventId, postId);
    }

    private int count(String sql) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }

    @Test
    void aDuplicateMessageReachesTheFeedOnlyOnce() throws Exception {
        when(followerClient.getFollowerIds(1L)).thenReturn(List.of(2L, 3L));
        UUID first = UUID.randomUUID();
        UUID next = UUID.randomUUID();

        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
            // Same key, same partition: these three are consumed in this order.
            producer.send(new ProducerRecord<>("post-created", "1", envelope(first, 10))).get();
            producer.send(new ProducerRecord<>("post-created", "1", envelope(first, 10))).get();
            producer.send(new ProducerRecord<>("post-created", "1", envelope(next, 11))).get();
        }

        // Once the third message is applied, the duplicate before it has been handled too.
        await().atMost(Duration.ofSeconds(90)).untilAsserted(() ->
                assertThat(count("SELECT count(*) FROM feed_items WHERE post_id = 11")).isEqualTo(2));

        assertThat(count("SELECT count(*) FROM feed_items WHERE post_id = 10")).isEqualTo(2);
        assertThat(count("SELECT count(*) FROM processed_events")).isEqualTo(2);
        verify(followerClient, times(2)).getFollowerIds(1L);
    }
}
