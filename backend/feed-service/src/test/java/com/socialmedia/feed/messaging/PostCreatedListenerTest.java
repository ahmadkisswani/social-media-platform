package com.socialmedia.feed.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.socialmedia.feed.client.FollowerClient;
import com.socialmedia.feed.dto.PostCreatedEvent;
import com.socialmedia.feed.exception.FollowerLookupException;
import com.socialmedia.feed.exception.InvalidEventException;
import com.socialmedia.feed.service.FeedWriter;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PostCreatedListenerTest {

    @Mock
    private FollowerClient followerClient;

    @Mock
    private FeedWriter feedWriter;

    @InjectMocks
    private PostCreatedListener listener;

    private static PostCreatedEvent validEvent() {
        return new PostCreatedEvent(10L, 1L, "hello", null, LocalDateTime.of(2026, 12, 18, 9, 0));
    }

    @Test
    void writesPostIntoEveryFollowerFeed() {
        PostCreatedEvent event = validEvent();
        when(followerClient.getFollowerIds(1L)).thenReturn(List.of(2L, 3L));

        listener.onPostCreated(event);

        verify(feedWriter).fanOut(event, List.of(2L, 3L));
    }

    @Test
    void rejectsInvalidEventWithoutSideEffects() {
        PostCreatedEvent broken = new PostCreatedEvent(null, 1L, "hello", null, LocalDateTime.now());

        assertThatThrownBy(() -> listener.onPostCreated(broken))
                .isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(followerClient, feedWriter);
    }

    @Test
    void followerLookupFailurePropagatesSoTheEventIsRetried() {
        when(followerClient.getFollowerIds(1L))
                .thenThrow(new FollowerLookupException("user-service down", null));

        assertThatThrownBy(() -> listener.onPostCreated(validEvent()))
                .isInstanceOf(FollowerLookupException.class);

        verify(feedWriter, never()).fanOut(any(), any());
    }
}
