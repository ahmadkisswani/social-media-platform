package com.socialmedia.user.config;

import com.socialmedia.user.exception.InvalidEventException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.ExponentialBackOff;

/**
 * Retry with exponential back-off, then publish to {@code <topic>.DLT}.
 * Spring Boot plugs this {@link DefaultErrorHandler} bean into every listener.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final String DLT_SUFFIX = ".DLT";

    /** Not a bean, so Spring Boot's default KafkaTemplate stays available for normal publishing. */
    private static KafkaTemplate<Object, Object> deadLetterKafkaTemplate(KafkaProperties kafkaProperties) {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaProperties.getBootstrapServers());

        // Records that failed to deserialize arrive as raw bytes; everything else as JSON.
        Map<Class<?>, Serializer<?>> valueSerializers = new LinkedHashMap<>();
        valueSerializers.put(byte[].class, new ByteArraySerializer());
        valueSerializers.put(Object.class, new JsonSerializer<>());

        DefaultKafkaProducerFactory<Object, Object> factory = new DefaultKafkaProducerFactory<>(
                config,
                stringKeySerializer(),
                new DelegatingByTypeSerializer(valueSerializers, true));
        return new KafkaTemplate<>(factory);
    }

    /** Consumers use StringDeserializer for keys, so failed records always carry String (or null) keys. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Serializer<Object> stringKeySerializer() {
        return (Serializer) new StringSerializer();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaProperties kafkaProperties) {
        // Partition -1 lets Kafka choose, so the DLT may have fewer partitions than the source topic.
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                deadLetterKafkaTemplate(kafkaProperties),
                (record, exception) -> new TopicPartition(record.topic() + DLT_SUFFIX, -1));

        ExponentialBackOff backOff = new ExponentialBackOff(1_000L, 2.0);
        backOff.setMaxInterval(10_000L);
        backOff.setMaxElapsedTime(60_000L);

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }
}
