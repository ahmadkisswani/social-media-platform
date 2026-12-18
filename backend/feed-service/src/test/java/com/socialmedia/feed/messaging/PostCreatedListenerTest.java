package com.socialmedia.feed.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.socialmedia.feed.client.FollowerClient;
import com.socialmedia.feed.dto.PostCreatedEnvelope;
import com.socialmedia.feed.dto.PostCreatedEvent;
import com.socialmedia.feed.exception.FollowerLookupException;
import com.socialmedia.feed.exception.InvalidEventException;
import com.socialmedia.feed.service.FeedWriter;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PostCreatedListenerTest {

    private static final UUID EVENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

    @Mock
    private FollowerClient followerClient;

    @Mock
    private FeedWriter feedWriter;

    @Mock
    private ProcessedEvents processedEvents;

    @InjectMocks
    private PostCreatedListener listener;

    private static PostCreatedEnvelope envelope(PostCreatedEvent data) {
        return new PostCreatedEnvelope(EVENT_ID, "post.created", Instant.now(), 1, data);
    }

    private static PostCreatedEvent validEvent() {
        return new PostCreatedEvent(10L, 1L, "hello", null, LocalDateTime.of(2026, 12, 18, 9, 0));
    }

    @Test
    void writesPostIntoEveryFollowerFeed() {
        PostCreatedEvent event = validEvent();
        when(followerClient.getFollowerIds(1L)).thenReturn(List.of(2L, 3L));

        listener.onPostCreated(envelope(event));

        verify(feedWriter).fanOut(EVENT_ID, event, List.of(2L, 3L));
    }

    @Test
    void alreadyAppliedEventSkipsTheFollowerLookup() {
        when(processedEvents.alreadyProcessed(EVENT_ID)).thenReturn(true);

        listener.onPostCreated(envelope(validEvent()));

        verifyNoInteractions(followerClient, feedWriter);
    }

    @Test
    void rejectsInvalidEventWithoutSideEffects() {
        PostCreatedEvent broken = new PostCreatedEvent(null, 1L, "hello", null, LocalDateTime.now());

        assertThatThrownBy(() -> listener.onPostCreated(envelope(broken)))
                .isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(followerClient, feedWriter);
    }

    @Test
    void rejectsMessageWithoutEventId() {
        PostCreatedEnvelope noId = new PostCreatedEnvelope(null, "post.created", Instant.now(), 1, validEvent());

        assertThatThrownBy(() -> listener.onPostCreated(noId)).isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(followerClient, feedWriter);
    }

    @Test
    void followerLookupFailurePropagatesSoTheEventIsRetried() {
        when(followerClient.getFollowerIds(1L))
                .thenThrow(new FollowerLookupException("user-service down", null));

        assertThatThrownBy(() -> listener.onPostCreated(envelope(validEvent())))
                .isInstanceOf(FollowerLookupException.class);

        verify(feedWriter, never()).fanOut(any(), any(), any());
    }
}
