package com.socialmedia.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;

import com.socialmedia.feed.dto.PostCreatedEvent;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class FeedWriterTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private FeedWriter feedWriter;

    @Test
    void noFollowersMeansNoDatabaseCall() {
        PostCreatedEvent event = new PostCreatedEvent(10L, 1L, "hello", null, LocalDateTime.now());

        assertThat(feedWriter.fanOut(event, List.of())).isZero();
        verifyNoInteractions(jdbcTemplate);
    }
}
