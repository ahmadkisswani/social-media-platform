package com.socialmedia.market.config;

import com.socialmedia.market.listing.Topics;
import java.time.Duration;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

/** The topic this service writes to. Scheduling is on for the outbox relay. */
@Configuration
@EnableScheduling
public class KafkaTopicsConfig {

    @Bean
    public NewTopic listingCreatedTopic(@Value("${kafka.topics.replicas:1}") int replicas) {
        return TopicBuilder.name(Topics.LISTING_CREATED)
                .partitions(3)
                .replicas(replicas)
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(Duration.ofDays(7).toMillis()))
                .build();
    }
}
