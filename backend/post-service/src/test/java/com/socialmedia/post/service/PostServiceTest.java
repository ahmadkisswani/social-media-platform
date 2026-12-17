package com.socialmedia.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.PostCreatedEvent;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.exception.ForbiddenException;
import com.socialmedia.post.exception.NotFoundException;
import com.socialmedia.post.repository.PostRepository;
import io.minio.MinioClient;
import java.util.Optional;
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
    void onlyTheAuthorCanDelete() {
        Post post = Post.builder().id(5L).userId(1L).content("mine").build();
        when(postRepository.findById(5L)).thenReturn(Optional.of(post));

        assertThatThrownBy(() -> postService.deletePost(5L, 2L)).isInstanceOf(ForbiddenException.class);
        verify(postRepository, never()).delete(any());

        postService.deletePost(5L, 1L);
        verify(postRepository).delete(post);
    }

    @Test
    void deletingAMissingPostIsNotFound() {
        when(postRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.deletePost(5L, 1L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void rejectsNonImageUploads() {
        var file = new org.springframework.mock.web.MockMultipartFile(
                "image", "evil.html", "text/html", "<script>".getBytes());

        assertThatThrownBy(() -> postService.createPost(new CreatePostRequest("hi"), 1L, file))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(minioClient);
    }

    @Test
    void pageSizeIsClamped() {
        assertThat(PostService.clampPageSize(0)).isEqualTo(1);
        assertThat(PostService.clampPageSize(500)).isEqualTo(PostService.MAX_PAGE_SIZE);
    }
}
