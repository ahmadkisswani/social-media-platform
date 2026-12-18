package com.socialmedia.post.config;

import java.time.Duration;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Topics this service writes to, created at startup if missing (existing topics are left alone).
 * Three partitions keep per-key order while letting three consumers share the load.
 * Scheduling is on for the outbox relay.
 */
@Configuration
@EnableScheduling
public class KafkaTopicsConfig {

    static final int PARTITIONS = 3;
    static final Duration EVENT_RETENTION = Duration.ofDays(7);
    static final Duration DLT_RETENTION = Duration.ofDays(14);

    private final int replicas;

    public KafkaTopicsConfig(@Value("${kafka.topics.replicas:1}") int replicas) {
        this.replicas = replicas;
    }

    @Bean
    public NewTopic postCreatedTopic() {
        return topic("post-created", EVENT_RETENTION);
    }

    @Bean
    public NewTopic postDeletedTopic() {
        return topic("post-deleted", EVENT_RETENTION);
    }

    @Bean
    public NewTopic postLikedTopic() {
        return topic("post-liked", EVENT_RETENTION);
    }

    @Bean
    public NewTopic commentAddedTopic() {
        return topic("comment-added", EVENT_RETENTION);
    }

    private NewTopic topic(String name, Duration retention) {
        return TopicBuilder.name(name)
                .partitions(PARTITIONS)
                .replicas(replicas)
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(retention.toMillis()))
                .build();
    }
}
