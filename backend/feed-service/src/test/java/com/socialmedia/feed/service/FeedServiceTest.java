package com.socialmedia.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.socialmedia.feed.repository.FeedItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class FeedServiceTest {

    @Mock
    private FeedItemRepository repository;

    @InjectMocks
    private FeedService feedService;

    @Test
    void firstPageIsLimitedInTheDatabase() {
        feedService.getFeed(7L, null, 20);

        verify(repository).findByUserIdOrderByIdDesc(7L, PageRequest.of(0, 20));
        verify(repository, never()).findByUserIdAndIdLessThanOrderByIdDesc(anyLong(), anyLong(), eq(PageRequest.of(0, 20)));
    }

    @Test
    void nextPageContinuesAfterTheCursor() {
        feedService.getFeed(7L, 100L, 20);

        verify(repository).findByUserIdAndIdLessThanOrderByIdDesc(7L, 100L, PageRequest.of(0, 20));
    }

    @Test
    void pageSizeIsClamped() {
        assertThat(FeedService.clampPageSize(0)).isEqualTo(1);
        assertThat(FeedService.clampPageSize(-5)).isEqualTo(1);
        assertThat(FeedService.clampPageSize(10_000)).isEqualTo(FeedService.MAX_PAGE_SIZE);
    }
}
