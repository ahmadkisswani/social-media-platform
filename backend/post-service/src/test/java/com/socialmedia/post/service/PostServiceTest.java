package com.socialmedia.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.socialmedia.post.dto.PostCreatedEvent;
import com.socialmedia.post.repository.PostRepository;
import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private KafkaTemplate<String, PostCreatedEvent> kafkaTemplate;

    @Mock
    private MinioClient minioClient;

    private PostService postService;

    @BeforeEach
    void setUp() {
        postService = new PostService(postRepository, kafkaTemplate, minioClient);
    }

    @Test
    void nextPageStaysScopedToTheAuthor() {
        postService.getUserPosts(7L, 100L, 20);

        verify(postRepository).findByUserIdAndIdLessThanOrderByIdDesc(7L, 100L, PageRequest.of(0, 20));
    }

    @Test
    void firstPageIsLimitedInTheDatabase() {
        postService.getUserPosts(7L, null, 20);

        verify(postRepository).findByUserIdOrderByIdDesc(7L, PageRequest.of(0, 20));
    }

    @Test
    void pageSizeIsClamped() {
        assertThat(PostService.clampPageSize(0)).isEqualTo(1);
        assertThat(PostService.clampPageSize(500)).isEqualTo(PostService.MAX_PAGE_SIZE);
    }
}
