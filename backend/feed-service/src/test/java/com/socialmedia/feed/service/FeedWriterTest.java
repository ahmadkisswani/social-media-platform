package com.socialmedia.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.socialmedia.feed.dto.PostCreatedEvent;
import com.socialmedia.feed.messaging.ProcessedEvents;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class FeedWriterTest {

    private static final UUID EVENT_ID = UUID.randomUUID();
    private static final PostCreatedEvent EVENT =
            new PostCreatedEvent(10L, 1L, "hello", null, LocalDateTime.now());

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private ProcessedEvents processedEvents;

    @InjectMocks
    private FeedWriter feedWriter;

    @Test
    void duplicateEventWritesNothing() {
        when(processedEvents.markProcessed(EVENT_ID, "post.created")).thenReturn(false);

        assertThat(feedWriter.fanOut(EVENT_ID, EVENT, List.of(2L, 3L))).isZero();
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void noFollowersMeansNoFeedWrites() {
        when(processedEvents.markProcessed(EVENT_ID, "post.created")).thenReturn(true);

        assertThat(feedWriter.fanOut(EVENT_ID, EVENT, List.of())).isZero();
        verifyNoInteractions(jdbcTemplate);
    }
}
